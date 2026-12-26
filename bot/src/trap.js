// FlipperBot's trap: it looks into the room nobody may write in and removes whoever did,
// at once when eye.js hears of it and once a minute in any case.
//
// LIVE "1" kicks. Anything else only writes into the log what it would have done.
// The bot's token is the secret DISCORD_TOKEN and is never in here.
const WHY = "FlipperBot: wrote in do-not-message", DAY = 86400;
const API = "https://discord.com/api/v10", ADMIN = 8n, MOST = 4, PEOPLE = "⟨📈⟩・𝖬embers: ";

/** Talks to Discord as the bot. */
export function caller(env, ask = fetch) {
   return async function call(method, path, body, why, tries = 3) {
      const form = body instanceof FormData;
      const res = await ask(API + path, {
         method,
         headers: { authorization: "Bot " + env.DISCORD_TOKEN, "user-agent": "DiscordBot (https://flipperengine.pages.dev, 1.0)", ...(form ? {} : { "content-type": "application/json" }), ...(why ? { "x-audit-log-reason": why } : {}) },
         body: form ? body : body && JSON.stringify(body),
      });
      const text = await res.text();
      if (res.status === 429 && tries > 1) {
         // Discord says how long to wait. Longer than a few seconds is not worth it.
         const wait = Number(JSON.parse(text || "{}").retry_after) || 1;
         if (wait <= 5) {
            await new Promise((done) => setTimeout(done, wait * 1000 + 100));
            return call(method, path, body, why, tries - 1);
         }
      }
      return { ok: res.ok, status: res.status, data: text ? JSON.parse(text) : null };
   };
}

/** Several ids in one setting. */
export const list = (ids) => (ids || "").split(",").filter(Boolean);

/** Joins, pins and the bots' own words are not somebody writing. */
export const byPerson = (m) => !m.author.bot && !m.webhook_id && (m.type === 0 || m.type === 19 || m.type === 20);

export async function run(env, now, ask = fetch) {
   if (!env.DISCORD_TOKEN) return console.log("no token yet");
   const live = env.LIVE === "1";
   const call = caller(env, ask);

   const room = await call("GET", `/channels/${env.ROOM}/messages?limit=50`);
   if (!room.ok) return console.log("cannot read the room", room.status);
   const wrote = room.data.filter((m) => m.id !== env.CARD && byPerson(m));
   let kicked = 0;

   if (wrote.length) {
      const guild = await call("GET", `/guilds/${env.GUILD}`);
      // Without knowing who the staff is, nobody is touched.
      if (!guild.ok) return console.log("cannot read the server", guild.status);
      const staff = new Set([...guild.data.roles.filter((r) => BigInt(r.permissions) & ADMIN).map((r) => r.id), ...list(env.STAFF)]);
      for (const id of [...new Set(wrote.map((m) => m.author.id))].slice(0, MOST)) {
         const member = await call("GET", `/guilds/${env.GUILD}/members/${id}`);
         if (!member.ok && member.status !== 404) continue;
         const spared = member.ok && (id === guild.data.owner_id || member.data.roles.some((r) => staff.has(r)));
         console.log(live ? "live" : "trial", id, !member.ok ? "has left" : spared ? "is staff" : "is caught");
         if (!live) continue;
         if (member.ok && !spared) {
            // The letter has to go first: afterwards the bot shares no server with them.
            const letter = await call("POST", "/users/@me/channels", { recipient_id: id });
            const sent = letter.ok && (await call("POST", `/channels/${letter.data.id}/messages`, { content: `👁  You wrote in the room of FlipperEngine that is only there to catch spam bots, so you were kicked.\nWas it a mistake? You can come back: ${env.INVITE}\nIf you did not write there yourself, somebody else is using your account. Change your password.` }));
            // Discord only clears somebody's words out of every room with a ban, so it is a ban that is lifted at once.
            const gone = await call("PUT", `/guilds/${env.GUILD}/bans/${id}`, { delete_message_seconds: DAY }, WHY);
            if (gone.ok) {
               kicked++;
               await call("DELETE", `/guilds/${env.GUILD}/bans/${id}`, null, WHY);
               continue;
            }
            console.log("could not kick", id, gone.status);
            // The letter would not be true.
            if (sent?.ok) await call("DELETE", `/channels/${letter.data.id}/messages/${sent.data.id}`);
         }
         for (const m of wrote.filter((m) => m.author.id === id).slice(0, 3)) await call("DELETE", `/channels/${env.ROOM}/messages/${m.id}`);
      }
   }

   if (live) {
      // A ban of ours that could not be lifted before is lifted now. Bans by people are left alone.
      const bans = await call("GET", `/guilds/${env.GUILD}/bans?limit=1000`);
      for (const b of (bans.ok ? bans.data : []).filter((b) => b.reason === WHY).slice(0, MOST)) await call("DELETE", `/guilds/${env.GUILD}/bans/${b.user.id}`, null, WHY);

      const card = await call("GET", `/channels/${env.ROOM}/messages/${env.CARD}`);
      const old = card.ok ? Number(/\*\*(\d+)\*\* kicked so far/.exec(JSON.stringify(card.data.components))?.[1] ?? -1) : null;
      if (old !== null && (old < 0 || kicked)) {
         const file = findFile(card.data.components);
         const shown = await call("PATCH", `/channels/${env.ROOM}/messages/${env.CARD}`, { flags: 32768, allowed_mentions: { parse: [] }, components: cardFor(Math.max(0, old) + kicked, env), attachments: [{ id: file, filename: "do-not-message.gif" }] });
         if (!shown.ok) console.log("card", shown.status);
      }
   }

   // Discord lets a room be renamed twice in ten minutes.
   if (Math.floor(now / 60000) % 10 === 0) {
      const [guild, voice] = await Promise.all([call("GET", `/guilds/${env.GUILD}?with_counts=true`), call("GET", `/channels/${env.PEOPLE}`)]);
      const name = guild.ok && PEOPLE + guild.data.approximate_member_count;
      if (name && voice.ok && voice.data.name !== name) await call("PATCH", `/channels/${env.PEOPLE}`, { name });
   }
}

function findFile(components) {
   for (const c of components[0].components) for (const i of c.items || []) return i.media.attachment_id;
}
export function cardFor(count, env) {
   const text = (content) => ({ type: 10, content }), line = { type: 14, divider: true, spacing: 1 };
   return [{ type: 17, accent_color: 0xf6f6f7, components: [
      text("## 🚫  DO NOT SEND ANY MESSAGES HERE"),
      text("```\nAnyone who does is kicked from the server.\nThis room is for spam bots: they write in the\nfirst room they can see. A real person has no\nreason to write here.\n```"),
      line, text(`👁  **${count}** kicked so far`), line,
      text(`**Kicked by mistake?** You can come back: the message you get has the link.\nLooking for a place to talk? Go to <#${env.CHAT}>`),
      { type: 12, items: [{ media: { url: "attachment://do-not-message.gif" }, description: "A chrome eye beside the words DO NOT MESSAGE" }] },
   ] }];
}
