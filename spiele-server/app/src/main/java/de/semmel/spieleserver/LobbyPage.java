package de.semmel.spieleserver;

public class LobbyPage {
    public static final String HTML = """
<!doctype html>
<html lang="de"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>Spiele-Server Lobby</title>
<style>
*{box-sizing:border-box}body{margin:0;font-family:system-ui,sans-serif;background:#e8f6ec;color:#123;padding:16px;padding-bottom:80px}
h1{font-size:28px;margin:4px 0}.card{background:#fff;border-radius:18px;padding:16px;margin:14px 0;box-shadow:0 2px 10px #0002}
input,select,button{font-size:18px;padding:13px;border-radius:12px;border:1px solid #bbb;width:100%;margin:6px 0}
button{background:#168039;color:#fff;border:0;font-weight:700}button.alt{background:#fff;color:#168039;border:2px solid #168039}
.nameRow{display:flex;gap:8px}.nameRow input{flex:1}.nameRow button{width:auto;white-space:nowrap}.player{padding:9px 0;border-bottom:1px solid #eee;font-size:18px}.small{color:#567;font-size:14px}
#log{white-space:pre-wrap;font-size:15px;max-height:180px;overflow:auto}
</style></head><body>
<h1>🎮 Spiele-Server</h1>
<div class="small">Gleiches WLAN wie das Host-Handy. Kein Internet nötig.</div>

<div class="card" id="joinCard">
  <label>Dein Name<input id="name" placeholder="z. B. Papa / Kind" autocomplete="name"></label>
  <label>Raum-Code vom Host-Handy (4 Buchstaben)<input id="code" placeholder="z. B. KTXM" autocomplete="off" autocapitalize="characters" spellcheck="false" style="text-transform:uppercase"></label>
  <button id="join">Beitreten</button>
  <div id="joinMsg" class="small"></div>
</div>

<div class="card" id="lobby" hidden>
  <h2>Lobby</h2>
  <label>Dein Name (jederzeit änderbar)
    <div class="nameRow"><input id="rename" placeholder="Dein Name" autocomplete="name" maxlength="24"><button id="renameBtn" class="alt" type="button">✏️ Ändern</button></div>
  </label>
  <div id="renameMsg" class="small"></div>
  <div id="players"></div>
  <label>Spiel
    <select id="game">
      <option value="wuermer-duell">🪱 Würmer-Duell</option>
      <option value="brettspiele">🎲 Brettspiele / Mensch ärgere Dich nicht / Dame</option>
      <option value="burg-wuermer">🏰 Burg-Würmer</option>
      <option value="wurm-gott">👑 Wurm-Gott (2 Götter)</option>
      <option value="wurm-imperium">🏰 Wurm-Imperium (2 Imperien)</option>
      <option value="worms-of-the-sky">⚔ Worms of the Sky (Dogfight, 2 Piloten)</option>
    </select>
  </label>
  <button id="ready" class="alt">✅ Bereit</button>
  <button id="openGame">▶ Spiel öffnen</button>
  <div class="small">Beide öffnen dasselbe Spiel. Alle Spiele laufen Handy gegen Handy über dieses Host-Handy. Spieler 1 startet die Welt/Partie, Spieler 2 steigt automatisch ein.</div>
</div>

<div class="card">
  <h2>Verbindung testen</h2>
  <input id="chat" placeholder="Nachricht an alle">
  <button id="send" class="alt">Senden</button>
  <div id="log"></div>
</div>

<script>
const $=id=>document.getElementById(id);
let me=JSON.parse(localStorage.getItem('spieleServerMe')||'null');
let clientId=localStorage.getItem('spieleServerClientId');
if(!clientId){clientId='c'+Date.now().toString(36)+Math.random().toString(36).slice(2);localStorage.setItem('spieleServerClientId',clientId);}
const params=new URLSearchParams(location.search);
const qrCode=params.get('code');
const urlName=(params.get('name')||'').trim();
if(qrCode)$('code').value=qrCode;
if(me&&me.name){$('name').value=me.name;$('rename').value=me.name;}
if(urlName){$('name').value=urlName;$('rename').value=urlName;}
let lastSeq=0, ready=false, joining=false;
const gameUrls={
 'wuermer-duell':location.origin+'/game/wuermer-duell.html',
 'brettspiele':location.origin+'/game/brettspiele.html',
 'burg-wuermer':location.origin+'/game/burg-wuermer.html',
 'wurm-gott':location.origin+'/game/wurm-gott.html',
 'wurm-imperium':location.origin+'/game/wurm-imperium.html',
 'worms-of-the-sky':location.origin+'/game/worms-of-the-sky.html'
};
async function api(path,body){
  const r=await fetch(path,body?{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)}:{});
  return r.json();
}
function log(t){$('log').textContent+=t+'\\n';$('log').scrollTop=99999;}
async function doJoin(name,code){
  if(joining)return false; joining=true;
  try{
    const r=await api('/api/join',{name,code,clientId});
    if(!r.ok){$('joinMsg').textContent='❌ '+r.error;return false;}
    me={id:r.id,name:r.name,code};
    localStorage.setItem('spieleServerMe',JSON.stringify(me));
    $('name').value=me.name;$('rename').value=me.name;showLobby(); log('✅ Verbunden als '+me.name);
    return true;
  }finally{joining=false;}
}
$('join').onclick=()=>doJoin($('name').value,$('code').value.trim());
function showLobby(){$('joinCard').hidden=true;$('lobby').hidden=false;}
function showJoin(msg){$('joinCard').hidden=false;$('lobby').hidden=true;if(msg)$('joinMsg').textContent=msg;}
// Nicht blind Lobby zeigen: gespeicherte ID kann von altem Server-Start stammen.
// poll() prüft sie gegen /api/state und tritt automatisch wieder bei.
if(me) showLobby();
async function doRename(){
  const name=$('rename').value.trim();
  if(!name){$('renameMsg').textContent='❌ Name darf nicht leer sein.';if(me)$('rename').value=me.name;return;}
  if(!me){$('name').value=name;$('renameMsg').textContent='Name übernommen – bitte beitreten.';showJoin();return;}
  if(name===me.name){$('renameMsg').textContent='✅ Name ist schon '+name;return;}
  $('renameBtn').disabled=true;
  try{
    const r=await api('/api/rename',{id:me.id,name});
    if(!r.ok){$('renameMsg').textContent='❌ '+(r.error||'Name nicht geändert');return;}
    me.name=r.name;$('name').value=r.name;$('rename').value=r.name;
    localStorage.setItem('spieleServerMe',JSON.stringify(me));
    $('renameMsg').textContent='✅ Name geändert: '+r.name;log('✏️ Du heißt jetzt '+r.name);poll();
  }catch(e){$('renameMsg').textContent='❌ Verbindung zum Host verloren';}
  finally{$('renameBtn').disabled=false;}
}
$('renameBtn').onclick=doRename;
$('rename').addEventListener('keydown',e=>{if(e.key==='Enter'){e.preventDefault();doRename();}});
$('ready').onclick=async()=>{if(!me)return;ready=!ready;await api('/api/ready',{id:me.id,ready});$('ready').textContent=ready?'✅ Bereit! (tippen zum Ändern)':'✅ Bereit';};
$('game').onchange=async()=>{if(me)await api('/api/game',{id:me.id,game:$('game').value});};
$('openGame').onclick=async()=>{if(!me){showJoin('Bitte erst beitreten.');return;}
  const game=$('game').value;
  await api('/api/event',{id:me.id,game,type:'start',data:JSON.stringify({game})});
  const u=new URL(gameUrls[game]);
  u.searchParams.set('mp','1');u.searchParams.set('server',location.origin);
  u.searchParams.set('room',me.code||'');u.searchParams.set('player',me.name);u.searchParams.set('playerId',me.id);
  location.href=u.toString();
};
$('send').onclick=async()=>{
  if(!me){log('Erst beitreten.');return;}
  await api('/api/event',{id:me.id,game:$('game').value,type:'chat',data:JSON.stringify({text:$('chat').value})});
  $('chat').value='';
};
async function poll(){
  try{
    let s=await api('/api/state'+(me?'?id='+encodeURIComponent(me.id):''));
    if(s.ok&&me&&!s.players.some(p=>p.id===me.id)){
      // Server wurde neu gestartet / Spieler abgelaufen: automatisch wieder beitreten.
      const code=(qrCode||me.code||'').trim();
      if(code===s.room&&me.name){
        if(await doJoin(me.name,code)) s=await api('/api/state?id='+encodeURIComponent(me.id));
      }else{
        const oldName=me.name||''; me=null; localStorage.removeItem('spieleServerMe');
        if(qrCode)$('code').value=qrCode;
        if(oldName&&qrCode){await doJoin(oldName,qrCode); s=await api('/api/state?id='+encodeURIComponent(me.id));}
        else showJoin('Server neu gestartet – bitte Raum-Code eingeben und beitreten.');
      }
    }
    if(s.ok){
      $('players').innerHTML=s.players.map(p=>'<div class="player">'+(p.ready?'✅ ':'⏳ ')+p.name.replace(/</g,'&lt;')+'</div>').join('')||'<div class="player">Noch niemand da</div>';
      if(document.activeElement!==$('game'))$('game').value=s.game;
      const mine=me&&s.players.find(p=>p.id===me.id); if(mine&&document.activeElement!==$('rename'))$('rename').value=mine.name;
    }
    const e=await api('/api/events?since='+lastSeq);
    for(const ev of e.events||[]){
      lastSeq=Math.max(lastSeq,ev.seq);
      if(ev.type==='chat')log(ev.playerName+': '+(ev.data.text||''));
      if(ev.type==='join')log('👋 '+ev.playerName+' ist da');
      if(ev.type==='rename')log('✏️ '+ev.playerName+' heißt jetzt so');
      if(ev.type==='start')log('▶ '+ev.playerName+' startet '+ev.game);
    }
  }catch(err){log('⚠️ Verbindung zum Host verloren');}
}
setInterval(poll,700);poll();
// Aus der PWA mit Code + Name gekommen: direkt beitreten, kein Extra-Tippen.
if(qrCode&&urlName&&!(me&&me.code===qrCode&&me.name===urlName)){doJoin(urlName,qrCode);}
</script><script>/* ☀️ Bildschirm bleibt an */(function(){var lock=null,vid=null;function v(){try{if(!vid){vid=document.createElement('video');vid.muted=true;vid.loop=true;vid.playsInline=true;vid.setAttribute('playsinline','');vid.src='data:video/mp4;base64,AAAAIGZ0eXBpc29tAAACAGlzb21pc28yYXZjMW1wNDEAAAMXbW9vdgAAAGxtdmhkAAAAAAAAAAAAAAAAAAAD6AAAA+gAAQAAAQAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAAAkF0cmFrAAAAXHRraGQAAAADAAAAAAAAAAAAAAABAAAAAAAAA+gAAAAAAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAABAAAAAAAAAAAAAAAAAABAAAAAAAIAAAACAAAAAAAkZWR0cwAAABxlbHN0AAAAAAAAAAEAAAPoAAAAAAABAAAAAAG5bWRpYQAAACBtZGhkAAAAAAAAAAAAAAAAAABAAAAAQABVxAAAAAAALWhkbHIAAAAAAAAAAHZpZGUAAAAAAAAAAAAAAABWaWRlb0hhbmRsZXIAAAABZG1pbmYAAAAUdm1oZAAAAAEAAAAAAAAAAAAAACRkaW5mAAAAHGRyZWYAAAAAAAAAAQAAAAx1cmwgAAAAAQAAASRzdGJsAAAAwHN0c2QAAAAAAAAAAQAAALBhdmMxAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAAIAAgBIAAAASAAAAAAAAAABFUxhdmM2My4yNC4xMDAgbGlieDI2NAAAAAAAAAAAAAAAGP//AAAANmF2Y0MBZAAK/+EAGWdkAAqs2V+IiMBEAAADAAQAAAMACDxIllgBAAZo6+PLIsD9+PgAAAAAEHBhc3AAAAABAAAAAQAAABRidHJ0AAAAAAAAFigAAAAAAAAAGHN0dHMAAAAAAAAAAQAAAAEAAEAAAAAAHHN0c2MAAAAAAAAAAQAAAAEAAAABAAAAAQAAABRzdHN6AAAAAAAAAsUAAAABAAAAFHN0Y28AAAAAAAAAAQAAA0cAAABidWR0YQAAAFptZXRhAAAAAAAAACFoZGxyAAAAAAAAAABtZGlyYXBwbAAAAAAAAAAAAAAAAC1pbHN0AAAAJal0b28AAAAdZGF0YQAAAAEAAAAATGF2ZjYzLjE2LjEwMAAAAAhmcmVlAAACzW1kYXQAAAKtBgX//6ncRem95tlIt5Ys2CDZI+7veDI2NCAtIGNvcmUgMTY0IHIzMTA4IDMxZTE5ZjkgLSBILjI2NC9NUEVHLTQgQVZDIGNvZGVjIC0gQ29weWxlZnQgMjAwMy0yMDIzIC0gaHR0cDovL3d3dy52aWRlb2xhbi5vcmcveDI2NC5odG1sIC0gb3B0aW9uczogY2FiYWM9MSByZWY9MyBkZWJsb2NrPTE6MDowIGFuYWx5c2U9MHgzOjB4MTEzIG1lPWhleCBzdWJtZT03IHBzeT0xIHBzeV9yZD0xLjAwOjAuMDAgbWl4ZWRfcmVmPTEgbWVfcmFuZ2U9MTYgY2hyb21hX21lPTEgdHJlbGxpcz0xIDh4OGRjdD0xIGNxbT0wIGRlYWR6b25lPTIxLDExIGZhc3RfcHNraXA9MSBjaHJvbWFfcXBfb2Zmc2V0PS0yIHRocmVhZHM9MSBsb29rYWhlYWRfdGhyZWFkcz0xIHNsaWNlZF90aHJlYWRzPTAgbnI9MCBkZWNpbWF0ZT0xIGludGVybGFjZWQ9MCBibHVyYXlfY29tcGF0PTAgY29uc3RyYWluZWRfaW50cmE9MCBiZnJhbWVzPTMgYl9weXJhbWlkPTIgYl9hZGFwdD0xIGJfYmlhcz0wIGRpcmVjdD0xIHdlaWdodGI9MSBvcGVuX2dvcD0wIHdlaWdodHA9MiBrZXlpbnQ9MjUwIGtleWludF9taW49MSBzY2VuZWN1dD00MCBpbnRyYV9yZWZyZXNoPTAgcmNfbG9va2FoZWFkPTQwIHJjPWNyZiBtYnRyZWU9MSBjcmY9MjMuMCBxY29tcD0wLjYwIHFwbWluPTAgcXBtYXg9NjkgcXBzdGVwPTQgaXBfcmF0aW89MS40MCBhcT0xOjEuMDAAgAAAABBliIQAFf/+98nvwKbr29+B';vid.style.cssText='position:fixed;width:2px;height:2px;opacity:0.01;pointer-events:none;bottom:0;left:0';document.body.appendChild(vid);}var q=vid.play();if(q&&q.catch)q.catch(function(){});}catch(e){}}function k(){if(document.visibilityState==='hidden')return;if('wakeLock' in navigator){navigator.wakeLock.request('screen').then(function(l){lock=l;l.addEventListener('release',function(){lock=null;setTimeout(k,1000);});}).catch(v);}else v();}k();document.addEventListener('visibilitychange',k);document.addEventListener('pointerdown',k,{passive:true});setInterval(function(){if(!lock)k();},30000);})();</script></body></html>
""";
}
