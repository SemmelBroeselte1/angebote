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

## Hinweis HTTPS-PWA

Die Spiele-PWA läuft über HTTPS und darf aus dem Browser heraus kein HTTP im
WLAN aufrufen (Mixed Content). Deshalb ist die Lobby-Seite vom Host-Handy der
Einstieg: Sie hält die Verbindung zum Server und öffnet das Spiel mit
`?mp=1&server=<adresse>&room=<code>&player=<name>`. Für echte Züge im Spiel
wird die Spiellogik als Nächstes an dieses Event-Protokoll angebunden
(Host bestimmt Reihenfolge/Zufall, andere Handys zeigen denselben Stand).
