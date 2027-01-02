# Multiplayer-Protokoll

Basis: `http://<host-ip>:8765`. Alle Antworten JSON, CORS offen (`*`).

| Route | Methode | Body / Query | Zweck |
|---|---|---|---|
| `/` | GET | – | Lobby-Seite für Kinder-Handys |
| `/api/join` | POST | `{name, code}` | Beitreten, liefert Spieler-`id` |
| `/api/state?id=<id>` | GET | – | Raum, gewähltes Spiel, Spieler + Bereit-Status (gleichzeitig Heartbeat) |
| `/api/ready` | POST | `{id, ready}` | Bereit-Status setzen |
| `/api/game` | POST | `{id, game}` | Spiel wählen: `wuermer-duell`, `brettspiele`, `burg-wuermer` |
| `/api/event` | POST | `{id, game, type, data}` | Spielzug/Ereignis an alle (`data` = JSON-Text) |
| `/api/events?since=<seq>` | GET | – | Neue Events seit `seq` (Polling ca. alle 500–700 ms) |
| `/api/leave` | POST | `{id}` | Lobby verlassen |

## Event-Typen je Spiel (Vorbereitung)

- **Würmer-Duell:** `move` `{worm, dx}`, `aim` `{angle}`, `shoot` `{weapon, angle, power}`, `turn` `{next}`
- **Brettspiele:** `roll` `{value}`, `move` `{game, piece, from, to}`, `turn` `{next}`
- **Burg-Würmer:** `move` `{dx}`, `shoot` `{angle, power, weapon}`, `shield` `{}`, `turn` `{next}`
- **Allgemein:** `join`, `chat` `{text}`, `start` `{game}`, `game`

## Würmer-Duell (fertig angebunden, App v1.4 / Spiel v8)

Die HTTPS-PWA darf kein HTTP im WLAN aufrufen (Mixed Content). Deshalb liefert
die App das Spiel selbst aus: Lobby → `▶ Spiel öffnen` öffnet
`/game/wuermer-duell.html?mp=1&playerId=<id>&player=<name>&room=<code>`
vom Host-Handy (gleiche Herkunft, `/api/...` erlaubt).

- Reihenfolge in der Lobby = Teams: 1. Spieler 🔵, 2. Spieler 🔴, weitere schauen zu.
- Der 1. Spieler startet automatisch, sobald 2 Spieler da sind, und schickt
  `wd-init` mit dem kompletten Spielstand (Landschaft, Würmer, Wind, Wetter).
- Nur wer dran ist, kann laufen/zielen/schießen; Position+Zielen gehen als
  `wd-sync` (Snapshot, ca. alle 0,35 s) an den anderen.
- Schuss: `wd-fire` {weapon, power, snap}; der andere spielt den Schuss mit.
  Danach rechnet nur der Schütze den nächsten Zug aus und schickt `wd-sync`
  mit dem neuen Stand – so bleibt alles synchron, kein Singleplayer/AI im MP.
- Munition ist pro Team getrennt. Neues Duell startet der 1. Spieler (🎲).

## Wurm-Gott + Wurm-Imperium (App v2.6)

Beide Echtzeit-Spiele laufen host-autoritativ: Spieler 1 (1. in der Lobby)
rechnet die Partie, Spieler 2 schickt Befehle und bekommt den Spielstand
als Snapshot (Seiten getauscht, damit jeder sein Volk/Imperium als seins
sieht). Kein Computer-Gegner im Multiplayer, gleicher Start für beide
(Gott: 6 Würmer + 70 Mana; Imperium: 200/200/100/100, keine Shop-Vorteile).

- **Wurm-Gott** (`/game/wurm-gott.html`): `wg-init` (Welt + Spielstand),
  `wg-snap` (Spielstand ca. alle 0,65 s), `wg-cmd` `{tool,x,y}` (Werkzeug/
  Wunder des 2. Spielers, Host wendet als Volk 2 an), `wg-want`, `wg-pause`.
  Spieler 1 wählt Welt/Schwierigkeit und startet, Spieler 2 steigt ein.
- **Wurm-Imperium** (`/game/wurm-imperium.html`): `wi-init` (Karte + Stand),
  `wi-snap`, `wi-cmd` `{k: order|build|train|age|upgrade|queueClear|sell|
  buyFood|heal|demolish|stop|attackAll|defendAll|auto, …}` (Host prüft
  Besitz/Kosten und führt für Seite 2 aus), `wi-want`, `wi-pause`.
  Auto-Arbeit läuft für beide Seiten (jeder schaltet seine eigene).
- Server behält nur den neuesten `*-init`/`*-snap` je Spiel, Datenlimit
  600.000 Zeichen für Snapshots.

## Worms of the Sky Dogfight (App v2.7, Spiel v22)

Handy gegen Handy, kein Computergegner/Flügelmann, fair ohne Hangar-Boni.
Anders als Gott/Imperium rechnet **jedes Handy sein eigenes Flugzeug**
(responsiv); der Gegner kommt als Zustand und wird interpoliert.

- Spieler 1 wählt Flugzeug/Farbe/Wetter und startet, Spieler 2 wählt
  Flugzeug/Farbe und steigt per `ws-init` `{gameId, weather, windDir}`
  automatisch ein. Start in der Luft an der Frontlinie, aufeinander zu.
- `ws-snap` ca. alle 120 ms je Pilot: Position, Kurs, Lage, Tempo, HP,
  Flugzeug, Farbe, Name, `firing`, `onGround`, `over`. Server behält den
  neuesten Snapshot je Spiel **und Spieler**.
- Treffer meldet der Schütze: `ws-hit` `{gameId, round, dmg}` (MG und
  Bomben-Sprengradius). Gegner-Leuchtspur wird aus `firing` gezeichnet.
- `ws-bomb` `{x,y,z,vx,vy,vz,heading}` zeigt die gegnerische Bombe.
- Abschuss oder Absturz = Punkt für den Gegner: `ws-down`
  `{gameId, round, scorer, cause}`. Danach respawnen beide in der Luft;
  zuerst 3 Punkte gewinnt, Revanche startet Spieler 1.
- `ws-quit`: Gegner ist ins Menü gegangen, Partie endet. Pause gibt es
  im Dogfight nicht. Einzelspieler-Flugstand wird nie überschrieben.
