# Spiele-Server (Android APK)

Ein Handy ist der Server im WLAN, die Kinder treten mit ihren Handys bei.
Keine Cloud, kein Konto, keine Werbung.

## Installieren

1. Neueste APK aus den Releases herunterladen (`spiele-server.apk`).
2. Auf dem Host-Handy installieren (Android fragt ggf. nach Erlaubnis für diese Quelle).
3. App öffnen, **▶ Server starten**.
4. Die App zeigt eine Adresse, z. B. `http://192.168.178.42:8765`, und einen 4-stelligen Raum-Code.

## Kinder verbinden

1. Gleiches WLAN wie das Host-Handy.
2. Im Browser die angezeigte Adresse öffnen.
3. Name + Raum-Code eingeben, **Beitreten**.
4. Spiel wählen, **Bereit**, dann **▶ Spiel öffnen**.

Vorbereitete Spiele: Würmer-Duell, Brettspiele (Mensch ärgere Dich nicht, Dame …), Burg-Würmer, Wurm-Gott, Wurm-Imperium, Worms of the Sky (Dogfight Handy gegen Handy, zuerst 3 Abschüsse).

## Technik

- Vordergrund-Dienst mit Benachrichtigung + Wake Lock, damit Android den Server nicht im Hintergrund schließt.
- HTTP-Server auf Port 8765, Lobby-Seite wird direkt vom Handy ausgeliefert.
- Spielzüge laufen als Events über den Server (Polling), siehe `docs/PROTOKOLL.md`.
- APK wird per GitHub Actions gebaut (`.github/workflows/build-apk.yml`) und als Release veröffentlicht.

## GitHub Actions

Der Workflow liegt als `build-apk-workflow.yml` bei (die GitHub-Verbindung darf
keine Dateien unter `.github/workflows/` schreiben). Einmalig im Repo
`angebote` auf GitHub: Datei nach `.github/workflows/build-spiele-server.yml`
kopieren, danach baut jeder Push unter `spiele-server/**` die APK und
veröffentlicht sie als Release.
