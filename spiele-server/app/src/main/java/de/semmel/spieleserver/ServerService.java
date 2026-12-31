package de.semmel.spieleserver;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

public class ServerService extends Service {
    public static volatile boolean running;
    public static volatile String address = "";
    public static volatile String roomCode = "";
    public static volatile int playerCount;
    public static volatile String error = "";

    private GameHttpServer server;
    private PowerManager.WakeLock wakeLock;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (running) return START_STICKY;
        try {
            server = new GameHttpServer();
            server.context = getApplicationContext();
            server.start();
            roomCode = server.state.roomCode;
            address = "http://" + localIp() + ":" + GameHttpServer.PORT;
            error = "";
            running = true;
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SpieleServer:server");
            wakeLock.acquire(4 * 60 * 60 * 1000L);
            startForegroundWithNotification();
            new Thread(() -> {
                while (running) {
                    playerCount = server.state.players.size();
                    try { Thread.sleep(1000); } catch (InterruptedException e) { break; }
                }
            }).start();
        } catch (Exception e) {
            error = String.valueOf(e.getMessage());
            running = false;
            stopSelf();
        }
        return START_STICKY;
    }

    private void startForegroundWithNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    "server", "Spiele-Server", NotificationManager.IMPORTANCE_LOW));
        }
        Notification n = new Notification.Builder(this, "server")
                .setContentTitle("🎮 Spiele-Server läuft")
                .setContentText(address + " · Code " + roomCode)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(1, n);
        }
    }

    static String localIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        return "127.0.0.1";
    }

    @Override
    public void onDestroy() {
        running = false;
        if (server != null) server.stop();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
