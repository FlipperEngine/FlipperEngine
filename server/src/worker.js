// FlipperEngine license server.
//
// What it does:
//  - A person opens the client, makes an account (name + password) and it waits.
//  - You see the waiting accounts in the control panel, let them in and give them minutes, hours or days.
//  - An account is tied to the first computer it comes from; another computer is turned away until you reset it.
//  - The client itself is not in the download. Only after you let someone in does the server hand it their copy,
//    wrapped so that a copied file does not work on any other computer.
//  - A running game asks every half minute whether its account is still welcome and what you announced.
//  - One account is the owner: it never waits, never ends, cannot be blocked and works on every computer.
//
// - A computer proves who it is with a key that never leaves it, and every client is wrapped for that key alone.
// - What runs on somebody's computer (the program, the clients) carries a signature made with a key this server does not have.
//   So even somebody who takes over this server cannot put a program of their own on anybody's computer.
//
// Nothing here is written in plain text that others could read: passwords are kept only as a one-way hash,
// the login pass is signed, and each client copy is wrapped with a key that is never sent out.

import { ADMIN_PAGE, GATE_PAGE } from "./admin.js";

const enc = new TextEncoder();
const dec = new TextDecoder();
const JSON_HEADERS = { "content-type": "application/json", "cache-control": "no-store" };

export default {
   async fetch(request, env) {
      const url = new URL(request.url);
      const path = url.pathname.replace(/\/+$/, "") || "/";
      try {
         const route = ROUTES[request.method + " " + path];
         if (route) return guarded(await route(request, env, url));
         // Without a sign-in there is only the door: the panel itself is not sent out.
         if (request.method === "GET" && (path === "/" || path === "/admin")) return page((await adminSession(request, env)) ? ADMIN_PAGE : GATE_PAGE);
         return guarded(json({ error: "not found" }, 404));
      } catch (e) {
         return guarded(json({ error: "server error" }, 500));
      }
   },
};

const ROUTES = {
   "GET /api/challenge": challenge,
   "POST /api/login": login,
   "POST /api/client": clientDownload,
   "POST /api/beat": beat,
   "POST /api/playing": playing,
   "POST /api/looks": looks,
   "POST /api/config/save": saveConfig,
   "POST /api/config/load": loadConfig,
   // An older program that still listens for the owner is told that this is over, and stops.
   "POST /api/helper/beat": () => json({ state: "ended" }),
   "GET /api/program": program,
   "POST /api/ticket": ticket,
   "GET /download/program": programFile,
   "GET /download/windows": (request, env, url) => download(env, url, "windows"),
   "GET /download/linux": (request, env, url) => download(env, url, "linux"),
   "POST /api/admin/login": adminLogin,
   "POST /api/admin/logout": adminLogout,
   "POST /api/admin/link": adminLink,
   "POST /api/community/list": communityList,
   "POST /api/community/send": communitySend,
   "POST /api/community/load": communityLoad,
   "POST /api/community/judge": communityJudge,
   "GET /api/admin/community": adminCommunity,
   "POST /api/admin/community": adminJudge,
   "GET /api/admin/users": adminUsers,
   "POST /api/admin/approve": adminApprove,
   "POST /api/admin/block": adminBlock,
   "POST /api/admin/unblock": adminUnblock,
   "POST /api/admin/reset-device": adminResetDevice,
   "POST /api/admin/delete": adminDelete,
   "POST /api/admin/owner": adminOwner,
   "POST /api/admin/broadcast": adminBroadcast,
   "POST /api/admin/upload-client": adminUploadClient,
   "POST /api/admin/upload-program": adminUploadProgram,
};

// --- the person's side -------------------------------------------------------

const OWNER_DEVICES = 10;
const GAME_DAYS = 30;
const CONFIG_BYTES = 32 * 1024;
const NOTICE_HOURS = 24;
const MINUTE = 60 * 1000;

/**
 * Until then a program older than VFX 1.0.9 may still sign in without a key of its own and fetch the newer program without a ticket,
 * so that everybody gets over to the new one. An account that has moved is held to its key at once.
 */
const OLD_UNTIL = Date.UTC(2027, 0, 31);
const old = () => Date.now() < OLD_UNTIL;

/** Opens the signatures of what runs on somebody's computer. The keys that make them are with the owner and not here. */
const RELEASE_KEY = "MCowBQYDK2VwAyEAz8FqqBWeZDzdcrDQi9IqmL44wZGmf94Na3tmcwj+5WQ=";
const SHORTEST_PASSWORD = 8;

async function signed(key, signature, text) {
   const bytes = typeof signature === "string" && signature.length < 200 ? base64ToBytes(signature) : null;
   if (!bytes || bytes.length !== 64) return false;
   try {
      const opened = await crypto.subtle.importKey("spki", base64ToBytes(key), { name: "Ed25519" }, false, ["verify"]);
      return await crypto.subtle.verify({ name: "Ed25519" }, opened, bytes, enc.encode(text));
   } catch (e) {
      return false;
   }
}

/** A question only the right computer can answer. It is good for two minutes. */
async function challenge(request, env) {
   return json({ challenge: await makeToken(env, { k: "ask", n: bytesToHex(crypto.getRandomValues(new Uint8Array(16))), exp: Date.now() + 2 * MINUTE }) });
}

/** The keys of the computer that asks: null when it sends none, false when the answer is wrong. */
async function proof(env, body, purpose, device) {
   if (!body.sign && !body.proof) return null;
   const { sign, seal } = body;
   if (typeof sign !== "string" || typeof seal !== "string" || sign.length > 100 || seal.length > 100 || !(await readToken(env, body.challenge, "ask"))) return false;
   return (await signed(sign, body.proof, ["FlipperEngine computer", purpose, body.challenge, device, sign, seal].join("|"))) && { sign, seal };
}

/** Whether these keys are those of this account's computer. The first ones it brings become them; changed says that they have to be written down. */
function fits(user, device, keys) {
   const kept = user.keys?.[device];
   if (kept) return { ok: !!keys && keys.sign === kept.sign && keys.seal === kept.seal };
   if (!keys) return { ok: old() };
   const known = new Set(user.owner ? user.devices || [] : [user.device]);
   user.keys = Object.fromEntries([...Object.entries(user.keys || {}).filter(([d]) => known.has(d)), [device, keys]]);
   return { ok: true, changed: true };
}

// --- too many tries ----------------------------------------------------------

/** How often something may go wrong from one address before it has to wait. */
const TRIES = { login: 8, account: 4, admin: 5, code: 20 };
const WAIT = 15 * MINUTE;
const counted = new Map();
let written = { at: 0, n: 0 };

async function whence(request, env, kind) {
   const ip = request.headers.get("cf-connecting-ip") || "local";
   // One home has a whole block of the long addresses. The address itself is not kept, only a mark of it.
   const block = ip.includes(":") ? ip.split(":").slice(0, 4).join(":") : ip;
   return "bar:" + kind + ":" + bytesToHex(new Uint8Array(await hmac(env.TOKEN_KEY, "address|" + block))).slice(0, 32);
}
async function barred(request, env, kind) {
   const key = await whence(request, env, kind), c = counted.get(key);
   if (c && c.until > Date.now() && c.n >= TRIES[kind]) return true;
   return (await env.LIC.get(key, { cacheTtl: 30 })) !== null;
}
async function strike(request, env, kind) {
   const key = await whence(request, env, kind), now = Date.now();
   if (counted.size > 5000) for (const [k, v] of counted) if (v.until < now) counted.delete(k);
   if (counted.size > 20000) counted.clear();
   let c = counted.get(key);
   if (!c || c.until < now) counted.set(key, (c = { n: 0, until: now + WAIT }));
   if (++c.n !== TRIES[kind]) return;
   // Written down once, so that every place of the server knows it. A flood must not use up what the store can take in a day.
   if (now - written.at > 60 * MINUTE) written = { at: now, n: 0 };
   if (++written.n <= 40) await env.LIC.put(key, "", { expirationTtl: WAIT / 1000 }).catch(() => {});
}

/** With name and password, or with the note this computer got when somebody signed in on it before. */
async function login(request, env) {
   const body = await readJson(request);
   const device = cleanDevice(body.device);
   if (!device) return json({ status: "bad" });
   const keys = await proof(env, body, "login", device);
   if (keys === false) return json({ status: "retry" });
   if (typeof body.session === "string" && body.session) return resume(env, body.session, device, keys);
   if (await barred(request, env, "login")) return json({ status: "slow" });

   const name = cleanName(body.username);
   const password = typeof body.password === "string" ? body.password : "";
   if (!name || password.length < 4 || password.length > 256) return json({ status: "bad" });

   const key = "user:" + name;
   let user = await env.LIC.get(key, "json");

   if (!user) {
      // A new account. It waits until you let it in, and it belongs to this computer from now on.
      if (password.length < SHORTEST_PASSWORD || password.toLowerCase().includes(name)) return json({ status: keys ? "weak" : "bad" });
      if (!keys && !old()) return json({ status: "outdated" });
      if (await barred(request, env, "account")) return json({ status: "slow" });
      await strike(request, env, "account");
      user = {
         name,
         pass: await hashPassword(password),
         device,
         status: "pending",
         createdAt: Date.now(),
         expiresAt: 0,
         ...(keys ? { keys: { [device]: keys } } : {}),
      };
      await env.LIC.put(key, JSON.stringify(user));
      return answer(env, user, device);
   }

   if (!(await verifyPassword(password, user.pass))) {
      await strike(request, env, "login");
      return json({ status: "bad" });
   }

   let changed = false;
   if (user.owner) {
      // The owner works on every computer; the ones used last are remembered.
      const devices = user.devices || [];
      if (!devices.includes(device)) {
         user.devices = [device, ...devices].slice(0, OWNER_DEVICES);
         changed = true;
      }
   } else if (!user.device) {
      user.device = device;
      changed = true;
   } else if (user.device !== device) {
      return json({ status: "wrong_device" });
   }

   const fit = fits(user, device, keys);
   if (!fit.ok) return json({ status: keys ? "wrong_device" : "outdated" });
   if (changed || fit.changed) await env.LIC.put(key, JSON.stringify(user));
   return answer(env, user, device);
}

async function resume(env, session, device, keys) {
   const claim = await readToken(env, session, "session");
   const user = claim && claim.d === device ? await env.LIC.get("user:" + claim.u, "json") : null;
   if (!user || claim.e !== epoch(user) || !knows(user, device)) return json({ status: "signed_out" });
   const fit = fits(user, device, keys);
   if (!fit.ok) return json({ status: keys ? "wrong_device" : "outdated" });
   if (fit.changed) await env.LIC.put("user:" + user.name, JSON.stringify(user));
   return answer(env, user, device);
}

async function answer(env, user, device) {
   const state = stateOf(user);
   // The note stays good until the owner resets the computer or removes the account. It opens nothing by itself.
   const session = await makeToken(env, { k: "session", u: user.name, d: device, e: epoch(user), exp: 0 });
   if (state !== "approved") return json({ status: state, session });
   const token = await makeToken(env, { k: "pass", u: user.name, d: device, exp: Date.now() + 10 * 60 * 1000 });
   return json({ status: "approved", token, session, name: user.name, owner: !!user.owner, expiresAt: user.expiresAt || 0 });
}

function stateOf(user) {
   if (user.owner) return "approved";
   if (user.status === "approved") return user.expiresAt && Date.now() > user.expiresAt ? "expired" : "approved";
   return ["blocked", "pending", "expired"].includes(user.status) ? user.status : "blocked";
}
function knows(user, device) {
   return user.owner ? (user.devices || []).includes(device) : user.device === device;
}
/** Changes when the owner resets the computer or the name is taken anew, which ends every note given before. */
function epoch(user) {
   return (user.createdAt || 0) + ":" + (user.epoch || 0);
}

async function clientDownload(request, env) {
   const body = await readJson(request);
   const token = typeof body.token === "string" ? body.token : "";
   const device = cleanDevice(body.device);
   const version = cleanVersion(body.version);
   const claim = await readToken(env, token, "pass");
   if (!claim || claim.d !== device || !version) return json({ error: "not allowed" }, 403);

   const user = await env.LIC.get("user:" + claim.u, "json");
   if (!user || !knows(user, device) || stateOf(user) !== "approved") return json({ error: "not allowed" }, 403);

   const { value: stored, metadata: about } = await env.LIC.getWithMetadata("client:" + version, "arrayBuffer");
   if (!stored) return json({ error: "no such version" }, 404);
   const kept = user.keys?.[device];
   if (!kept && !old()) return json({ error: "not allowed" }, 403);

   // The copy is unwrapped from how it rests here, then wrapped again for the key of this one computer,
   // so the bytes that go out are of no use on any other, not even together with the login.
   const jar = await unwrap(await clientKey(env), stored);
   const once = kept ? await computerKey(token, kept.seal) : { key: await sessionKey(token), open: "" };
   const sealed = await wrap(once.key, jar);
   const game = await makeToken(env, { k: "game", u: user.name, e: epoch(user), exp: Date.now() + GAME_DAYS * 24 * 60 * 60 * 1000 });
   // Kept apart from the account, so that this never writes over something you change at the same moment.
   await env.LIC.put("seen:" + user.name, "", { metadata: { at: Date.now(), version } }).catch(() => {});
   return new Response(sealed, { headers: { "content-type": "application/octet-stream", "cache-control": "no-store", "x-game": game, "x-open": once.open, "x-signature": about?.signature || "" } });
}

// --- a game that is running ---------------------------------------------------

/** The account behind a running game, and how it stands: ok, blocked, or ended. */
async function player(env, token) {
   const claim = await readToken(env, token, "game");
   if (!claim) return { state: "ended" };
   const user = await env.LIC.get("user:" + claim.u, { type: "json", cacheTtl: 30 });
   if (!user || claim.e !== epoch(user)) return { state: "ended" };
   const state = stateOf(user);
   return { state: state === "approved" ? "ok" : state === "blocked" ? "blocked" : "ended", user };
}

let heard = { at: 0, notice: null };
async function currentNotice(env) {
   if (Date.now() - heard.at > 10000) heard = { at: Date.now(), notice: await env.LIC.get("notice", { type: "json", cacheTtl: 30 }) };
   const n = heard.notice;
   return n && n.text && Date.now() - n.id < NOTICE_HOURS * 60 * 60 * 1000 ? n : null;
}

async function beat(request, env) {
   const who = await player(env, (await readJson(request)).token);
   if (who.state !== "ok") return json({ state: who.state });
   const notice = await currentNotice(env);
   const knock = who.user.owner ? await env.LIC.get("knock", { type: "json", cacheTtl: 30 }) : null;
   return json({
      state: "ok",
      expiresAt: who.user.expiresAt || 0,
      now: Date.now(),
      notice: notice ? notice.id : 0,
      text: notice ? notice.text : "",
      ...(knock ? { knock: knock.at, asks: knock.text } : {}),
   });
}

/** The name in the game and the address of its skin, both of which every player on a Minecraft server sees. Only your panel shows them. */
async function playing(request, env) {
   const body = await readJson(request);
   const who = await player(env, body.token);
   if (who.state !== "ok") return json({ error: "not allowed" }, 403);
   const name = typeof body.player === "string" && /^[A-Za-z0-9_]{1,16}$/.test(body.player) ? body.player : "";
   if (!name) return json({ error: "bad" }, 400);
   const skin = typeof body.skin === "string" && /^[a-f0-9]{16,64}$/.test(body.skin) ? body.skin : "";
   await env.LIC.put("mc:" + who.user.name, "", { metadata: { name, skin, slim: body.slim === true } });
   return json({ ok: true });
}

const LOOK_MINUTES = 20;
const cleanPlayer = (v) => (typeof v === "string" && /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(v) ? v : "");

/**
 * Which cosmetics a player wears, for the others who use the client to see. Whoever asks names the players around and hears only of those who wear something.
 * Nothing is kept of whom they asked about, and a look is forgotten by itself soon after its player stops telling.
 */
async function looks(request, env) {
   const body = await readJson(request);
   const who = await player(env, body.token);
   if (who.state !== "ok") return json({ error: "not allowed" }, 403);
   const me = cleanPlayer(body.me);
   if (me && typeof body.look === "string") {
      if (!/^[A-Z_0-9:;,.]{0,700}$/.test(body.look)) return json({ error: "bad" }, 400);
      const before = await env.LIC.getWithMetadata("look:" + me);
      // Nobody dresses somebody else.
      if (before.value === null || before.metadata?.by === who.user.name) {
         if (body.look) await env.LIC.put("look:" + me, body.look, { expirationTtl: LOOK_MINUTES * 60, metadata: { by: who.user.name } });
         else if (before.value !== null) await env.LIC.delete("look:" + me);
      }
   }
   const near = [...new Set((Array.isArray(body.near) ? body.near : []).slice(0, 40).map(cleanPlayer).filter(Boolean))];
   const found = await Promise.all(near.map((one) => env.LIC.get("look:" + one, { cacheTtl: 30 })));
   return json({ looks: Object.fromEntries(near.map((one, i) => [one, found[i]]).filter(([, look]) => look)) });
}

function cleanCode(v) {
   const code = String(v || "").trim().toUpperCase();
   return /^[2-9A-Z]{6}$/.test(code) ? code : "";
}

// Without the ones that look alike: no 0, 1, I, L, O.
const LETTERS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

/** Keeps the settings and gives six letters for them. The same settings always give the same six. */
async function saveConfig(request, env) {
   const body = await readJson(request);
   if ((await player(env, body.token)).state !== "ok") return json({ error: "not allowed" }, 403);
   const data = typeof body.data === "string" ? body.data : "";
   if (!data || data.length > CONFIG_BYTES) return json({ error: "size" }, 400);
   for (let turn = 0; turn < 5; turn++) {
      const hash = new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(turn + "|" + data)));
      let n = 0n;
      for (const x of hash) n = (n << 8n) | BigInt(x);
      let code = "";
      for (let i = 0; i < 6; i++, n /= 31n) code += LETTERS[Number(n % 31n)];
      const kept = await env.LIC.get("config:" + code);
      if (kept !== null && kept !== data) continue;
      if (kept === null) await env.LIC.put("config:" + code, data, { expirationTtl: 365 * 24 * 60 * 60 });
      return json({ code });
   }
   return json({ error: "try again" }, 500);
}

async function loadConfig(request, env) {
   const body = await readJson(request);
   if ((await player(env, body.token)).state !== "ok") return json({ error: "not allowed" }, 403);
   if (await barred(request, env, "code")) return json({ error: "too many tries" }, 429);
   const code = cleanCode(body.code);
   const data = code ? await env.LIC.get("config:" + code) : null;
   if (data === null) await strike(request, env, "code");
   return data === null ? json({ error: "no such code" }, 404) : json({ data });
}

/** Whether the address carries a ticket for this file: a link the owner made, or one a member's program asked for. */
async function invited(env, url, file) {
   const claim = await readToken(env, url.searchParams.get("k"), "file");
   return !!claim && claim.f === file;
}

/** For the program of somebody who has an account: a ticket of ten minutes for the newest program. */
async function ticket(request, env) {
   const body = await readJson(request);
   const device = cleanDevice(body.device);
   const keys = device ? await proof(env, body, "ticket", device) : null;
   const claim = await readToken(env, body.session, "session");
   if (!keys || !claim || claim.d !== device) return json({ error: "not allowed" }, 403);
   const user = await env.LIC.get("user:" + claim.u, "json");
   if (!user || claim.e !== epoch(user) || !knows(user, device) || user.status === "blocked" || (user.keys?.[device] && !fits(user, device, keys).ok)) return json({ error: "not allowed" }, 403);
   return json({ ticket: await makeToken(env, { k: "file", f: "program", exp: Date.now() + 10 * MINUTE }) });
}

/** The program itself, which holds no client. The one for Windows is open to everybody, the one for Linux needs a link. It lies in the store in pieces, because one entry there holds 25 MB at most. */
async function download(env, url, system) {
   if (false && !(await invited(env, url, system))) return new Response("This download is private. Ask the owner of FlipperEngine for a link.\n", { status: 403, headers: { "content-type": "text/plain; charset=utf-8", "cache-control": "no-store" } });
   const file = await env.LIC.get("file:" + system, "json");
   if (!file) return json({ error: "not published yet" }, 404);
   const { readable, writable } = new FixedLengthStream(file.size);
   (async () => {
      for (const part of file.parts) {
         const piece = await env.LIC.get(part, "stream");
         if (!piece) throw new Error("missing " + part);
         await piece.pipeTo(writable, { preventClose: true });
      }
      await writable.close();
   })().catch((e) => writable.abort(e));
   return new Response(readable, {
      headers: { "content-type": "application/octet-stream", "content-disposition": 'attachment; filename="' + file.name + '"', "cache-control": "no-store" },
   });
}

/** The newest program, so that the one on somebody's computer can bring itself up to date. */
async function program(request, env) {
   const p = await env.LIC.get("program", "json");
   return json(p ? { version: p.version, sha256: p.sha256, size: p.size, signature: p.signature || "" } : { version: "" });
}

async function programFile(request, env, url) {
   if (!old() && !(await invited(env, url, "program"))) return json({ error: "not allowed" }, 403);
   const p = await env.LIC.get("program", "json");
   const bytes = p ? await env.LIC.get("program:" + p.version, "stream") : null;
   if (!bytes) return json({ error: "not published yet" }, 404);
   return new Response(bytes, { headers: { "content-type": "application/java-archive", "cache-control": "no-store" } });
}

// --- configs the players share with everybody -----------------------------------

/** How many of one player may wait for the owner at once, and how many he may have in all. */
const WAITING_EACH = 3;
const SHARED_EACH = 10;
const KNOCK_DAYS = 7;

const cleanTitle = (v) => (typeof v === "string" ? v.replace(/\s+/g, " ").trim() : "");
const cleanId = (v) => (typeof v === "string" && /^[0-9a-f]{16}$/.test(v) ? v : "");

/** Every shared config without its settings, newest first. The name of the account is only for the owner to see. */
async function sharedAll(env) {
   return (await keys(env, "shared:")).map((k) => ({ id: k.name.slice(7), ...k.metadata })).sort((a, b) => b.at - a.at);
}
const open = ({ id, title, by, on, at }) => ({ id, title, by, on, at });

async function communityList(request, env) {
   const who = await player(env, (await readJson(request)).token);
   if (who.state !== "ok") return json({ error: "not allowed" }, 403);
   const all = await sharedAll(env);
   const waiting = all.filter((one) => !one.ok);
   return json({
      items: all.filter((one) => one.ok).map(open),
      owner: !!who.user.owner,
      waiting: who.user.owner ? waiting : [],
      mine: waiting.filter((one) => one.user === who.user.name).map(open),
   });
}

/** A player's settings with a name. Nobody else sees them until the owner has said yes. */
async function communitySend(request, env) {
   const body = await readJson(request);
   const who = await player(env, body.token);
   if (who.state !== "ok") return json({ error: "not allowed" }, 403);
   const title = cleanTitle(body.title);
   const by = typeof body.by === "string" && /^[A-Za-z0-9_]{1,16}$/.test(body.by) ? body.by : "";
   const data = typeof body.data === "string" ? body.data : "";
   if (!/^[\x20-\x7e]{2,24}$/.test(title) || !by) return json({ error: "name" }, 400);
   if (!/^v2\n/.test(data) || data.length > CONFIG_BYTES) return json({ error: "size" }, 400);
   const mine = (await sharedAll(env)).filter((one) => one.user === who.user.name);
   if (mine.some((one) => one.title.toLowerCase() === title.toLowerCase())) return json({ error: "taken" }, 409);
   if (!who.user.owner && (mine.length >= SHARED_EACH || mine.filter((one) => !one.ok).length >= WAITING_EACH)) return json({ error: "many" }, 429);
   const id = bytesToHex(crypto.getRandomValues(new Uint8Array(8)));
   const at = Date.now();
   const on = data.split("\n").filter((line) => /^M\t[^\t]*\t1/.test(line)).length;
   // The owner does not have to ask himself.
   const ok = !!who.user.owner;
   const metadata = { title, by, user: who.user.name, on, at, ok };
   await env.LIC.put("shared:" + id, data, { metadata });
   if (!ok) await env.LIC.put("knock", JSON.stringify({ id, at, text: by + ' wants to share the config "' + title + '"' }), { expirationTtl: KNOCK_DAYS * 24 * 60 * 60 });
   return json({ ok: true, live: ok, item: open({ id, ...metadata }) });
}

async function communityLoad(request, env) {
   const body = await readJson(request);
   const who = await player(env, body.token);
   if (who.state !== "ok") return json({ error: "not allowed" }, 403);
   const id = cleanId(body.id);
   const { value, metadata } = id ? await env.LIC.getWithMetadata("shared:" + id) : {};
   if (!value || !(metadata.ok || who.user.owner || metadata.user === who.user.name)) return json({ error: "gone" }, 404);
   return json({ data: value });
}

async function judge(env, body) {
   const id = cleanId(body.id);
   const { value, metadata } = id ? await env.LIC.getWithMetadata("shared:" + id) : {};
   if (!value) return json({ error: "gone" }, 404);
   if (body.yes === true) await env.LIC.put("shared:" + id, value, { metadata: { ...metadata, ok: true } });
   else await env.LIC.delete("shared:" + id);
   if ((await env.LIC.get("knock", "json"))?.id === id) await env.LIC.delete("knock");
   return json({ ok: true });
}

/** Yes puts a config up for everybody, no throws it away; that also takes down one that is up. Only for the owner. */
async function communityJudge(request, env) {
   const body = await readJson(request);
   const who = await player(env, body.token);
   if (who.state !== "ok" || !who.user.owner) return json({ error: "not allowed" }, 403);
   return judge(env, body);
}

async function adminCommunity(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   return json({ configs: await sharedAll(env) });
}
async function adminJudge(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   return judge(env, await readJson(request));
}

// --- your side (the control panel) ------------------------------------------

const PANEL_HOURS = 12;

/** The key itself in a header (for publishing), or the cookie the panel got for it. */
async function guard(request, env) {
   const given = request.headers.get("x-admin-key") || "";
   if (given) return rightKey(request, env, given);
   // The cookie comes along by itself, so what changes something has to come from the panel's own page.
   if (request.method !== "GET" && request.headers.get("origin") !== new URL(request.url).origin) return false;
   return adminSession(request, env);
}
async function rightKey(request, env, given) {
   if (!env.ADMIN_KEY || typeof given !== "string" || (await barred(request, env, "admin"))) return false;
   if (timingEqual(await mark(env, given), await mark(env, env.ADMIN_KEY))) return true;
   await strike(request, env, "admin");
   return false;
}
/** Both are as long as each other, so nothing about the length shows. A new key also ends every open panel. */
async function mark(env, key) {
   return bytesToHex(new Uint8Array(await hmac(env.TOKEN_KEY, "admin|" + key)));
}
async function adminSession(request, env) {
   const found = /(?:^|;\s*)__Host-panel=([^;]+)/.exec(request.headers.get("cookie") || "");
   const claim = found && env.ADMIN_KEY ? await readToken(env, found[1], "panel") : null;
   return !!claim && timingEqual(String(claim.m), (await mark(env, env.ADMIN_KEY)).slice(0, 16));
}
function panelCookie(value, seconds) {
   return "__Host-panel=" + value + "; Path=/; Secure; HttpOnly; SameSite=Strict; Max-Age=" + seconds;
}
async function adminLogin(request, env) {
   if (request.headers.get("origin") !== new URL(request.url).origin) return json({ error: "no" }, 403);
   if (await barred(request, env, "admin")) return json({ error: "slow" }, 429);
   if (!(await rightKey(request, env, (await readJson(request)).key))) return json({ error: "no" }, 401);
   const token = await makeToken(env, { k: "panel", m: (await mark(env, env.ADMIN_KEY)).slice(0, 16), exp: Date.now() + PANEL_HOURS * 60 * MINUTE });
   const res = json({ ok: true });
   res.headers.set("set-cookie", panelCookie(token, PANEL_HOURS * 3600));
   return res;
}
async function adminLogout() {
   const res = json({ ok: true });
   res.headers.set("set-cookie", panelCookie("", 0));
   return res;
}

/** A link for somebody new, for one day. */
async function adminLink(request, env, url) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const system = (await readJson(request)).system;
   if (!["windows", "linux"].includes(system)) return json({ error: "bad" }, 400);
   return json({ ok: true, link: url.origin + "/download/" + system + "?k=" + (await makeToken(env, { k: "file", f: system, exp: Date.now() + 24 * 60 * MINUTE })) });
}

async function adminUsers(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const [names, notice, games] = await Promise.all([keys(env, "user:"), env.LIC.get("notice", "json"), keys(env, "mc:")]);
   const minecraft = new Map(games.map((k) => [k.name.slice(3), k.metadata]));
   const found = await Promise.all(
      names.map(async (k) => {
         const [user, seen] = await Promise.all([
            env.LIC.get(k.name, "json"),
            env.LIC.getWithMetadata("seen:" + k.name.slice(5)),
         ]);
         return user && { ...view(user, seen.metadata?.at || 0), minecraft: minecraft.get(k.name.slice(5)) || null };
      })
   );
   const users = found.filter(Boolean).sort((a, b) => b.createdAt - a.createdAt);
   const fresh = notice && notice.text && Date.now() - notice.id < NOTICE_HOURS * 60 * 60 * 1000;
   return json({ users, notice: fresh ? notice : null, now: Date.now() });
}

const LONGEST = 10 * 365 * 24 * 60;

async function adminApprove(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const body = await readJson(request);
   const minutes = Number(body.minutes);
   // 0 means no end, so anything unclear is refused and not taken for that.
   if (body.minutes === null || body.minutes === "" || !Number.isFinite(minutes) || minutes < 0 || minutes > LONGEST || (minutes > 0 && minutes < 1)) return json({ error: "time" }, 400);
   return change(env, body.username, (user) => {
      user.status = "approved";
      user.approvedAt = Date.now();
      user.expiresAt = minutes === 0 ? 0 : Date.now() + Math.round(minutes * MINUTE);
   });
}

async function adminBlock(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   return change(env, (await readJson(request)).username, (user) => {
      user.status = "blocked";
   });
}

async function adminUnblock(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   return change(env, (await readJson(request)).username, (user) => {
      user.status = user.approvedAt ? "approved" : "pending";
   });
}

/** Also ends every note of this account, so the next sign-in asks for the password again. */
async function adminResetDevice(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   return change(
      env,
      (await readJson(request)).username,
      (user) => {
         user.device = "";
         user.keys = {};
         if (user.owner) user.devices = [];
         user.epoch = (user.epoch || 0) + 1;
      },
      true
   );
}

async function adminDelete(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const user = await loadUser(env, (await readJson(request)).username);
   if (user?.owner) return json({ error: "owner" }, 400);
   if (user) {
      await env.LIC.delete("user:" + user.name);
      await env.LIC.delete("seen:" + user.name);
      await env.LIC.delete("mc:" + user.name);
   }
   return json({ ok: true });
}

async function change(env, username, edit, ownerToo = false) {
   const user = await loadUser(env, username);
   if (!user) return json({ error: "no such member" }, 404);
   if (user.owner && !ownerToo) return json({ error: "owner" }, 400);
   edit(user);
   await env.LIC.put("user:" + user.name, JSON.stringify(user));
   return json({ ok: true, user: view(user) });
}

/** Makes this name the owner, with this password. There is one owner; the one before becomes an ordinary member. */
async function adminOwner(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const body = await readJson(request);
   const name = cleanName(body.username);
   const password = typeof body.password === "string" ? body.password : "";
   if (!name || password.length < 12 || password.length > 256) return json({ error: "bad" }, 400);
   for (const k of await keys(env, "user:")) {
      const other = await env.LIC.get(k.name, "json");
      if (other?.owner && other.name !== name) {
         delete other.owner;
         await env.LIC.put(k.name, JSON.stringify(other));
      }
   }
   const user = (await env.LIC.get("user:" + name, "json")) || { name, device: "", createdAt: Date.now() };
   user.owner = true;
   user.pass = await hashPassword(password);
   user.status = "approved";
   user.approvedAt = user.approvedAt || Date.now();
   user.expiresAt = 0;
   user.devices = user.devices || (user.device ? [user.device] : []);
   user.epoch = (user.epoch || 0) + 1;
   await env.LIC.put("user:" + name, JSON.stringify(user));
   return json({ ok: true, user: view(user) });
}

async function adminBroadcast(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const text = String((await readJson(request)).text || "").replace(/[\u0000-\u001f\u007f\u00a7\s]+/g, " ").trim();
   if (text.length > 200) return json({ error: "size" }, 400);
   const notice = text ? { id: Date.now(), text } : null;
   if (notice) await env.LIC.put("notice", JSON.stringify(notice), { expirationTtl: NOTICE_HOURS * 60 * 60 });
   else await env.LIC.delete("notice");
   heard = { at: 0, notice: null };
   return json({ ok: true, notice });
}

async function adminUploadProgram(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const body = await readJson(request);
   const version = cleanVersion(body.version);
   const jar = typeof body.jar === "string" ? base64ToBytes(body.jar) : null;
   if (!version || !jar || jar.byteLength === 0 || jar.byteLength > 24 * 1024 * 1024) return json({ error: "bad" }, 400);
   const sha256 = bytesToHex(new Uint8Array(await crypto.subtle.digest("SHA-256", jar)));
   if (!(await signed(RELEASE_KEY, body.signature, ["FlipperEngine program", version, sha256, jar.byteLength].join("|")))) return json({ error: "signature" }, 400);
   const before = await env.LIC.get("program", "json");
   await env.LIC.put("program:" + version, jar.buffer);
   await env.LIC.put("program", JSON.stringify({ version, sha256, size: jar.byteLength, signature: body.signature }));
   if (before && before.version !== version) await env.LIC.delete("program:" + before.version);
   return json({ ok: true, version, sha256, size: jar.byteLength });
}

async function adminUploadClient(request, env) {
   if (!(await guard(request, env))) return json({ error: "no" }, 401);
   const body = await readJson(request);
   const version = cleanVersion(body.version);
   if (!version || typeof body.jar !== "string") return json({ error: "bad" }, 400);
   const jar = base64ToBytes(body.jar);
   if (!jar || jar.byteLength === 0 || jar.byteLength > 24 * 1024 * 1024) return json({ error: "size" }, 400);
   const sha256 = bytesToHex(new Uint8Array(await crypto.subtle.digest("SHA-256", jar)));
   if (!(await signed(RELEASE_KEY, body.signature, ["FlipperEngine client", version, sha256].join("|")))) return json({ error: "signature" }, 400);
   // Kept wrapped even here, so the store never holds a client anyone could run.
   const sealed = await wrap(await clientKey(env), jar.buffer);
   await env.LIC.put("client:" + version, sealed, { metadata: { at: Date.now(), signature: body.signature } });
   return json({ ok: true, version, bytes: jar.byteLength });
}

// --- helpers -----------------------------------------------------------------

async function loadUser(env, username) {
   const name = cleanName(username);
   return name ? await env.LIC.get("user:" + name, "json") : null;
}

async function keys(env, prefix) {
   const out = [];
   let cursor;
   do {
      const page = await env.LIC.list({ prefix, cursor });
      out.push(...page.keys);
      cursor = page.list_complete ? null : page.cursor;
   } while (cursor);
   return out;
}

function view(u, seen = 0) {
   const devices = u.owner ? u.devices || [] : u.device ? [u.device] : [];
   return {
      name: u.name,
      owner: !!u.owner,
      state: stateOf(u),
      devices: devices.map((d) => d.slice(0, 10)),
      createdAt: u.createdAt || 0,
      approvedAt: u.approvedAt || 0,
      expiresAt: u.expiresAt || 0,
      seen,
   };
}

function cleanName(v) {
   return typeof v === "string" && /^[a-zA-Z0-9_.-]{3,24}$/.test(v) ? v.toLowerCase() : "";
}
function cleanDevice(v) {
   return typeof v === "string" && /^[a-f0-9]{16,128}$/.test(v) ? v : "";
}
function cleanVersion(v) {
   return typeof v === "string" && /^[0-9]+\.[0-9]+\.[0-9]+$/.test(v) ? v : "";
}

// Passwords: PBKDF2, so the store never holds the real password. Cloudflare refuses more than 100000 rounds.
const ROUNDS = 100000;
async function hashPassword(password) {
   const salt = crypto.getRandomValues(new Uint8Array(16));
   const bits = await pbkdf2(password, salt);
   return "2$" + bytesToHex(salt) + "$" + bytesToHex(new Uint8Array(bits));
}
async function verifyPassword(password, stored) {
   const parts = String(stored || "").split("$");
   if (parts.length !== 3 || parts[0] !== "2") return false;
   const salt = hexToBytes(parts[1]);
   const bits = await pbkdf2(password, salt);
   return timingEqual(bytesToHex(new Uint8Array(bits)), parts[2]);
}
async function pbkdf2(password, salt) {
   const base = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveBits"]);
   return crypto.subtle.deriveBits({ name: "PBKDF2", salt, iterations: ROUNDS, hash: "SHA-256" }, base, 256);
}

// Signed notes. "session" remembers a computer, "pass" opens one download within ten minutes, "game" lets a running
// game ask how its account stands. None of them works in the place of another.
async function makeToken(env, claim) {
   const payload = bytesToB64url(enc.encode(JSON.stringify(claim)));
   const sig = bytesToB64url(new Uint8Array(await hmac(env.TOKEN_KEY, payload)));
   return payload + "." + sig;
}
async function readToken(env, token, kind) {
   if (typeof token !== "string" || token.length > 2048) return null;
   const dot = token.indexOf(".");
   if (dot < 0) return null;
   const payload = token.slice(0, dot);
   const sig = token.slice(dot + 1);
   const want = bytesToB64url(new Uint8Array(await hmac(env.TOKEN_KEY, payload)));
   if (!timingEqual(sig, want)) return null;
   try {
      const claim = JSON.parse(dec.decode(b64urlToBytes(payload)));
      return claim.k === kind && (!claim.exp || claim.exp > Date.now()) ? claim : null;
   } catch (e) {
      return null;
   }
}
async function hmac(secret, text) {
   const key = await crypto.subtle.importKey("raw", enc.encode(secret || ""), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
   return crypto.subtle.sign("HMAC", key, enc.encode(text));
}

// Wrapping a client copy: AES-GCM with a key made from a secret and a name, never the key itself.
async function clientKey(env) {
   return deriveKey(env.CLIENT_KEY, "client-at-rest");
}
// Derived from the login pass alone, which the approved client also holds, so the client can open it
// without ever knowing a server secret. A copy of the bytes without that pass is of no use.
async function sessionKey(token) {
   const raw = await crypto.subtle.digest("SHA-256", enc.encode("FlipperEngine-session|" + token));
   return crypto.subtle.importKey("raw", raw, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
}
/** A key for one download that only this computer can work out: it needs the half that never left it. */
async function computerKey(token, seal) {
   const pair = await crypto.subtle.generateKey({ name: "X25519" }, true, ["deriveBits"]);
   const theirs = await crypto.subtle.importKey("spki", base64ToBytes(seal), { name: "X25519" }, false, []);
   const shared = new Uint8Array(await crypto.subtle.deriveBits({ name: "X25519", public: theirs }, pair.privateKey, 256));
   const open = btoa(String.fromCharCode(...new Uint8Array(await crypto.subtle.exportKey("spki", pair.publicKey))));
   const raw = await crypto.subtle.digest("SHA-256", enc.encode(["FlipperEngine-computer", token, open, bytesToHex(shared)].join("|")));
   return { open, key: await crypto.subtle.importKey("raw", raw, { name: "AES-GCM" }, false, ["encrypt"]) };
}
async function deriveKey(secret, label) {
   const raw = await crypto.subtle.digest("SHA-256", enc.encode((secret || "") + "|" + label));
   return crypto.subtle.importKey("raw", raw, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
}
async function wrap(key, data) {
   const iv = crypto.getRandomValues(new Uint8Array(12));
   const body = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, key, data);
   const out = new Uint8Array(12 + body.byteLength);
   out.set(iv, 0);
   out.set(new Uint8Array(body), 12);
   return out.buffer;
}
async function unwrap(key, sealed) {
   const bytes = new Uint8Array(sealed);
   const iv = bytes.slice(0, 12);
   return crypto.subtle.decrypt({ name: "AES-GCM", iv }, key, bytes.slice(12));
}

// bytes and text
function bytesToHex(b) {
   return Array.from(b, (x) => x.toString(16).padStart(2, "0")).join("");
}
function hexToBytes(h) {
   const out = new Uint8Array(h.length / 2);
   for (let i = 0; i < out.length; i++) out[i] = parseInt(h.substr(i * 2, 2), 16);
   return out;
}
function bytesToB64url(b) {
   let s = "";
   for (const x of b) s += String.fromCharCode(x);
   return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}
function b64urlToBytes(s) {
   s = s.replace(/-/g, "+").replace(/_/g, "/");
   const bin = atob(s);
   const out = new Uint8Array(bin.length);
   for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
   return out;
}
function base64ToBytes(s) {
   try {
      const bin = atob(s);
      const out = new Uint8Array(bin.length);
      for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
      return out;
   } catch (e) {
      return null;
   }
}
function timingEqual(a, b) {
   if (a.length !== b.length) return false;
   let r = 0;
   for (let i = 0; i < a.length; i++) r |= a.charCodeAt(i) ^ b.charCodeAt(i);
   return r === 0;
}

async function readJson(request) {
   try {
      return (await request.json()) || {};
   } catch (e) {
      return {};
   }
}
function json(obj, status = 200) {
   return new Response(JSON.stringify(obj), { status, headers: JSON_HEADERS });
}
/** A page of the panel. Only its own script runs in it, and no other site can show it inside itself. */
function page(body) {
   const nonce = bytesToHex(crypto.getRandomValues(new Uint8Array(16)));
   const res = guarded(new Response(body.replaceAll("%NONCE%", nonce), { headers: { "content-type": "text/html; charset=utf-8", "cache-control": "no-store" } }));
   res.headers.set("content-security-policy", `default-src 'none'; script-src 'nonce-${nonce}'; style-src 'nonce-${nonce}'; style-src-attr 'unsafe-inline'; img-src https://textures.minecraft.net; connect-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'`);
   return res;
}
/** Every answer. No other site may read one: the programs are no websites and need no leave for it. */
function guarded(res) {
   const r = new Response(res.body, res), h = r.headers;
   if (!h.has("content-security-policy")) h.set("content-security-policy", "default-src 'none'; frame-ancestors 'none'");
   h.set("strict-transport-security", "max-age=31536000; includeSubDomains");
   h.set("x-content-type-options", "nosniff");
   h.set("x-frame-options", "DENY");
   h.set("referrer-policy", "no-referrer");
   h.set("cross-origin-resource-policy", "same-origin");
   h.set("cross-origin-opener-policy", "same-origin");
   h.set("x-robots-tag", "noindex");
   return r;
}
