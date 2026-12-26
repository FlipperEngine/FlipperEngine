import { run } from "./src/trap.js"; import assert from "node:assert";
const env={DISCORD_TOKEN:"t",LIVE:"1",GUILD:"G",ROOM:"R",CARD:"C",PEOPLE:"P",CHAT:"H",INVITE:"INV",STAFF:"rs"};
const msg=(id,a,x={})=>({id,type:0,author:{id:a},...x});
async function go(o={},e={}){const log=[],members={owner:[],admin:["ra"],spam:["rx"],high:["rx"],mod:["rs"]};
 const ask=async(u,i)=>{const p=u.split("v10")[1],k=i.method+" "+p;log.push(k+(i.body?" "+i.body:""));let s=200,d={id:"new"};
  if(k==="GET /channels/R/messages?limit=50")d=o.msgs??[msg("C","bot",{author:{id:"bot",bot:true}}),msg("1","spam"),msg("2","spam"),msg("3","admin"),msg("8","mod"),msg("4","owner"),msg("5","left"),msg("6","hook",{webhook_id:"w"}),msg("7","new",{type:7})];
  else if(p.startsWith("/guilds/G?")||p==="/guilds/G"){if(o.guildDown)s=500;d={owner_id:"owner",approximate_member_count:440,roles:[{id:"ra",permissions:"8"},{id:"rx",permissions:"1024"}]}}
  else if(k.startsWith("GET /guilds/G/members/")){const m=members[p.split("/").pop()];if(m)d={roles:m};else s=404}
  else if(k.startsWith("PUT /guilds/G/bans/"))s=o.noKick?403:204;else if(k.startsWith("DELETE /guilds/G/bans/"))s=204;else if(k.startsWith("GET /guilds/G/bans"))d=o.bans??[];
  else if(k==="GET /channels/R/messages/C")d={components:[{components:[{type:10,content:o.card??"👁  **7** kicked so far"},{type:12,items:[{media:{attachment_id:"F"}}]}]}]};
  else if(k==="GET /channels/P")d={name:"old"};
  return new Response(s===204?null:JSON.stringify(d),{status:s})};
 await run({...env,...e},o.now??60000,ask);return log}
const kicks=l=>l.filter(x=>x.startsWith("PUT /guilds")),dels=l=>l.filter(x=>x.startsWith("DELETE /channels/R"));
console.log=()=>{};
let l=await go();assert.deepEqual(kicks(l),['PUT /guilds/G/bans/spam {"delete_message_seconds":86400}']);assert(l.includes("DELETE /guilds/G/bans/spam"));assert.equal(dels(l).length,3);assert(!dels(l).some(x=>/\/(C|6|7)$/.test(x)));assert(l.some(x=>x.startsWith("PATCH")&&x.includes("**8** kicked")&&x.includes('"id":"F"')));
assert(l.findIndex(x=>x.includes("INV"))<l.findIndex(x=>x.startsWith("PUT /guilds")));
l=await go({},{LIVE:"0"});assert(l.every(x=>x.startsWith("GET")));
l=await go({guildDown:true});assert.equal(kicks(l).length+dels(l).length,0);
l=await go({noKick:true});assert(!l.some(x=>x.startsWith("PATCH")));assert(l.includes("DELETE /channels/new/messages/new"));
l=await go({msgs:[]});assert.equal(l.length,3);l=await go({msgs:[],bans:[{user:{id:"a"},reason:"FlipperBot: wrote in do-not-message"},{user:{id:"b"},reason:"scam"}]});assert(l.includes("DELETE /guilds/G/bans/a")&&!l.some(x=>x.includes("bans/b")));l=await go({msgs:[],card:"plain"});assert(l.some(x=>x.includes("**0** kicked")));
l=await go({msgs:[],now:600000});assert(l.some(x=>x.startsWith("PATCH /channels/P")&&x.includes("440")));
assert.equal((await go({},{DISCORD_TOKEN:""})).length,0);
l=await go({msgs:Array.from({length:50},(_,i)=>msg("m"+i,"u"+i))});assert(l.length<45,l.length);
const all={};for(let i=0;i<50;i++)all["u"+i]=1;{let n=0;const {caller}=await import("./src/trap.js");const r=await caller({},async()=>n++?new Response("{}"):new Response('{"retry_after":0.05}',{status:429}))("GET","/x");assert(r.ok&&n===2)}
process.stdout.write("all good\n");
