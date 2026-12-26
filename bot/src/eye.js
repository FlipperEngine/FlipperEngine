// FlipperBot's open eye: one lasting line to Discord, so that a message is noticed the moment it is written.
// It hears that somebody wrote and in which room, never what: the bot has no right to read messages.
import { DurableObject } from "cloudflare:workers";
import { run, caller, byPerson } from "./trap.js";
import { tidyReviews } from "./desk.js";

const INTENTS = 1 << 9, HOME = "wss://gateway.discord.gg", AGAIN = 120000;

export class Eye extends DurableObject {
   constructor(state, env) {
      super(state, env);
      this.store = state.storage;
      this.line = null;
      this.turn = Promise.resolve();
   }

   /** Called every minute: looks through the rooms once and opens the line if it is shut. */
   async wake(now) {
      if (!this.env.DISCORD_TOKEN) return "no token";
      if (!this.line || Date.now() - this.heard > 100000) await this.connect().catch((e) => console.log("line", e.message));
      await this.next(() => run(this.env, now));
      await this.next(() => tidyReviews(this.env, caller(this.env)));
      for (const [k, v] of await this.store.list({ prefix: "m " })) if (v.until < Date.now()) await this.store.delete(k);
      return this.ready ? "open" : "shut";
   }
   /** One look at a time, so that nobody is counted twice. */
   next(look) {
      return (this.turn = this.turn.then(look).catch((e) => console.log("look", e.message)));
   }

   async connect() {
      this.hang(this.line);
      const session = await this.store.get("session");
      // Discord allows a thousand new sessions a day; going on with the old one is free.
      if (!session && Date.now() - ((await this.store.get("began")) || 0) < AGAIN) return;
      const res = await fetch((session?.url || HOME).replace("wss:", "https:") + "/?v=10&encoding=json", { headers: { upgrade: "websocket" } });
      if (!res.webSocket) throw new Error("no line " + res.status);
      const line = (this.line = res.webSocket);
      this.heard = Date.now();
      this.seq = session?.seq ?? null;
      this.session = session || null;
      line.accept();
      line.addEventListener("message", (e) => line === this.line && this.hear(line, JSON.parse(e.data)).catch((x) => console.log("hear", x.message)));
      line.addEventListener("close", (e) => {
         console.log("line shut", e.code);
         // After these Discord does not take the old session back.
         if ([1000, 1001, 4004, 4007, 4009, 4010, 4013, 4014].includes(e.code) && line === this.line) this.ctx.waitUntil(this.store.delete("session"));
         this.hang(line);
      });
      line.addEventListener("error", () => this.hang(line));
   }
   hang(line) {
      if (!line || line !== this.line) return;
      clearInterval(this.beat);
      this.line = null;
      this.ready = false;
      // Any code but 1000 and 1001 keeps the session.
      try { line.close(4900, "again"); } catch (e) {}
   }

   async hear(line, { op, d, s, t }) {
      this.heard = Date.now();
      const say = (m) => line.send(JSON.stringify(m));
      if (s) this.seq = s;
      if (op === 10) {
         clearInterval(this.beat);
         this.beat = setInterval(() => {
            try { say({ op: 1, d: this.seq }); } catch (e) { this.hang(line); }
            if (this.session) this.ctx.waitUntil(this.store.put("session", { ...this.session, seq: this.seq }));
         }, d.heartbeat_interval);
         if (this.session) return say({ op: 6, d: { token: this.env.DISCORD_TOKEN, session_id: this.session.id, seq: this.seq } });
         await this.store.put("began", Date.now());
         return say({ op: 2, d: { token: this.env.DISCORD_TOKEN, intents: INTENTS, properties: { os: "linux", browser: "flipperbot", device: "flipperbot" }, presence: { since: null, afk: false, status: "online", activities: [{ name: "do-not-message", type: 3 }] } } });
      }
      if (op === 1) return say({ op: 1, d: this.seq });
      if (op === 7) return this.hang(line);
      if (op === 9) {
         if (!d) await this.store.delete("session");
         return this.hang(line);
      }
      if (t === "READY") {
         this.session = { id: d.session_id, url: d.resume_gateway_url };
         await this.store.put("session", { ...this.session, seq: this.seq });
      }
      if (t === "READY" || t === "RESUMED") { this.ready = true; console.log("line", t); }
      if (t === "MESSAGE_CREATE" && byPerson(d)) {
         // The clock is told as one minute past, so that this look leaves the member count alone.
         if (d.channel_id === this.env.ROOM) await this.next(() => run(this.env, 60000));
         if (d.channel_id === this.env.REVIEWS) await this.next(() => tidyReviews(this.env, caller(this.env)));
      }
   }

   // A small memory for the desk. Everything in it ends.
   async keep(key, value, ms) { await this.store.put("m " + key, { value, until: Date.now() + ms }); }
   async read(key) { const v = await this.store.get("m " + key); return v && v.until > Date.now() ? v.value : null; }
   async forget(key) { await this.store.delete("m " + key); }
   async once(key, ms) { if ((await this.read(key)) !== null) return false; await this.keep(key, true, ms); return true; }
}
