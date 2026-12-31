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
.player{padding:9px 0;border-bottom:1px solid #eee;font-size:18px}.small{color:#567;font-size:14px}
#log{white-space:pre-wrap;font-size:15px;max-height:180px;overflow:auto}
</style></head><body>
<h1>🎮 Spiele-Server</h1>
<div class="small">Gleiches WLAN wie das Host-Handy. Kein Internet nötig.</div>

<div class="card" id="joinCard">
  <label>Dein Name<input id="name" placeholder="z. B. Papa / Kind" autocomplete="name"></label>
  <label>Raum-Code vom Host-Handy<input id="code" inputmode="numeric" placeholder="4 Zahlen"></label>
  <button id="join">Beitreten</button>
  <div id="joinMsg" class="small"></div>
</div>

<div class="card" id="lobby" hidden>
  <h2>Lobby</h2>
  <div id="players"></div>
  <label>Spiel
    <select id="game">
      <option value="wuermer-duell">🪱 Würmer-Duell</option>
      <option value="brettspiele">🎲 Brettspiele / Mensch ärgere Dich nicht / Dame</option>
      <option value="burg-wuermer">🏰 Burg-Würmer</option>
    </select>
  </label>
  <button id="ready" class="alt">✅ Bereit</button>
  <button id="openGame">▶ Spiel öffnen</button>
  <div class="small">Beide öffnen dasselbe Spiel. Würmer-Duell läuft dann Handy gegen Handy über dieses Host-Handy (1. Spieler 🔵, 2. Spieler 🔴).</div>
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
const qrCode=new URLSearchParams(location.search).get('code');
if(qrCode)$('code').value=qrCode;
let lastSeq=0, ready=false;
const gameUrls={
 'wuermer-duell':location.origin+'/game/wuermer-duell.html',
 'brettspiele':'https://semmelbroeselte1.github.io/angebote/games/brettspiele.html',
 'burg-wuermer':'https://semmelbroeselte1.github.io/angebote/games/burg-wuermer.html'
};
async function api(path,body){
  const r=await fetch(path,body?{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)}:{});
  return r.json();
}
function log(t){$('log').textContent+=t+'\\n';$('log').scrollTop=99999;}
$('join').onclick=async()=>{
  const r=await api('/api/join',{name:$('name').value,code:$('code').value.trim()});
  if(!r.ok){$('joinMsg').textContent='❌ '+r.error;return;}
  me={id:r.id,name:r.name,code:$('code').value.trim()};
  localStorage.setItem('spieleServerMe',JSON.stringify(me));
  showLobby(); log('✅ Verbunden als '+me.name);
};
function showLobby(){$('joinCard').hidden=true;$('lobby').hidden=false;}
if(me) showLobby();
$('ready').onclick=async()=>{ready=!ready;await api('/api/ready',{id:me.id,ready});$('ready').textContent=ready?'✅ Bereit! (tippen zum Ändern)':'✅ Bereit';};
$('game').onchange=async()=>{if(me)await api('/api/game',{id:me.id,game:$('game').value});};
$('openGame').onclick=async()=>{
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
    const s=await api('/api/state'+(me?'?id='+encodeURIComponent(me.id):''));
    if(s.ok){
      $('players').innerHTML=s.players.map(p=>'<div class="player">'+(p.ready?'✅ ':'⏳ ')+p.name.replace(/</g,'&lt;')+'</div>').join('')||'<div class="player">Noch niemand da</div>';
      if(document.activeElement!==$('game'))$('game').value=s.game;
    }
    const e=await api('/api/events?since='+lastSeq);
    for(const ev of e.events||[]){
      lastSeq=Math.max(lastSeq,ev.seq);
      if(ev.type==='chat')log(ev.playerName+': '+(ev.data.text||''));
      if(ev.type==='join')log('👋 '+ev.playerName+' ist da');
      if(ev.type==='start')log('▶ '+ev.playerName+' startet '+ev.game);
    }
  }catch(err){log('⚠️ Verbindung zum Host verloren');}
}
setInterval(poll,700);poll();
</script></body></html>
""";
}
