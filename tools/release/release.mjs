// Signs and publishes a built version: clients, packages, then the program that updates itself. The server and the site are published on their own.
//   NODE_USE_ENV_PROXY=1 node tools/release/release.mjs <folder> <version> [--check] [--clients]
// --clients publishes the clients alone, for a small fix like 1.0.17+1: they come down with every Inject, the program stays.
// RELEASE_SEED (hex or base64) signs and is only read from the environment. The admin key and the Cloudflare token are added by the proxy of the cloud
// environment; elsewhere ADMIN_KEY and CLOUDFLARE_API_TOKEN are used. --check signs and verifies and sends nothing.
import { createHash, createPrivateKey, createPublicKey, sign, verify } from "node:crypto";
import { readFileSync } from "node:fs";
import { join } from "node:path";

const flags = process.argv.slice(2).filter((word) => word.startsWith("--"));
const [folder, version] = process.argv.slice(2).filter((word) => !word.startsWith("--"));
const check = flags.includes("--check"), only = flags.includes("--clients");
if (!folder || !/^\d+\.\d+\.\d+$/.test(version || "")) throw Error("release.mjs <folder> <version> [--check] [--clients]");
const SERVER = process.env.LICENSE_SERVER || "https://flipperengine-license.pages.dev";
const STORE = "https://api.cloudflare.com/client/v4/accounts/30d01bbd3326439840453603eb0bbf4c/storage/kv/namespaces/f173dc96bdb94a8d976b9a91edfa4ca4/values/";
const PIECE = 20 * 1024 * 1024;
const trusted = readFileSync(new URL("../../server/src/worker.js", import.meta.url), "utf8").match(/const RELEASE_KEY = "([^"]+)"/)[1];

const given = (process.env.RELEASE_SEED || "").trim();
if (!given) throw Error("RELEASE_SEED is not set");
const seed = (/^[0-9a-f]{64}$/i.test(given) ? Buffer.from(given, "hex") : Buffer.from(given, "base64")).subarray(-32);
if (seed.length !== 32) throw Error("RELEASE_SEED is not a seed");
const key = createPrivateKey({ key: Buffer.concat([Buffer.from("302e020100300506032b657004220420", "hex"), seed]), format: "der", type: "pkcs8" });
const open = createPublicKey(key);
if (open.export({ format: "der", type: "spki" }).toString("base64") !== trusted) throw Error("RELEASE_SEED does not belong to the RELEASE_KEY of the server");

const sha = (data) => createHash("sha256").update(data).digest("hex");
function signed(...parts) {
   const text = Buffer.from(parts.join("|"));
   const signature = sign(null, text, key);
   if (!verify(null, text, open, signature)) throw Error("bad signature");
   return signature.toString("base64");
}

async function admin(path, body) {
   const headers = { "content-type": "application/json", "user-agent": "java-http-client/21", "x-admin-key": process.env.ADMIN_KEY || "from-the-proxy" };
   const answer = await fetch(SERVER + path, { method: "POST", headers, body: JSON.stringify(body) });
   if (!answer.ok) throw Error(`${path} ${answer.status} ${await answer.text()}`);
}

async function store(name, value) {
   const form = new FormData();
   form.append("value", new Blob([value]));
   form.append("metadata", "{}");
   const headers = { authorization: "Bearer " + (process.env.CLOUDFLARE_API_TOKEN || "from-the-proxy") };
   const answer = await fetch(STORE + encodeURIComponent(name), { method: "PUT", headers, body: form });
   if (!answer.ok) throw Error(`${name} ${answer.status} ${await answer.text()}`);
}

const file = (name) => readFileSync(join(folder, name));
const clients = ["1.21.1", "1.21.11"].map((game) => ({ game, jar: file(`client-${game}.jar`) }));
const packages = only ? [] : [["windows", "FlipperEngineV2.1-windows.zip"], ["linux", "FlipperEngine.jar"]].map(([system, name]) => ({ system, name, data: file(name) }));
const program = only ? null : file("FlipperEngineV2.1.jar");

for (const { game, jar } of clients) {
   const signature = signed("FlipperEngine client", game, sha(jar));
   if (!check) await admin("/api/admin/upload-client", { version: game, jar: jar.toString("base64"), signature });
   console.log("client", game, jar.length, sha(jar));
}

for (const { system, name, data } of only ? [] : packages) {
   if (!check) {
      // Under names of their own, so that a download that is running stays whole; the entry that names them comes last.
      const parts = [];
      for (let at = 0; at < data.length; at += PIECE) {
         const piece = `file:${system}:${version}-${sha(data).slice(0, 8)}:${parts.length}`;
         await store(piece, data.subarray(at, at + PIECE));
         parts.push(piece);
      }
      await store("file:" + system, JSON.stringify({ name, size: data.length, parts }));
   }
   console.log("package", system, data.length, sha(data));
}

if (!only) {
   const signature = signed("FlipperEngine program", version, sha(program), program.length);
   if (!check) await admin("/api/admin/upload-program", { version, jar: program.toString("base64"), signature });
   console.log("program", version, program.length, sha(program));
}

console.log(check ? "checked, nothing was sent" : "published");
