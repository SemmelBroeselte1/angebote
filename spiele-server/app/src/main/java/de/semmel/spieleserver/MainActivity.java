package de.semmel.spieleserver;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

public class MainActivity extends Activity {
    private TextView status;
    private TextView qrCaption;
    private ImageView qrView;
    private Button toggle;
    private Button copyBtn;
    private Button lobbyBtn;
    private String qrContent = "";
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(Color.rgb(232, 246, 236));

        TextView title = new TextView(this);
        title.setText("🎮 Spiele-Server");
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("\nDieses Handy ist der Server.\nKinder-Handys: gleiches WLAN, in der Spiele-PWA auf \u201eMultiplayer beitreten\u201c tippen und den Beitritts-Code eingeben. QR-Code geht auch.\n");
        info.setTextSize(17);
        root.addView(info);

        status = new TextView(this);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        status.setPadding(24, 32, 24, 32);
        status.setBackgroundColor(Color.WHITE);
        status.setTextIsSelectable(false);
        root.addView(status);

        copyBtn = new Button(this);
        copyBtn.setText("📋 Beitritts-Code kopieren");
        copyBtn.setTextSize(18);
        copyBtn.setPadding(24, 24, 24, 24);
        copyBtn.setOnClickListener(v -> {
            if (!ServerService.running) return;
            String code = joinCode(ServerService.address, ServerService.roomCode);
            String text = code.isEmpty() ? ServerService.address + "/?code=" + ServerService.roomCode : code;
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Spiele-Server Beitritts-Code", text));
            Toast.makeText(this, "Kopiert: " + text, Toast.LENGTH_LONG).show();
        });
        root.addView(copyBtn);

        lobbyBtn = new Button(this);
        lobbyBtn.setText("🎮 Lobby auf diesem Handy öffnen");
        lobbyBtn.setTextSize(18);
        lobbyBtn.setPadding(24, 24, 24, 24);
        lobbyBtn.setOnClickListener(v -> {
            if (!ServerService.running) return;
            String url = ServerService.address + "/?code=" + ServerService.roomCode;
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
            catch (Exception e) { Toast.makeText(this, "Kein Browser gefunden – Adresse kopieren", Toast.LENGTH_LONG).show(); }
        });
        root.addView(lobbyBtn);

        qrCaption = new TextView(this);
        qrCaption.setText("📷 Mit dem Kinder-Handy scannen:");
        qrCaption.setTextSize(18);
        qrCaption.setGravity(Gravity.CENTER);
        qrCaption.setPadding(0, 28, 0, 8);
        root.addView(qrCaption);

        qrView = new ImageView(this);
        qrView.setBackgroundColor(Color.WHITE);
        qrView.setPadding(24, 24, 24, 24);
        int qrSize = (int) (240 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(qrSize, qrSize);
        qrParams.gravity = Gravity.CENTER_HORIZONTAL;
        qrView.setLayoutParams(qrParams);
        qrView.setContentDescription("QR-Code mit Server-Adresse und Raum-Code");
        root.addView(qrView);

        toggle = new Button(this);
        toggle.setTextSize(20);
        toggle.setPadding(24, 32, 24, 32);
        toggle.setOnClickListener(v -> {
            Intent i = new Intent(this, ServerService.class);
            if (ServerService.running) {
                stopService(i);
            } else if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(i);
            } else {
                startService(i);
            }
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(this::refresh, 600);
        });
        TextView games = new TextView(this);
        games.setText("\nVorbereitete Spiele:\n🪱 Würmer-Duell\n🎲 Brettspiele (Mensch ärgere Dich nicht, Dame …)\n🏰 Burg-Würmer\n👑 Wurm-Gott\n🏰 Wurm-Imperium\n⚔ Worms of the Sky (Dogfight)\n\nServer läuft im Vordergrund-Dienst weiter, auch wenn du die App wechselst. Zum Beenden hier stoppen.");
        games.setTextSize(16);
        root.addView(games);

        // Inhalt scrollt, Start/Stop bleibt immer sichtbar unten angepinnt
        // (vorher lag der Knopf unter dem grossen QR-Code im Scrollbereich).
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setNestedScrollingEnabled(true);
        root.setLayoutParams(new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        scroll.addView(root);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(Color.rgb(232, 246, 236));
        outer.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        toggleParams.setMargins(48, 16, 48, 48);
        outer.addView(toggle, toggleParams);
        setContentView(outer);
        refresh();
    }

    private void refresh() {
        // Solange der Server läuft, Bildschirm wach halten (sonst stoppt
        // auf manchen Handys das Spiel, wenn das Display ausgeht).
        if (ServerService.running) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if (ServerService.running) {
            String joinCode = joinCode(ServerService.address, ServerService.roomCode);
            status.setText("✅ Server läuft\n\n" + ServerService.address
                    + (joinCode.isEmpty() ? "" : "\n\n🎮 Beitritts-Code (in der PWA eingeben):\n" + joinCode)
                    + "\n\nRaum-Code: " + ServerService.roomCode
                    + "\nSpieler in Lobby: " + ServerService.playerCount
                    + "\n☀️ Bildschirm bleibt an, solange der Server läuft");
            toggle.setText("⏹ Server stoppen");
            String content = ServerService.address + "/?code=" + ServerService.roomCode;
            if (!content.equals(qrContent)) {
                qrContent = content;
                qrView.setImageBitmap(makeQr(content));
            }
            qrCaption.setVisibility(View.VISIBLE);
            qrView.setVisibility(View.VISIBLE);
            copyBtn.setVisibility(View.VISIBLE);
            lobbyBtn.setVisibility(View.VISIBLE);
        } else {
            status.setText("⏸ Server ist aus"
                    + (ServerService.error.isEmpty() ? "" : "\n\nFehler: " + ServerService.error));
            toggle.setText("▶ Server starten");
            qrContent = "";
            qrCaption.setVisibility(View.GONE);
            qrView.setVisibility(View.GONE);
            copyBtn.setVisibility(View.GONE);
            lobbyBtn.setVisibility(View.GONE);
        }
        handler.postDelayed(this::refresh, 1000);
    }


    // Beitritts-Code für die PWA (statt QR scannen): nur Buchstaben,
    // 8 Stück, ohne I/O (Verwechslung), z. B. KTXM-PWQZ.
    // Kodiert 192.168.<subnet>.<host> + Raum-Code (4 Buchstaben).
    // Die PWA dekodiert daraus die Server-Adresse im WLAN.
    static String joinCode(String address, String roomCode) {
        try {
            String ip = address.replace("http://", "").split(":")[0];
            String[] parts = ip.split("\\.");
            if (parts.length != 4 || !"192".equals(parts[0]) || !"168".equals(parts[1])) return "";
            long subnet = Long.parseLong(parts[2]);
            long host = Long.parseLong(parts[3]);
            if (subnet > 255 || host < 1 || host > 254 || roomCode == null || roomCode.length() != 4) return "";
            String alph = ServerState.CODE_ALPH;
            long room = 0;
            for (int i = 0; i < 4; i++) {
                int d = alph.indexOf(roomCode.charAt(i));
                if (d < 0) return "";
                room = room * 24 + d;
            }
            long v = ((subnet * 256) + host) * 331776L + room;
            char[] out = new char[8];
            for (int i = 7; i >= 0; i--) { out[i] = alph.charAt((int) (v % 24)); v /= 24; }
            return new String(out, 0, 4) + "-" + new String(out, 4, 4);
        } catch (Exception e) {
            return "";
        }
    }

    private Bitmap makeQr(String content) {
        try {
            int size = 720;
            BitMatrix matrix = new MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size);
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    bitmap.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bitmap;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
