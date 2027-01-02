package de.semmel.spieleserver;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class ServerState {
    public static class Player {
        public String id, name, clientId;
        public boolean ready;
        public long lastSeen;
    }
    public static class Event {
        public long seq;
        public String playerId, playerName, game, type, data;
    }

    public static final String CODE_ALPH = "ABCDEFGHJKLMNPQRSTUVWXYZ"; // nur Buchstaben, ohne I/O
    public String roomCode = makeRoomCode();

    private static String makeRoomCode() {
        Random r = new Random();
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 4; i++) s.append(CODE_ALPH.charAt(r.nextInt(CODE_ALPH.length())));
        return s.toString();
    }

    // Zugangscode = nur 4 Buchstaben. Er kodiert die Server-Adresse
    // 192.168.<subnet>.<host> (subnet 0-255, host 1-254 = 65024 Werte,
    // 24^4 = 331776, also 5 Zufalls-Varianten pro Adresse), damit die
    // PWA den Server allein aus den 4 Buchstaben findet. Raum-Code und
    // Zugangscode sind derselbe Code. Bei anderen Netzen (nicht
    // 192.168.x.y) bleibt es beim Zufalls-Code + Adresse/QR.
    public void setAccessCodeForIp(String ip) {
        try {
            String[] parts = ip.split("\\.");
            if (parts.length != 4 || !"192".equals(parts[0]) || !"168".equals(parts[1])) return;
            long subnet = Long.parseLong(parts[2]);
            long host = Long.parseLong(parts[3]);
            if (subnet > 255 || host < 1 || host > 254) return;
            long base = subnet * 254 + (host - 1);
            long v = base + new Random().nextInt(5) * 65024L;
            char[] out = new char[4];
            for (int i = 3; i >= 0; i--) { out[i] = CODE_ALPH.charAt((int) (v % 24)); v /= 24; }
            roomCode = new String(out);
        } catch (Exception ignored) {}
    }
    public String game = "wuermer-duell";
    public final Map<String, Player> players = new LinkedHashMap<>();
    public final List<Event> events = new ArrayList<>();
    private long nextSeq = 1;

    public synchronized Player join(String name) { return join(name, ""); }

    public synchronized Player join(String name, String clientId) {
        if (clientId != null && !clientId.isEmpty()) {
            for (Player old : players.values()) {
                if (clientId.equals(old.clientId)) {
                    old.name = (name == null || name.trim().isEmpty()) ? old.name : name.trim();
                    if (old.name.length() > 24) old.name = old.name.substring(0, 24);
                    old.lastSeen = System.currentTimeMillis();
                    return old;
                }
            }
        }
        Player p = new Player();
        p.clientId = clientId == null ? "" : clientId;
        p.id = UUID.randomUUID().toString();
        p.name = (name == null || name.trim().isEmpty()) ? "Spieler" : name.trim();
        if (p.name.length() > 24) p.name = p.name.substring(0, 24);
        p.lastSeen = System.currentTimeMillis();
        players.put(p.id, p);
        addEvent(p, "lobby", "join", "{}");
        return p;
    }

    public synchronized Player rename(String id, String name) {
        Player p = players.get(id);
        if (p == null || name == null || name.trim().isEmpty()) return null;
        p.name = name.trim();
        if (p.name.length() > 24) p.name = p.name.substring(0, 24);
        p.lastSeen = System.currentTimeMillis();
        addEvent(p, "lobby", "rename", "{}");
        return p;
    }

    public synchronized void touch(String id) {
        Player p = players.get(id);
        if (p != null) p.lastSeen = System.currentTimeMillis();
        long cutoff = System.currentTimeMillis() - 45000;
        players.values().removeIf(x -> x.lastSeen < cutoff);
    }

    public synchronized Event addEvent(Player p, String game, String type, String data) {
        Event e = new Event();
        e.seq = nextSeq++;
        e.playerId = p == null ? "" : p.id;
        e.playerName = p == null ? "Server" : p.name;
        e.game = game == null ? this.game : game;
        e.type = type == null ? "event" : type;
        e.data = data == null ? "{}" : data;
        // Spielstand-Snapshots (Wurm-Gott/Imperium) sind größer als Züge:
        if (e.data.length() > 600000) e.data = e.data.substring(0, 600000);
        // Nur den neuesten Snapshot je Spiel UND Spieler behalten
        // (Dogfight: beide Piloten schicken laufend ihren Zustand)
        if (e.type.endsWith("-snap") || e.type.endsWith("-init"))
            events.removeIf(old -> old.game.equals(e.game) && old.type.equals(e.type)
                    && old.playerId.equals(e.playerId));
        events.add(e);
        while (events.size() > 500) events.remove(0);
        return e;
    }

    public synchronized String stateJson() {
        touch(null);
        StringBuilder s = new StringBuilder();
        s.append("{\"ok\":true,\"room\":\"").append(roomCode)
         .append("\",\"game\":\"").append(esc(game)).append("\",\"players\":[");
        boolean first = true;
        for (Player p : players.values()) {
            if (!first) s.append(',');
            first = false;
            s.append("{\"id\":\"").append(p.id).append("\",\"name\":\"").append(esc(p.name))
             .append("\",\"ready\":").append(p.ready).append('}');
        }
        s.append("],\"lastSeq\":").append(nextSeq - 1).append('}');
        return s.toString();
    }

    public synchronized String eventsJson(long since) {
        StringBuilder s = new StringBuilder("{\"ok\":true,\"events\":[");
        boolean first = true;
        for (Event e : events) {
            if (e.seq <= since) continue;
            if (!first) s.append(',');
            first = false;
            s.append("{\"seq\":").append(e.seq)
             .append(",\"playerId\":\"").append(esc(e.playerId))
             .append("\",\"playerName\":\"").append(esc(e.playerName))
             .append("\",\"game\":\"").append(esc(e.game))
             .append("\",\"type\":\"").append(esc(e.type))
             .append("\",\"data\":").append(isJson(e.data) ? e.data : "\"" + esc(e.data) + "\"")
             .append('}');
        }
        return s.append("]}").toString();
    }

    static boolean isJson(String v) {
        String t = v.trim();
        return (t.startsWith("{") && t.endsWith("}")) || (t.startsWith("[") && t.endsWith("]"));
    }

    public static String esc(String v) {
        if (v == null) return "";
        return v.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
