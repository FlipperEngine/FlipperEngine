import { answer, fromDiscord, tidyReviews, ticketCard } from "./src/desk.js"; import { TICKETS, STAFF, REVIEW } from "./src/words.js"; import assert from "node:assert"; import crypto from "node:crypto";
const env={GUILD:"1",APP:"99",REVIEWS:"5",TICKETS:"7",REVIEWCARD:"50"};
const mem=()=>{const m=new Map();return{m,keep:async(k,v)=>void m.set(k,v),read:async k=>m.get(k)??null,forget:async k=>void m.delete(k),once:async k=>m.has(k)?false:(m.set(k,1),true)}};
const world=(o={})=>{const log=[],rooms=o.rooms||[];return{log,rooms,call:async(a,p,b)=>{log.push([a,p,b]);if(o.fail?.(a,p))return{ok:false,status:403,data:{}};
 if(a==="GET"&&p==="/guilds/1/channels")return{ok:true,data:rooms};if(a==="GET")return{ok:true,data:o.msgs||[]};if(p==="/guilds/1/channels"){const c={id:"r"+rooms.length,...b};rooms.push(c);return{ok:true,data:c}}return{ok:true,data:{id:"x"}}}}};
const person={user:{id:"123456789012345678",username:"ab.c",avatar:null},permissions:"0"};
const press=(id,x={})=>({type:3,guild_id:"1",member:person,channel_id:"r0",token:"T",data:{custom_id:id},...x});
const send=(id,o)=>({...press(id),type:5,data:{custom_id:id,components:Object.entries(o).map(([k,v])=>({type:18,component:Array.isArray(v)?{type:3,custom_id:k,values:v}:{type:4,custom_id:k,value:v}}))}});
async function go(i,w=world(),m=mem(),video){const ps=[];const r=await answer(i,{env,call:w.call,memory:m,later:p=>ps.push(p),video});await Promise.all(ps);return{r,w,m}}
const legal=f=>{assert.equal(f.type,9);const c=f.data.components;assert(f.data.title.length<=45&&c.length>=1&&c.length<=5);for(const l of c){assert(l.type===18&&l.label.length<=45,l.label);assert((l.description||"").length<=100);const x=l.component;if(x.type===3)assert(x.options.length<=25&&new Set(x.options.map(o=>o.value)).size===x.options.length&&x.options.every(o=>o.label.length<=100));else assert(x.max_length<=4000&&x.min_length<=x.max_length)}};
for(const k of Object.keys(TICKETS))legal((await go(press("ticket:"+k))).r);for(const k of["review","staff:start","staff:2"])legal((await go(press(k))).r);
// each ticket opens one private room with what was written
for(const k of Object.keys(TICKETS)){const said=Object.fromEntries(TICKETS[k].ask.map(q=>[q.id,q.pick?[q.pick[0]]:"hello @everyone # big"]));const{r,w,m}=await go(send("ticket:"+k,said),world(),mem(),new Uint8Array(9));assert.equal(r.type,5);
 assert.equal(w.rooms.length,1);const c=w.rooms[0];assert.equal(c.permission_overwrites[0].deny,"1024");const posts=w.log.filter(x=>x[0]==="POST"&&x[1].endsWith("/messages"));assert.equal(posts.length,k==="bug"?1:2,k);assert.deepEqual(posts[0][2].allowed_mentions,{users:[person.user.id]});assert(JSON.stringify(posts[0][2]).includes("hello"));
 assert.equal(posts[1]?.[2] instanceof FormData,k==="install");assert(w.log.some(x=>x[1].includes("/webhooks/99/T/")&&x[2].content.includes("<#r0>")));
 m.m.clear();await go(send("ticket:"+k,said),w,m);assert.equal(w.rooms.length,1)}
{const m=mem(),w=world(),x=send("ticket:pay",{about:["a"],text:"hi"});await Promise.all([go(x,w,m),go(x,w,m)]);assert.equal(w.rooms.length,1)}
{const w=world({fail:(a,p)=>a==="POST"&&p.endsWith("/messages")});await go(send("ticket:bug",{text:"hi"}),w);assert(w.log.some(x=>x[0]==="DELETE"&&x[1]==="/channels/r0"));assert(w.log.at(-1)[2].content.includes("no ticket"))}
// the staff form needs both halves
{const m=mem(),w=world();const f=n=>Object.fromEntries(STAFF[n].map(q=>[q.id,"*".repeat(q.max)]));let x=await go(send("staff:2",f(1)),w,m);assert(x.r.data.content.includes("gone"));x=await go(send("staff:1",f(0)),w,m);assert.equal(x.r.data.components[0].components[0].custom_id,"staff:2");await go(send("staff:2",f(1)),w,m);
 const card=w.log.find(x=>x[0]==="POST"&&x[1].endsWith("/messages"))[2],n=card.components[0].components.map(c=>c.content||"");assert.equal(n.filter(t=>t.startsWith("**")).length,10);assert(n.join("").length<4000,n.join("").length);assert(!m.m.has("staff "+person.user.id))}
// closing: the opener or the staff; deleting: the staff only
const ch={channel:{topic:"ticket pay "+person.user.id}},other={...person,user:{id:"5",username:"z"}},boss={...other,permissions:"8"};
assert.equal((await go(press("close",ch))).r.type,6);assert.equal((await go(press("close",{...ch,member:other}))).r.type,4);assert.equal((await go(press("delete",ch))).r.type,4);assert.equal((await go(press("delete",{...ch,member:boss}))).w.log[0][0],"DELETE");assert.equal((await go(press("delete",{channel:{topic:null},member:boss}))).w.log.length,0);
// reviews
{const m=mem(),w=world(),s={title:"good <@&1>",text:"nice\n# huge\n@everyone",stars:["⭐⭐⭐⭐"]};await go(send("review",s),w,m);const c=w.log[0][2];assert.deepEqual(c.allowed_mentions,{parse:[]});assert(JSON.stringify(c).includes('⭐⭐⭐⭐"')&&!JSON.stringify(c).includes("⭐⭐⭐⭐⭐"));assert((await go(send("review",s),w,m)).r.data.content.includes("tomorrow"));assert.equal(w.log.length,1);assert((await go(send("review",{...s,text:"https://x.y"}))).r.data.content.includes("Links"))}
{const now=Date.now(),b={id:"99",bot:true},w=world({msgs:[{id:"1",type:0,author:{id:"a"}},{id:"2",type:0,author:{id:"a"}},{id:"3",type:0,author:b,content:"",timestamp:new Date(0)},{id:"4",type:0,author:b,content:"👁  <@c> x",mentions:[{id:"c"}],timestamp:new Date(now-90000)},{id:"5",type:0,author:b,content:"👁  <@d> x",mentions:[{id:"d"}],timestamp:new Date(now-5000)},{id:"6",type:0,author:{id:"d"}}]});await tidyReviews(env,w.call,now);
 assert.deepEqual(w.log.filter(x=>x[0]==="DELETE").map(x=>x[1].split("/").pop()).sort(),["1","2","4","6"]);assert.equal(w.log.filter(x=>x[0]==="POST").length,1)}
assert((await go({...press("ticket:pay"),guild_id:"2"})).r.data.flags===64);
// only Discord gets in
{const{publicKey,privateKey}=crypto.generateKeyPairSync("ed25519"),pub=publicKey.export({type:"spki",format:"der"}).subarray(-32).toString("hex"),b='{"type":1}',sig=crypto.sign(null,Buffer.from("5"+b),privateKey).toString("hex"),q=(s,t="5")=>new Request("https://x",{method:"POST",headers:{"x-signature-ed25519":s,"x-signature-timestamp":t}});assert(await fromDiscord(q(sig),b,{PUBKEY:pub}));assert(!(await fromDiscord(q(sig,"6"),b,{PUBKEY:pub})));assert(!(await fromDiscord(q(""),b,{PUBKEY:pub})))}
console.log("desk good");
