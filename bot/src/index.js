// FlipperBot. trap.js guards the room nobody may write in, desk.js runs tickets, applications and reviews,
// eye.js keeps the line to Discord open. The bot's token is the secret DISCORD_TOKEN and is never in here.
import { run, caller } from "./trap.js";
import { answer, fromDiscord } from "./desk.js";
import video from "./how-to-install.mp4";
export { Eye } from "./eye.js";

const eye = (env) => env.EYE.get(env.EYE.idFromName("eye"));

export default {
   async scheduled(event, env) {
      try {
         console.log("eye", await eye(env).wake(event.scheduledTime));
      } catch (e) {
         // Without the lasting line the rooms are still looked after once a minute.
         console.log("eye", e.message);
         await run(env, event.scheduledTime);
      }
   },
   async fetch(request, env, ctx) {
      if (request.method !== "POST" || new URL(request.url).pathname !== "/discord") return new Response(null, { status: 404 });
      const body = await request.text();
      if (!(await fromDiscord(request, body, env))) return new Response("bad signature", { status: 401 });
      return Response.json(await answer(JSON.parse(body), { env, call: caller(env), memory: eye(env), later: (p) => ctx.waitUntil(p), video }));
   },
};
