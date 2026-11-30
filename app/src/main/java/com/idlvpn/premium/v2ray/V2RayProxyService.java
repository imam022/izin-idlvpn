package com.idlvpn.premium.v2ray;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class V2RayProxyService extends Service {

    public static final String ACTION_START = "com.idlvpn.premium.v2ray.START";
    public static final String ACTION_STOP = "com.idlvpn.premium.v2ray.STOP";
    public static final String EXTRA_CONFIG_JSON = "EXTRA_CONFIG_JSON";
    public static final String EXTRA_TARGET_ADDR = "EXTRA_TARGET_ADDR";
    public static final String EXTRA_TARGET_PORT = "EXTRA_TARGET_PORT";

    private static final String NOTIF_CHANNEL_ID = "idl_v2ray_channel";
    private static final int NOTIF_ID = 10808;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_START.equals(action)) {
            String jsonConfig = intent.getStringExtra(EXTRA_CONFIG_JSON);
            String targetAddr = intent.getStringExtra(EXTRA_TARGET_ADDR);
            int targetPort = intent.getIntExtra(EXTRA_TARGET_PORT, 80);

            startForegroundNotification();

            boolean isHy2 = intent.getBooleanExtra("EXTRA_IS_HYSTERIA2", false);
            boolean running = isHy2
                    ? Hysteria2Manager.start(this, jsonConfig)
                    : V2CoreManager.getInstance().startCore(this, jsonConfig, targetAddr, targetPort);
            if (!running) {
                stopSelf();
            }
            return START_STICKY;

        } else if (ACTION_STOP.equals(action)) {
            V2CoreManager.getInstance().stopCore();
            Hysteria2Manager.stop();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        return START_NOT_STICKY;
    }

    private void startForegroundNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    NOTIF_CHANNEL_ID,
                    "IDL V2Ray Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("IDL VPN - V2Ray Core")
                .setContentText("V2Ray Daemon aktif...")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true);

        startForeground(NOTIF_ID, builder.build());
    }

    @Override
    public void onDestroy() {
        V2CoreManager.getInstance().stopCore();
            Hysteria2Manager.stop();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
