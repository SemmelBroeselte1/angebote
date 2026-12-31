package de.semmel.spieleserver;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;
    private Button toggle;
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
        info.setText("\nDieses Handy ist der Server.\nKinder-Handys: gleiches WLAN, dann im Browser die Adresse unten öffnen und Raum-Code eingeben.\n");
        info.setTextSize(17);
        root.addView(info);

        status = new TextView(this);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        status.setPadding(24, 32, 24, 32);
        status.setBackgroundColor(Color.WHITE);
        root.addView(status);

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
            handler.postDelayed(this::refresh, 600);
        });
        root.addView(toggle);

        TextView games = new TextView(this);
        games.setText("\nVorbereitete Spiele:\n🪱 Würmer-Duell\n🎲 Brettspiele (Mensch ärgere Dich nicht, Dame …)\n🏰 Burg-Würmer\n\nServer läuft im Vordergrund-Dienst weiter, auch wenn du die App wechselst. Zum Beenden hier stoppen.");
        games.setTextSize(16);
        root.addView(games);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void refresh() {
        if (ServerService.running) {
            status.setText("✅ Server läuft\n\n" + ServerService.address
                    + "\n\nRaum-Code: " + ServerService.roomCode
                    + "\nSpieler in Lobby: " + ServerService.playerCount);
            toggle.setText("⏹ Server stoppen");
        } else {
            status.setText("⏸ Server ist aus"
                    + (ServerService.error.isEmpty() ? "" : "\n\nFehler: " + ServerService.error));
            toggle.setText("▶ Server starten");
        }
        handler.postDelayed(this::refresh, 1000);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
