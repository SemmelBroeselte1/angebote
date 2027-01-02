package de.semmel.spieleserver;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GameHttpServer {
    public static final int PORT = 8765;
    public final ServerState state = new ServerState();
    private ServerSocket socket;
    private ExecutorService pool;
    private volatile boolean running;
    public Context context;

    public void start() throws Exception {
        socket = new ServerSocket(PORT);
        pool = Executors.newCachedThreadPool();
        running = true;
        Thread accept = new Thread(() -> {
            while (running) {
                try {
                    Socket client = socket.accept();
                    pool.execute(() -> handle(client));
                } catch (Exception ignored) {
                    if (!running) break;
                }
            }
        }, "spiele-server-accept");
        accept.setDaemon(true);
        accept.start();
    }

    public void stop() {
        running = false;
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        if (pool != null) pool.shutdownNow();
    }

    private void handle(Socket client) {
        try (Socket c = client) {
            c.setSoTimeout(10000);
            BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
            String line = in.readLine();
            if (line == null) return;
            String[] parts = line.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "/";
            int length = 0;
            String h;
            while ((h = in.readLine()) != null && !h.isEmpty()) {
                if (h.toLowerCase().startsWith("content-length:"))
                    length = Integer.parseInt(h.substring(15).trim());
            }
            StringBuilder body = new StringBuilder();
            for (int i = 0; i < length; i++) {
                int ch = in.read();
                if (ch < 0) break;
                body.append((char) ch);
            }
            String json = body.toString();
            String route = path.split("\\?")[0];
            String out;
            String type = "application/json; charset=utf-8";

            if ("OPTIONS".equals(method)) {
                out = "{}";
            } else if ("/".equals(route) || "/index.html".equals(route)) {
                out = LobbyPage.HTML;
                type = "text/html; charset=utf-8";
            } else if (route.startsWith("/game/") && (route.endsWith("/wuermer-duell.html")
                    || route.endsWith("/burg-wuermer.html") || route.endsWith("/brettspiele.html")
                    || route.endsWith("/wurm-gott.html") || route.endsWith("/wurm-imperium.html")
                    || route.endsWith("/worms-of-the-sky.html"))) {
                // Spiele direkt vom Host-Handy: gleiche HTTP-Herkunft wie die Lobby,
                // dadurch dürfen sie die /api-Routen aufrufen (kein Mixed Content).
                out = assetText(route.substring(route.lastIndexOf('/') + 1));
                type = "text/html; charset=utf-8";
            } else if ("/api/state".equals(route)) {
                state.touch(query(path, "id"));
                out = state.stateJson();
            } else if ("/api/events".equals(route)) {
                long since = 0;
                try { since = Long.parseLong(query(path, "since")); } catch (Exception ignored) {}
                out = state.eventsJson(since);
            } else if ("/api/join".equals(route)) {
                if (!state.roomCode.equalsIgnoreCase(field(json, "code").trim())) {
                    out = "{\"ok\":false,\"error\":\"Raum-Code falsch\"}";
                } else {
                    ServerState.Player p = state.join(field(json, "name"), field(json, "clientId"));
                    out = "{\"ok\":true,\"id\":\"" + p.id + "\",\"name\":\"" + ServerState.esc(p.name)
                            + "\",\"room\":\"" + state.roomCode + "\"}";
                }
            } else if ("/api/rename".equals(route)) {
                ServerState.Player p = state.rename(field(json, "id"), field(json, "name"));
                out = p == null ? "{\"ok\":false,\"error\":\"Name nicht geändert\"}"
                        : "{\"ok\":true,\"id\":\"" + p.id + "\",\"name\":\"" + ServerState.esc(p.name) + "\"}";
            } else if ("/api/ready".equals(route)) {
                ServerState.Player p = player(json);
                if (p != null) { p.ready = json.contains("\"ready\":true"); state.touch(p.id); }
                out = state.stateJson();
            } else if ("/api/game".equals(route)) {
                if (player(json) != null) {
                    String g = field(json, "game");
                    if (g.equals("wuermer-duell") || g.equals("brettspiele") || g.equals("burg-wuermer")
                            || g.equals("wurm-gott") || g.equals("wurm-imperium")
                            || g.equals("worms-of-the-sky")) {
                        state.game = g;
                        state.addEvent(player(json), g, "game", "{}");
                    }
                }
                out = state.stateJson();
            } else if ("/api/event".equals(route)) {
                ServerState.Player p = player(json);
                if (p == null) {
                    out = "{\"ok\":false,\"error\":\"Nicht beigetreten\"}";
                } else {
                    state.touch(p.id);
                    ServerState.Event e = state.addEvent(p, field(json, "game"), field(json, "type"), rawData(json));
                    out = "{\"ok\":true,\"seq\":" + e.seq + "}";
                }
            } else if ("/api/leave".equals(route)) {
                ServerState.Player p = player(json);
                if (p != null) state.players.remove(p.id);
                out = "{\"ok\":true}";
            } else {
                out = "{\"ok\":false,\"error\":\"Nicht gefunden\"}";
            }
            byte[] bytes = out.getBytes(StandardCharsets.UTF_8);
            OutputStream os = c.getOutputStream();
            String head = "HTTP/1.1 200 OK\r\nContent-Type: " + type
                    + "\r\nContent-Length: " + bytes.length
                    + "\r\nAccess-Control-Allow-Origin: *"
                    + "\r\nAccess-Control-Allow-Methods: GET,POST,OPTIONS"
                    + "\r\nAccess-Control-Allow-Headers: Content-Type"
                    + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
            os.write(head.getBytes(StandardCharsets.UTF_8));
            os.write(bytes);
            os.flush();
        } catch (Exception ignored) {
        }
    }

    private String assetText(String name) {
        try (InputStream is = context.getAssets().open(name)) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "<!doctype html><meta charset=utf-8><p>Spiel fehlt in der App.</p>";
        }
    }

    private ServerState.Player player(String json) {
        return state.players.get(field(json, "id"));
    }

    static String query(String path, String key) {
        Matcher m = Pattern.compile("[?&]" + key + "=([^&]*)").matcher(path);
        return m.find() ? java.net.URLDecoder.decode(m.group(1), StandardCharsets.UTF_8) : "";
    }

    static String field(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
        if (!m.find()) return "";
        return m.group(1).replace("\\\"", "\"").replace("\\n", "\n")
                .replace("\\/", "/").replace("\\\\", "\\");
    }

    // data wird von der Lobby als JSON-Text geschickt: "data":"{...}"
    static String rawData(String json) {
        String d = field(json, "data");
        return d.isEmpty() ? "{}" : d;
    }
}
