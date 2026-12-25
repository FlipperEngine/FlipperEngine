// Puts the two packages in the store in 20 MB pieces, then the entry that names them. Prints sizes and hashes only.
import {readFileSync} from "node:fs";import {createHash} from "node:crypto";
const B="https://api.cloudflare.com/client/v4/accounts/30d01bbd3326439840453603eb0bbf4c/storage/kv/namespaces/f173dc96bdb94a8d976b9a91edfa4ca4/values/",M=20*1024*1024;
async function put(k,b){const f=new FormData();f.append("value",new Blob([b]));f.append("metadata","{}");const r=await fetch(B+encodeURIComponent(k),{method:"PUT",body:f}),j=await r.json();if(!j.success)throw Error(k+" "+r.status+" "+JSON.stringify(j.errors))}
await Promise.all([["windows","FlipperEngineV2.1-windows.zip","FlipperEngine-VFX-1.0.5-windows.zip"],["linux","FlipperEngineV2.1-linux.tar.gz","FlipperEngine-VFX-1.0.5-linux.tar.gz"]].map(async([s,p,name])=>{
 const d=readFileSync("/home/user/project/FlipperEngine/build/"+p),parts=[];for(let i=0;i*M<d.length;i++){const k=`file:${s}:1.0.5:${i}`;await put(k,d.subarray(i*M,(i+1)*M));parts.push(k)}
 await put("file:"+s,JSON.stringify({name,size:d.length,parts}));console.log(s,d.length,parts.length+" pieces",createHash("sha256").update(d).digest("hex"))}));
