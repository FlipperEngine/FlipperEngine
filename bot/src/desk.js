// FlipperBot's desk: the buttons and forms of tickets, staff applications and reviews.
import { byPerson, list } from "./trap.js";
import { TICKETS, STAFF, REVIEW, help } from "./words.js";

const V2 = 32768, HIDDEN = 64, VIEW = 1024n, MANAGE = 16n, ADMIN = 8n;
const MEMBER = 1024 + 2048 + 16384 + 32768 + 65536, DAY = 86400000, MOST_TICKETS = 45;
const NOBODY = { parse: [] };
const text = (content) => ({ type: 10, content });
const line = { type: 14, divider: true, spacing: 1 };
const box = (...components) => ({ type: 17, accent_color: 0xf6f6f7, components });
const button = (custom_id, label, emoji, style) => ({ type: 2, custom_id, label, style, emoji: { name: emoji } });
const row = (...components) => ({ type: 1, components });
const note = (content) => ({ type: 4, data: { content, flags: HIDDEN, allowed_mentions: NOBODY } });
/** What somebody wrote stays inside its quote and cannot dress up as the bot's own words. */
const quote = (said) => said.trim().replace(/\n{3,}/g, "\n\n").split("\n").map((l) => "> " + l.replace(/^[#>\-*\s]+/, "").replace(/([*_`~|[\]])/g, "\\$1")).join("\n");
const plain = (said) => said.replace(/([*_`~|[\]<>#])/g, "\\$1").replace(/\s+/g, " ").trim();
const style = (name) => String.fromCodePoint(0x1d5a0 + name.toUpperCase().charCodeAt(0) - 65) + name.slice(1);

function form(custom_id, title, questions) {
   return { type: 9, data: { custom_id, title, components: questions.map((q) => ({ type: 18, label: q.label, ...(q.hint ? { description: q.hint } : {}),
      component: q.pick ? { type: 3, custom_id: q.id, required: true, options: q.pick.map((p) => ({ label: p, value: p })) }
         : { type: 4, custom_id: q.id, style: q.long ? 2 : 1, required: !q.optional, min_length: q.optional ? 0 : 2, max_length: q.max || 900 } })) } };
}
function answers(data) {
   const said = {};
   for (const c of data.components) { const x = c.component || c.components?.[0]; if (x) said[x.custom_id] = String(x.values ? x.values[0] ?? "" : x.value ?? ""); }
   return said;
}

/** Discord signs everything it sends here. */
export async function fromDiscord(request, body, env) {
   const bytes = (hex) => new Uint8Array((hex || "").match(/../g)?.map((b) => parseInt(b, 16)) || []);
   const signature = bytes(request.headers.get("x-signature-ed25519")), time = request.headers.get("x-signature-timestamp") || "";
   if (signature.length !== 64) return false;
   const key = await crypto.subtle.importKey("raw", bytes(env.PUBKEY), { name: "Ed25519" }, false, ["verify"]);
   return crypto.subtle.verify({ name: "Ed25519" }, key, signature, new TextEncoder().encode(time + body));
}

/** Gives the answer for right now; what takes longer goes to later(). */
export async function answer(i, { env, call, memory, later, video }) {
   if (i.type === 1) return { type: 1 };
   if (i.guild_id !== env.GUILD || !i.member) return note("This only works in the FlipperEngine server.");
   const who = i.member.user, [what, more] = (i.data?.custom_id || "").split(":"), rights = BigInt(i.member.permissions || 0);
   const has = (ids) => list(ids).some((r) => i.member.roles?.includes(r)), staff = (rights & (ADMIN | MANAGE)) !== 0n || has(env.STAFF);
   const bought = (rights & ADMIN) !== 0n || has(env.BUYERS), only = () => note(`Only <@&${list(env.BUYERS)[0]}> can write a review. You get that role when you buy FlipperEngine.`);

   if (i.type === 3) {
      if (what === "tickets" && TICKETS[i.data.values?.[0]]) {
         const kind = i.data.values[0];
         later(fresh(i, call));
         return form("ticket:" + kind, TICKETS[kind].title, TICKETS[kind].ask);
      }
      if (what === "ticket" && TICKETS[more]) return form("ticket:" + more, TICKETS[more].title, TICKETS[more].ask);
      if (what === "review") return !bought ? only() : form("review", "Your review", REVIEW);
      if (what === "staff") {
         if (more !== "2") return form("staff:1", "Become staff, 1 of 2", STAFF[0]);
         return form("staff:2", "Become staff, 2 of 2", STAFF[1]);
      }
      if (what === "close" || what === "delete") {
         const [, kind, opener] = /^ticket (\w+) (\d+)/.exec(i.channel?.topic || "") || [];
         if (!opener || (!staff && (what === "delete" || who.id !== opener))) return note("Only the staff can do that.");
         if (what === "delete") { later(call("DELETE", `/channels/${i.channel_id}`, null, "Ticket deleted")); return { type: 6 }; }
         if (kind === "closed") return note("This ticket is closed already. The staff can delete it with the red button.");
         later(close(i.channel, opener, who, call).then((ok) => tell(i, env, call, ok ? "The ticket is closed." : "That did not work. Try it again in a minute.")));
         return { type: 5, data: { flags: HIDDEN } };
      }
   }
   if (i.type === 5) {
      const said = answers(i.data);
      if (what === "review") {
         if (!bought) return only();
         const stars = [...(said.stars || "")].filter((c) => c === "⭐").length;
         if (stars < 1 || stars > 5) return note("Pick between one and five stars.");
         if (/https?:|discord\.gg|discord\.com\/invite|www\./i.test(said.title + " " + said.text)) return note("Links are not allowed in a review. Try it again without the link.");
         if (!(await memory.once("review " + who.id, DAY))) return note("One review a day is enough. Come back tomorrow.");
         later(call("POST", `/channels/${env.REVIEWS}/messages`, reviewCard(who, stars, said)).then(async (r) => { if (!r.ok) { console.log("review", r.status, JSON.stringify(r.data)); await memory.forget("review " + who.id); await tell(i, env, call, "Something went wrong and your review was not posted. Try it again."); } }));
         return note(`Thank you! Your review is in <#${env.REVIEWS}>.`);
      }
      if (what === "staff" && more === "1") {
         await memory.keep("staff " + who.id, said, DAY);
         return { type: 4, data: { flags: HIDDEN, content: "👁  Half of it is done. Five more questions and your application is on its way.", components: [row(button("staff:2", "Go on", "➡️", 1))] } };
      }
      if (what === "staff" && more === "2") {
         const first = await memory.read("staff " + who.id);
         if (!first) return note("Your first answers are gone. Press Apply for Staff again.");
         later(open(i, "staff", { ...first, ...said }, STAFF.flat(), { env, call, memory }).then((ok) => ok && memory.forget("staff " + who.id)));
         return { type: 5, data: { flags: HIDDEN } };
      }
      if (what === "ticket" && TICKETS[more]) {
         later(open(i, more, said, TICKETS[more].ask, { env, call, memory, video }));
         return { type: 5, data: { flags: HIDDEN } };
      }
   }
   return note("That button does not work any more.");
}

/** The menu of the tickets. */
export function menu(id = "tickets") {
   return row({ type: 3, custom_id: id, placeholder: "Pick what fits", options: Object.entries(TICKETS).map(([value, t]) => ({ value, label: t.title, description: t.about, emoji: { name: t.icon } })) });
}
/** A menu keeps showing what somebody picked and does not take the same pick twice. With another name it starts anew. */
async function fresh(i, call) {
   const keep = [], clean = (x) => {
      if (Array.isArray(x)) return x.map(clean);
      if (!x || typeof x !== "object") return x;
      if (x.attachment_id) {
         const filename = new URL(x.url).pathname.split("/").pop();
         keep.push({ id: x.attachment_id, filename });
         return { url: "attachment://" + filename };
      }
      return Object.fromEntries(Object.entries(x).filter(([k]) => k !== "id" || x.name).map(([k, v]) => [k, clean(v)]));
   };
   const parts = i.message.components.filter((c) => c.type !== 1).map(clean);
   const r = await call("PATCH", `/channels/${i.channel_id}/messages/${i.message.id}`, { flags: V2, allowed_mentions: NOBODY, components: [...parts, menu(i.data.custom_id === "tickets" ? "tickets:again" : "tickets")], attachments: keep });
   if (!r.ok) console.log("menu", r.status, JSON.stringify(r.data));
}

const tell = (i, env, call, content) => call("PATCH", `/webhooks/${env.APP}/${i.token}/messages/@original`, { content, allowed_mentions: NOBODY });

async function open(i, kind, said, questions, { env, call, memory, video }) {
   const who = i.member.user, topic = `ticket ${kind} ${who.id}`, lock = "opening " + topic;
   // Two quick presses must not make two rooms.
   if (!(await memory.once(lock, 20000))) return void (await tell(i, env, call, "Your ticket is being opened."));
   try {
      const rooms = await call("GET", `/guilds/${env.GUILD}/channels`);
      if (!rooms.ok) throw new Error("rooms " + rooms.status);
      const mine = rooms.data.filter((c) => c.parent_id === env.TICKETS), there = mine.find((c) => c.topic === topic);
      if (there) {
         // Discord takes the way in away from somebody who leaves the server.
         await call("PUT", `/channels/${there.id}/permissions/${who.id}`, { type: 1, allow: String(MEMBER), deny: "0" });
         return void (await tell(i, env, call, `You already have one open: <#${there.id}>`));
      }
      if (mine.length >= MOST_TICKETS) return void (await tell(i, env, call, "There are too many open tickets right now. Try it again later."));
      const t = kind === "staff" ? { title: "Staff Application", icon: "🛡️" } : TICKETS[kind];
      const room = await call("POST", `/guilds/${env.GUILD}/channels`, { name: `⟨${t.icon}⟩・${style(kind)}-${who.username.replace(/[^\w-]/g, "").slice(0, 30) || who.id.slice(-4)}`, type: 0, parent_id: env.TICKETS, topic,
         permission_overwrites: [{ id: env.GUILD, type: 0, allow: "0", deny: String(VIEW) }, { id: env.APP, type: 1, allow: String(MEMBER), deny: "0" }, { id: who.id, type: 1, allow: String(MEMBER), deny: "0" }, ...list(env.STAFF).map((id) => ({ id, type: 0, allow: String(MEMBER), deny: "0" }))] });
      if (!room.ok) throw new Error("room " + room.status + JSON.stringify(room.data));
      const card = await call("POST", `/channels/${room.data.id}/messages`, ticketCard(who, t, said, questions));
      if (!card.ok) { await call("DELETE", `/channels/${room.data.id}`); throw new Error("card " + card.status + JSON.stringify(card.data)); }
      await tell(i, env, call, `Your ticket is open: <#${room.data.id}>`);
      const aid = help(kind, said);
      if (aid) {
         const sent = await call("POST", `/channels/${room.data.id}/messages`, helpCard(aid, video));
         if (!sent.ok) console.log("help", sent.status, JSON.stringify(sent.data));
      }
      return true;
   } catch (e) {
      console.log("ticket", kind, e.message);
      await tell(i, env, call, "Something went wrong and no ticket was opened. Try it again in a minute.");
   }
}

export function ticketCard(who, t, said, questions) {
   const shown = questions.filter((q) => said[q.id]?.trim());
   // A message holds 4000 letters. Only when it would not fit, the long answers get shorter.
   const parts = shown.map((q) => quote(said[q.id])), room = parts.join("").length > 3300 ? Math.floor(3300 / parts.length) : Infinity;
   return { flags: V2, allowed_mentions: { users: [who.id] }, components: [
      box(text(`## ${t.icon}  ${t.title}\n<@${who.id}> opened this ticket. The staff answers here.`), line,
         ...shown.map((q, n) => text(`**${q.label}**\n${parts[n].length > room ? parts[n].slice(0, room) + "…" : parts[n]}`))),
      row(button("close", "Close", "🔒", 2))] };
}
export function helpCard(aid, video) {
   const card = { flags: V2, allowed_mentions: NOBODY, components: [box(text("## 👁  This may help already"), text(aid.text), ...(aid.video && video ? [{ type: 12, items: [{ media: { url: "attachment://how-to-install.mp4" }, description: "How to install FlipperEngine" }] }] : []), line, text("-# Still stuck? Write it here, a person reads it too."))] };
   if (!aid.video || !video) return card;
   const body = new FormData();
   body.append("payload_json", JSON.stringify({ ...card, attachments: [{ id: 0, filename: "how-to-install.mp4" }] }));
   body.append("files[0]", new Blob([video], { type: "video/mp4" }), "how-to-install.mp4");
   return body;
}
export function reviewCard(who, stars, said) {
   const picture = who.avatar ? `https://cdn.discordapp.com/avatars/${who.id}/${who.avatar}.png?size=128` : `https://cdn.discordapp.com/embed/avatars/${Number((BigInt(who.id) >> 22n) % 6n)}.png`;
   return { flags: V2, allowed_mentions: NOBODY, components: [box(
      { type: 9, components: [text(`<@${who.id}>\n**Rating**\n${"⭐".repeat(stars)}`), text(`**Title**\n${plain(said.title)}`)], accessory: { type: 11, media: { url: picture } } },
      text(`**Review**\n${quote(said.text)}`), text(`-# 👁  FlipperEngine review ・ <t:${Math.floor(Date.now() / 1000)}:D>`))] };
}
async function close(room, opener, by, call) {
   const gone = await call("PUT", `/channels/${room.id}/permissions/${opener}`, { type: 1, allow: "0", deny: String(VIEW) });
   // Not found: they left the server and cannot see the ticket anyway.
   if (!gone.ok && gone.status !== 404) return void console.log("close", gone.status, JSON.stringify(gone.data));
   // With another topic the same person can open a new one.
   const shut = await call("PATCH", `/channels/${room.id}`, { topic: `ticket closed ${opener}`, ...(room.name ? { name: room.name.replace(/⟨.*?⟩/u, "⟨🔒⟩") } : {}) });
   if (!shut.ok) return void console.log("close", shut.status, JSON.stringify(shut.data));
   await call("POST", `/channels/${room.id}/messages`, { flags: V2, allowed_mentions: NOBODY, components: [box(text(`🔒  <@${by.id}> closed this ticket. <@${opener}> does not see it any more.`)), row(button("delete", "Delete", "🗑️", 4))] });
   return true;
}

/** Nobody writes into the reviews by hand: the words go away and the form is offered instead. */
export async function tidyReviews(env, call, now = Date.now()) {
   const room = await call("GET", `/channels/${env.REVIEWS}/messages?limit=50`);
   if (!room.ok) return console.log("cannot read the reviews", room.status);
   const offers = room.data.filter((m) => m.author.id === env.APP && m.content?.startsWith("👁  <@") && m.id !== env.REVIEWCARD), asked = new Set();
   for (const m of offers) {
      if (now - Date.parse(m.timestamp) > 60000) await call("DELETE", `/channels/${env.REVIEWS}/messages/${m.id}`);
      else for (const u of m.mentions || []) asked.add(u.id);
   }
   for (const m of room.data.filter(byPerson).slice(0, 10)) {
      await call("DELETE", `/channels/${env.REVIEWS}/messages/${m.id}`);
      if (asked.has(m.author.id)) continue;
      asked.add(m.author.id);
      await call("POST", `/channels/${env.REVIEWS}/messages`, { content: `👁  <@${m.author.id}> press the button and write your review there.`, allowed_mentions: { users: [m.author.id] }, components: [row(button("review", "Write a review", "⭐", 1))] });
   }
}
