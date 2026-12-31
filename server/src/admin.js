// The door and the control panel, served at / and /admin. The panel is sent only to somebody who came through the door. Both talk only to this same server.
export const ADMIN_PAGE = `<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>FlipperEngine members</title>
<style nonce="%NONCE%">
  :root { --ink:#f4f4f5; --quiet:#8a8b92; --line:#1c1c20; --card:#121214; --bg:#060608; --ok:#51d08a; --wait:#e8b84b; --bad:#e06060; }
  * { box-sizing:border-box; }
  body { margin:0; background:radial-gradient(120% 90% at 50% -10%, #101016 0%, var(--bg) 60%); color:var(--ink);
    font:15px/1.5 "Segoe UI", system-ui, -apple-system, sans-serif; min-height:100vh; }
  .wrap { max-width:960px; margin:0 auto; padding:40px 22px 80px; }
  header { display:flex; align-items:center; gap:16px; margin-bottom:30px; }
  .eye { width:46px; height:46px; flex:0 0 auto; }
  h1 { font-size:24px; margin:0; letter-spacing:.3px; font-weight:650; }
  h1 small { display:block; font-size:13px; color:var(--quiet); font-weight:400; letter-spacing:0; margin-top:2px; }
  .gate { max-width:360px; margin:12vh auto; text-align:center; }
  .gate .eye { width:70px; height:70px; margin-bottom:18px; }
  input, button { font:inherit; }
  input { background:#0c0c0f; border:1px solid var(--line); color:var(--ink); border-radius:10px; padding:11px 13px; width:100%; outline:none; }
  input:focus { border-color:#33343a; }
  button { background:var(--ink); color:#0a0a0a; border:0; border-radius:10px; padding:10px 16px; font-weight:600; cursor:pointer; transition:transform .12s cubic-bezier(.23,1,.32,1), opacity .12s; }
  button:active { transform:scale(.97); }
  button.ghost { background:transparent; color:var(--quiet); border:1px solid var(--line); }
  button.ghost:hover { color:var(--ink); border-color:#33343a; }
  button.danger { background:transparent; color:var(--bad); border:1px solid #37211f; }
  .bar { display:flex; align-items:center; gap:10px; margin:26px 0 12px; }
  .bar h2 { font-size:16px; margin:0; font-weight:600; }
  .bar .count { font-size:12px; color:var(--quiet); background:#141418; border:1px solid var(--line); border-radius:20px; padding:2px 9px; }
  .bar .sp { flex:1; }
  .card { background:var(--card); border:1px solid var(--line); border-radius:14px; padding:15px 17px; margin-bottom:10px;
    display:flex; align-items:center; gap:14px; flex-wrap:wrap; }
  .card.wait { border-color:#3a3012; background:linear-gradient(180deg,#17140b,#121210); }
  .skin { width:40px; height:80px; flex:0 0 auto; image-rendering:pixelated; }
  .who { min-width:150px; }
  .who .plays { font-size:14px; }
  .who .plays.none { color:var(--quiet); font-size:13px; }
  .who .name { font-weight:600; font-size:16px; }
  .who .meta { font-size:12px; color:var(--quiet); margin-top:1px; }
  .dot { display:inline-block; width:7px; height:7px; border-radius:50%; margin-right:6px; vertical-align:middle; }
  .dot.ok{background:var(--ok)} .dot.wait{background:var(--wait)} .dot.bad{background:var(--bad)}
  .sp { flex:1; }
  .act { display:flex; align-items:center; gap:8px; flex-wrap:wrap; }
  .time { display:flex; border:1px solid var(--line); border-radius:10px; background:#0c0c0f; }
  .time:focus-within { border-color:#55565e; }
  .time input { width:58px; text-align:center; padding:9px 4px; border:0; background:none; }
  .time select { font:inherit; font-size:14px; color:var(--ink); background:#0c0c0f; border:0; border-left:1px solid var(--line); border-radius:0 10px 10px 0; padding:0 8px; outline:none; cursor:pointer; }
  .time.forever input { display:none; }
  .time.forever select { border-left:0; border-radius:10px; padding:9px 8px; }
  .say { background:var(--card); border:1px solid var(--line); border-radius:14px; padding:15px 17px; }
  .say form { display:flex; gap:8px; }
  .say .live { display:flex; align-items:center; gap:10px; margin-top:13px; padding-top:13px; border-top:1px solid var(--line); }
  .say .live[hidden] { display:none; }
  .say .live p { margin:0; flex:1; min-width:0; overflow-wrap:anywhere; }
  .say .live small { display:block; color:var(--quiet); font-size:12px; }
  :focus-visible { outline:2px solid #8f9099; outline-offset:2px; }
  .time :focus-visible, input:focus-visible { outline:none; }
  button:disabled { opacity:.45; cursor:default; }
  @media (max-width:560px) { .act { width:100%; } .say form { flex-wrap:wrap; } header { flex-wrap:wrap; } }
  .empty { color:var(--quiet); font-size:14px; padding:18px 2px; }
  .toast { position:fixed; left:50%; bottom:28px; transform:translateX(-50%) translateY(20px); opacity:0;
    background:#17171b; border:1px solid var(--line); border-radius:10px; padding:11px 18px; transition:opacity .2s, transform .2s cubic-bezier(.23,1,.32,1); pointer-events:none; }
  .toast.show { opacity:1; transform:translateX(-50%) translateY(0); }
  .hint { color:var(--quiet); font-size:13px; margin-top:4px; }
  a { color:var(--quiet); }
</style></head>
<body>
<svg style="position:absolute;width:0;height:0"><defs><g id="eyeicon">
  <ellipse cx="32" cy="32" rx="30" ry="18" fill="none" stroke="currentColor" stroke-width="3"/>
  <circle cx="32" cy="32" r="10" fill="currentColor"/><circle cx="36" cy="28" r="3" fill="#060608"/>
</g></defs></svg>

<div id="app" class="wrap">
  <header>
    <svg class="eye" viewBox="0 0 64 64" style="color:#f4f4f5"><use href="#eyeicon"/></svg>
    <h1>FlipperEngine<small>Members &amp; subscriptions</small></h1>
    <span class="sp"></span>
    <button class="ghost" id="refresh">Refresh</button>
    <button class="ghost" id="lock">Lock</button>
  </header>

  <div class="bar"><h2>Broadcast</h2></div>
  <div class="say">
    <form id="sayform"><input id="say" maxlength="200" placeholder="How is it going?" autocomplete="off" aria-label="Broadcast"><button>Send</button></form>
    <div class="hint">Everybody who is playing sees it within a minute. Whoever starts the game later today sees it once as well.</div>
    <div class="live" id="live" hidden><p><span id="livetext"></span><small id="livewhen"></small></p><button class="ghost" id="livestop">Stop showing it</button></div>
  </div>

  <div class="bar"><h2>Download link</h2></div>
  <div class="say">
    <form id="linkform"><button type="submit" class="ghost" value="windows">Copy a Windows link</button><button type="submit" class="ghost" value="linux">Copy a Linux link</button></form>
    <div class="hint" id="linkhint">For somebody new. It works for one day, and without one nobody can download the Linux version. Windows is open for everyone.</div>
  </div>

  <div class="bar"><h2>Waiting for you</h2><span class="count" id="c-wait">0</span></div>
  <div id="waiting"></div>

  <div class="bar"><h2>Community configs</h2><span class="count" id="c-configs">0</span></div>
  <div id="configs"></div>

  <div class="bar"><h2>Members</h2><span class="count" id="c-members">0</span></div>
  <div id="members"></div>
</div>

<div id="toast" class="toast"></div>

<script nonce="%NONCE%">
const $ = (s) => document.querySelector(s);
let KEY = true;
let timer = null;

function toast(t){ const el=$("#toast"); el.textContent=t; el.classList.add("show"); clearTimeout(el._t); el._t=setTimeout(()=>el.classList.remove("show"),2200); }
async function api(path, body){
  const r = await fetch(path, { method: body?"POST":"GET", headers:{ "content-type":"application/json" }, body: body?JSON.stringify(body):undefined });
  if(r.status===401){ KEY = false; location.reload(); throw new Error("locked"); }
  return r.json();
}
async function signOut(){ KEY = false; clearInterval(timer); await fetch("/api/admin/logout", { method:"POST" }).catch(()=>{}); location.reload(); }

const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;" }[c]));
const UNITS = { minutes:1, hours:60, days:1440 };
/** What you typed for each person, so that a refresh does not take it away. */
const typed = {};
/** Whom you just removed. The store may still show them for a minute. */
const gone = {};
let shown = "";

function when(ms){ if(!ms) return "never"; const d=new Date(ms); return d.toLocaleDateString()+" "+d.toLocaleTimeString([], {hour:"2-digit",minute:"2-digit"}); }
function many(n, word){ return n+" "+word+(n===1?"":"s"); }
function span(minutes){
  const d=Math.floor(minutes/1440), h=Math.floor(minutes/60)%24, m=Math.floor(minutes)%60, out=[];
  if(d) out.push(many(d,"day")); if(h) out.push(many(h,"hour")); if(m && !d) out.push(many(m,"minute"));
  return out.join(" ") || "less than a minute";
}
function timeBox(u){
  const t = typed[u.name] || { n:30, unit:"days" };
  return '<div class="time'+(t.unit==="forever"?" forever":"")+'"><input type="number" min="1" step="any" value="'+esc(t.n)+'" aria-label="How long"><select aria-label="Unit">'
    + ["minutes","hours","days","forever"].map((x)=>'<option value="'+x+'"'+(x===t.unit?" selected":"")+'>'+(x==="forever"?"no end":x)+'</option>').join("")+'</select></div>';
}
function btn(act, text, cls){ return '<button'+(cls?' class="'+cls+'"':"")+' data-act="'+act+'">'+text+'</button>'; }

/** The player as he stands in the game, seen from the front. */
function skinOf(m){ return '<canvas class="skin" width="16" height="32" role="img" aria-label="'+(m?"Skin of "+esc(m.name):"No skin yet")+'" data-skin="'+esc(m&&m.skin||"")+'"'+(m&&m.slim?' data-slim="1"':"")+'></canvas>'; }
function drawSkins(){
  for(const c of document.querySelectorAll("canvas.skin")){
    const g = c.getContext("2d"), arm = c.dataset.slim ? 3 : 4;
    g.fillStyle = "#2a2a30"; for(const [x,y,w,h] of [[4,0,8,8],[0,8,16,12],[4,20,8,12]]) g.fillRect(x,y,w,h);
    if(!c.dataset.skin) continue;
    const img = new Image();
    img.onload = ()=>{
      const old = img.height < img.width, k = img.width/64;
      const put = (sx,sy,w,h,x,y)=>g.drawImage(img,sx*k,sy*k,w*k,h*k,x,y,w,h);
      const flip = (sx,sy,w,h,x,y)=>{ g.save(); g.translate(x*2+w,0); g.scale(-1,1); put(sx,sy,w,h,x,y); g.restore(); };
      g.imageSmoothingEnabled = false; g.clearRect(0,0,16,32);
      put(8,8,8,8,4,0); put(20,20,8,12,4,8); put(44,20,arm,12,4-arm,8); put(4,20,4,12,4,20);
      if(old){ flip(44,20,arm,12,12,8); flip(4,20,4,12,8,20); }
      else { put(36,52,arm,12,12,8); put(20,52,4,12,8,20); put(20,36,8,12,4,8); put(44,36,arm,12,4-arm,8); put(52,52,arm,12,12,8); put(4,36,4,12,4,20); put(4,52,4,12,8,20); }
      put(40,8,8,8,4,0);
    };
    img.src = "https://textures.minecraft.net/texture/"+c.dataset.skin;
  }
}

function row(u, now){
  const wait = u.state==="pending", live = u.state==="approved";
  const label = u.owner ? "Owner" : { pending:"Asked "+when(u.createdAt), blocked:"Blocked", expired:"Time ran out "+when(u.expiresAt),
    approved: u.expiresAt ? span((u.expiresAt-now)/60000)+" left" : "No end" }[u.state];
  const computers = u.devices.length ? (u.devices.length>1 ? u.devices.length+" computers" : "computer "+esc(u.devices[0])) : "no computer yet";
  const act = u.owner ? btn("reset","Sign out everywhere","ghost")
    : wait ? timeBox(u)+btn("allow","Allow in")+btn("del","Refuse","danger")
    : timeBox(u)+btn("allow",live?"Set time":"Let in",live?"ghost":"")+(live?btn("block","Block","danger"):"")+btn("reset","Reset computer","ghost")+btn("remove","Delete","danger");
  return '<div class="card'+(wait?" wait":"")+'" data-name="'+esc(u.name)+'">'+(wait?"":skinOf(u.minecraft))+'<div class="who"><div class="name"><span class="dot '+(wait?"wait":live?"ok":"bad")+'"></span>'+esc(u.name)+'</div>'+(u.minecraft?'<div class="plays">Plays as '+esc(u.minecraft.name)+'</div>':wait?"":'<div class="plays none">Name and skin show up after the next inject</div>')
    + '<div class="meta">'+label+', '+computers+(wait?"":", last played "+when(u.seen))+'</div></div><span class="sp"></span><div class="act">'+act+'</div>'+'</div>';
}

async function load(force){
  let data;
  configs();
  try { data = await api("/api/admin/users"); } catch(e){ if(KEY) toast("The server did not answer"); return; }
  if(data.error || !data.users){ toast("The server did not answer"); return; }
  data.users = data.users.filter((u)=>!(gone[u.name] >= u.createdAt && Date.now()-gone[u.name] < 120000));
  const waiting = data.users.filter((u)=>u.state==="pending"), members = data.users.filter((u)=>u.state!=="pending");
  const next = [waiting.map((u)=>row(u,data.now)).join("") || '<div class="empty">No new requests. When somebody makes an account in the program, it shows up here.</div>',
    members.map((u)=>row(u,data.now)).join("") || '<div class="empty">No members yet.</div>'];
  // While you are in the middle of typing a time, the list waits.
  if(force || !document.activeElement?.closest?.(".time")) {
    if(shown !== next.join()){ $("#waiting").innerHTML = next[0]; $("#members").innerHTML = next[1]; shown = next.join(); drawSkins(); }
  }
  $("#c-wait").textContent = waiting.length;
  $("#c-members").textContent = members.length;
  document.title = (waiting.length ? "("+waiting.length+") " : "")+"FlipperEngine members";
  notice(data.notice);
}
/** The configs players want to share, those that wait for you first. */
const judged = {};
async function configs(){
  const data = await api("/api/admin/community").catch(()=>null);
  if(!data?.configs) return;
  // The store may still show the old answer for a minute.
  const list = data.configs.map((c)=>judged[c.id]==="yes" ? {...c, ok:true} : c).filter((c)=>judged[c.id]!=="no").sort((a,b)=>a.ok-b.ok);
  $("#configs").innerHTML = list.map((c)=>'<div class="card'+(c.ok?"":" wait")+'" data-name="'+esc(c.id)+'" data-title="'+esc(c.title)+'"><div class="who"><div class="name"><span class="dot '+(c.ok?"ok":"wait")+'"></span>'+esc(c.title)+'</div>'
    + '<div class="meta">by '+esc(c.by)+', account '+esc(c.user)+', '+many(c.on,"module")+' on, '+when(c.at)+'</div></div><span class="sp"></span><div class="act">'
    + (c.ok ? btn("refuse","Take down","danger") : btn("accept","Approve")+btn("refuse","Refuse","danger"))+'</div></div>').join("") || '<div class="empty">No shared configs yet. When a player sends one, you approve or refuse it here.</div>';
  $("#c-configs").textContent = list.filter((c)=>!c.ok).length;
}
async function accept(id, card){ if(await send("/api/admin/community",{id,yes:true})){ judged[id]="yes"; toast(card.dataset.title+" is up for everybody"); await configs(); } }
async function refuse(id, card){ if(await send("/api/admin/community",{id,yes:false})){ judged[id]="no"; toast(card.dataset.title+" is gone"); await configs(); } }
function notice(n){ $("#live").hidden = !n; if(n){ $("#livetext").textContent = n.text; $("#livewhen").textContent = "Showing since "+when(n.id); } }

document.addEventListener("input", (e)=>{
  const box = e.target.closest(".time"); if(!box) return;
  const t = { n:box.querySelector("input").value, unit:box.querySelector("select").value };
  typed[box.closest(".card").dataset.name] = t; box.classList.toggle("forever", t.unit==="forever");
});
document.addEventListener("click", async (e)=>{
  const b = e.target.closest("[data-act]"); if(!b) return;
  const card = b.closest(".card"), name = card.dataset.name;
  const go = { allow, block, reset, del, remove, accept, refuse }[b.dataset.act];
  b.disabled = true;
  try { await go(name, card); } catch(err){ if(KEY) toast("That did not work. Try again"); } finally { b.disabled = false; }
});
async function send(path, body){ const r = await api(path, body); if(r.error){ toast("That did not work: "+r.error); return false; } return true; }
async function allow(name, card){
  const unit = card.querySelector(".time select").value, n = Number(card.querySelector(".time input").value);
  if(unit!=="forever" && !(n*UNITS[unit]>=1)){ toast("Type how long first"); return; }
  const minutes = unit==="forever" ? 0 : n*UNITS[unit];
  if(await send("/api/admin/approve",{username:name,minutes})){ delete typed[name]; toast(minutes ? name+" can play for "+span(minutes) : name+" can play without an end"); await load(true); }
}
async function block(name){ if(await send("/api/admin/block",{username:name})){ toast(name+" is blocked. An open game closes within a minute"); await load(true); } }
async function reset(name){ if(await send("/api/admin/reset-device",{username:name})){ toast(name+" has to sign in again, from any computer"); await load(true); } }
async function del(name){ if(await send("/api/admin/delete",{username:name})){ gone[name] = Date.now(); toast("Removed "+name); await load(true); } }
async function remove(name){ if(confirm("Delete "+name+" from the list? The account and its time are gone for good, and an open game closes the client within a minute.")) await del(name); }
$("#sayform").addEventListener("submit", async (e)=>{
  e.preventDefault(); const text = $("#say").value.trim(); if(!text) return;
  const b = e.submitter; if(b) b.disabled = true;
  try { const r = await api("/api/admin/broadcast",{text}); if(r.ok){ $("#say").value=""; notice(r.notice); toast("Sent"); } else toast("That did not work"); }
  catch(err){ if(KEY) toast("That did not work. Try again"); } finally { if(b) b.disabled = false; }
});
$("#livestop").addEventListener("click", async ()=>{ if(await send("/api/admin/broadcast",{text:""})){ notice(null); toast("Nobody sees it anymore"); } });

$("#refresh").addEventListener("click", ()=>load(true));
$("#lock").addEventListener("click", signOut);
$("#linkform").addEventListener("submit", async (e)=>{
  e.preventDefault(); const system = e.submitter?.value; if(!system) return;
  const r = await api("/api/admin/link", { system }).catch(()=>null); if(!r?.link){ toast("That did not work. Try again"); return; }
  try { await navigator.clipboard.writeText(r.link); toast("Copied. It works for one day"); } catch(err){ $("#linkhint").textContent = r.link; }
});
function start(){ load(true); clearInterval(timer); timer=setInterval(()=>{ if(!document.hidden) load(); }, 60000); }
document.addEventListener("visibilitychange", ()=>{ if(!document.hidden && KEY) load(); });
start();
</script>
</body></html>`;


export const GATE_PAGE = `<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>FlipperEngine members</title>
<style nonce="%NONCE%">
  :root { --ink:#f4f4f5; --quiet:#8a8b92; --line:#1c1c20; --card:#121214; --bg:#060608; --ok:#51d08a; --wait:#e8b84b; --bad:#e06060; }
  * { box-sizing:border-box; }
  body { margin:0; background:radial-gradient(120% 90% at 50% -10%, #101016 0%, var(--bg) 60%); color:var(--ink);
    font:15px/1.5 "Segoe UI", system-ui, -apple-system, sans-serif; min-height:100vh; }
  .wrap { max-width:960px; margin:0 auto; padding:40px 22px 80px; }
  header { display:flex; align-items:center; gap:16px; margin-bottom:30px; }
  .eye { width:46px; height:46px; flex:0 0 auto; }
  h1 { font-size:24px; margin:0; letter-spacing:.3px; font-weight:650; }
  h1 small { display:block; font-size:13px; color:var(--quiet); font-weight:400; letter-spacing:0; margin-top:2px; }
  .gate { max-width:360px; margin:12vh auto; text-align:center; }
  .gate .eye { width:70px; height:70px; margin-bottom:18px; }
  input, button { font:inherit; }
  input { background:#0c0c0f; border:1px solid var(--line); color:var(--ink); border-radius:10px; padding:11px 13px; width:100%; outline:none; }
  input:focus { border-color:#33343a; }
  button { background:var(--ink); color:#0a0a0a; border:0; border-radius:10px; padding:10px 16px; font-weight:600; cursor:pointer; transition:transform .12s cubic-bezier(.23,1,.32,1), opacity .12s; }
  button:active { transform:scale(.97); }
  button.ghost { background:transparent; color:var(--quiet); border:1px solid var(--line); }
  button.ghost:hover { color:var(--ink); border-color:#33343a; }
  button.danger { background:transparent; color:var(--bad); border:1px solid #37211f; }
  .bar { display:flex; align-items:center; gap:10px; margin:26px 0 12px; }
  .bar h2 { font-size:16px; margin:0; font-weight:600; }
  .bar .count { font-size:12px; color:var(--quiet); background:#141418; border:1px solid var(--line); border-radius:20px; padding:2px 9px; }
  .bar .sp { flex:1; }
  .card { background:var(--card); border:1px solid var(--line); border-radius:14px; padding:15px 17px; margin-bottom:10px;
    display:flex; align-items:center; gap:14px; flex-wrap:wrap; }
  .card.wait { border-color:#3a3012; background:linear-gradient(180deg,#17140b,#121210); }
  .skin { width:40px; height:80px; flex:0 0 auto; image-rendering:pixelated; }
  .who { min-width:150px; }
  .who .plays { font-size:14px; }
  .who .plays.none { color:var(--quiet); font-size:13px; }
  .who .name { font-weight:600; font-size:16px; }
  .who .meta { font-size:12px; color:var(--quiet); margin-top:1px; }
  .dot { display:inline-block; width:7px; height:7px; border-radius:50%; margin-right:6px; vertical-align:middle; }
  .dot.ok{background:var(--ok)} .dot.wait{background:var(--wait)} .dot.bad{background:var(--bad)}
  .sp { flex:1; }
  .act { display:flex; align-items:center; gap:8px; flex-wrap:wrap; }
  .time { display:flex; border:1px solid var(--line); border-radius:10px; background:#0c0c0f; }
  .time:focus-within { border-color:#55565e; }
  .time input { width:58px; text-align:center; padding:9px 4px; border:0; background:none; }
  .time select { font:inherit; font-size:14px; color:var(--ink); background:#0c0c0f; border:0; border-left:1px solid var(--line); border-radius:0 10px 10px 0; padding:0 8px; outline:none; cursor:pointer; }
  .time.forever input { display:none; }
  .time.forever select { border-left:0; border-radius:10px; padding:9px 8px; }
  .say { background:var(--card); border:1px solid var(--line); border-radius:14px; padding:15px 17px; }
  .say form { display:flex; gap:8px; }
  .say .live { display:flex; align-items:center; gap:10px; margin-top:13px; padding-top:13px; border-top:1px solid var(--line); }
  .say .live[hidden] { display:none; }
  .say .live p { margin:0; flex:1; min-width:0; overflow-wrap:anywhere; }
  .say .live small { display:block; color:var(--quiet); font-size:12px; }
  :focus-visible { outline:2px solid #8f9099; outline-offset:2px; }
  .time :focus-visible, input:focus-visible { outline:none; }
  button:disabled { opacity:.45; cursor:default; }
  @media (max-width:560px) { .act { width:100%; } .say form { flex-wrap:wrap; } header { flex-wrap:wrap; } }
  .empty { color:var(--quiet); font-size:14px; padding:18px 2px; }
  .toast { position:fixed; left:50%; bottom:28px; transform:translateX(-50%) translateY(20px); opacity:0;
    background:#17171b; border:1px solid var(--line); border-radius:10px; padding:11px 18px; transition:opacity .2s, transform .2s cubic-bezier(.23,1,.32,1); pointer-events:none; }
  .toast.show { opacity:1; transform:translateX(-50%) translateY(0); }
  .hint { color:var(--quiet); font-size:13px; margin-top:4px; }
  a { color:var(--quiet); }
</style></head>
<body>
<svg style="position:absolute;width:0;height:0"><defs><g id="eyeicon">
  <ellipse cx="32" cy="32" rx="30" ry="18" fill="none" stroke="currentColor" stroke-width="3"/>
  <circle cx="32" cy="32" r="10" fill="currentColor"/><circle cx="36" cy="28" r="3" fill="#060608"/>
</g></defs></svg>

<div id="gate" class="gate">
  <svg class="eye" viewBox="0 0 64 64" style="color:#f4f4f5"><use href="#eyeicon"/></svg>
  <h1 style="margin-bottom:16px">FlipperEngine<small>Members control panel</small></h1>
  <input id="key" type="password" placeholder="Control panel password" autocomplete="off">
  <div class="hint" id="gatehint">Enter your password to see who is waiting.</div>
  <button style="margin-top:14px;width:100%" id="open">Open</button>
</div>
<script nonce="%NONCE%">
const $ = (s) => document.querySelector(s);
async function enter(){
  const key = $("#key").value.trim(); if(!key) return; $("#open").disabled = true;
  try {
    const r = await fetch("/api/admin/login", { method:"POST", headers:{ "content-type":"application/json" }, body:JSON.stringify({ key }) });
    if(r.ok){ location.reload(); return; }
    $("#gatehint").textContent = r.status===429 ? "Too many tries. Wait 15 minutes." : "That is not the password."; $("#key").select();
  } catch(e){ $("#gatehint").textContent = "The server did not answer."; }
  $("#open").disabled = false;
}
$("#open").addEventListener("click", enter);
$("#key").addEventListener("keydown", (e)=>{ if(e.key==="Enter") enter(); });
$("#key").focus();
</script>
</body></html>`;
