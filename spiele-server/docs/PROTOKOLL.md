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
