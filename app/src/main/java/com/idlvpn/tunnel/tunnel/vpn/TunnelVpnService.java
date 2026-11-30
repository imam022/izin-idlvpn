package com.idlvpn.tunnel.tunnel.vpn;

/*
 * Copyright (c) 2016, Psiphon Inc.
 * All rights reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

import android.annotation.TargetApi;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.TrafficStats;
import android.net.VpnService;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.idlvpn.premium.MainActivity;
import com.idlvpn.premium.R;
import com.idlvpn.tunnel.StatisticGraphData;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.TunnelManagerHelper;

@TargetApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
public class TunnelVpnService extends VpnService {

  private static final String LOG_TAG = "TunnelVpnService";
  public static final String TUNNEL_VPN_DISCONNECT_BROADCAST =
      "tunnelVpnDisconnectBroadcast";
  public static final String TUNNEL_VPN_START_BROADCAST =
      "tunnelVpnStartBroadcast";
  public static final String TUNNEL_VPN_START_SUCCESS_EXTRA =
      "tunnelVpnStartSuccessExtra";

  private static final String NOTIF_CHANNEL_ID = "idlvpn_service_channel";
  private static final int NOTIF_ID = 2026;
  public static final String ACTION_DISCONNECT_VPN = "com.idlvpn.tunnel.ACTION_DISCONNECT_VPN";

  private TunnelVpnManager m_tunnelManager = new TunnelVpnManager(this);

  // Monitor Trafik Speed Meter
  private Thread trafficMonitorThread;
  private volatile boolean isMonitoringTraffic = false;

  public class LocalBinder extends Binder {
    public TunnelVpnService getService() {
      return TunnelVpnService.this;
    }
  }

  private final IBinder m_binder = new LocalBinder();

  @Override
  public IBinder onBind(Intent intent) {
    String action = intent.getAction();
    if (action != null && action.equals(SERVICE_INTERFACE)) {
      return super.onBind(intent);
    }
    return m_binder;
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    Log.d(LOG_TAG, "on start");

    if (intent != null && ACTION_DISCONNECT_VPN.equals(intent.getAction())) {
      TunnelManagerHelper.stopSocksHttp(this);
      return START_NOT_STICKY;
    }

    showVpnNotification();
    startTrafficStatsMonitor();
    return m_tunnelManager.onStartCommand(intent, flags, startId);
  }

  @Override
  public void onCreate() {
    super.onCreate();
    Log.d(LOG_TAG, "on create");
    TunnelState.getTunnelState().setTunnelManager(m_tunnelManager);
  }

  @Override
  public void onDestroy() {
    Log.d(LOG_TAG, "on destroy");
    stopTrafficStatsMonitor();
    stopForeground(true);
    TunnelState.getTunnelState().setTunnelManager(null);
    m_tunnelManager.onDestroy();
    super.onDestroy();
  }

  @Override
  public void onRevoke() {
    SkStatus.logInfo("<strong>VPN service revoked</strong>");
    broadcastVpnDisconnect();
    stopSelf();
  }

  public VpnService.Builder newBuilder() {
    VpnService.Builder builder = new VpnService.Builder();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      try {
        builder.addDisallowedApplication(getPackageName());
      } catch (Exception e) {
        Log.w(LOG_TAG, "Gagal mengecualikan paket aplikasi dari VPN: " + e.getMessage());
      }
    }
    return builder;
  }

  public void broadcastVpnDisconnect() {
    dispatchBroadcast(new Intent(TUNNEL_VPN_DISCONNECT_BROADCAST));
  }

  public void broadcastVpnStart(boolean success) {
    Intent vpnStart = new Intent(TUNNEL_VPN_START_BROADCAST);
    vpnStart.putExtra(TUNNEL_VPN_START_SUCCESS_EXTRA, success);
    dispatchBroadcast(vpnStart);

    if (success) {
      showVpnNotification();
    }
  }

  private void dispatchBroadcast(final Intent broadcast) {
    LocalBroadcastManager.getInstance(TunnelVpnService.this)
        .sendBroadcast(broadcast);
  }

  // ========================================================
  // NOTIFIKASI FOREGROUND & TOMBOL APN SETTING
  // ========================================================

  private void showVpnNotification() {
    createNotificationChannel();

    // 1. PendingIntent untuk membuka halaman utama aplikasi saat notifikasi ditekan
    Intent openAppIntent = new Intent(this, MainActivity.class);
    openAppIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    int pFlags = PendingIntent.FLAG_UPDATE_CURRENT;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      pFlags |= PendingIntent.FLAG_IMMUTABLE;
    }
    PendingIntent contentPendingIntent = PendingIntent.getActivity(this, 0, openAppIntent, pFlags);

    // 2. PendingIntent khusus membuka APN Setting dari SIM yang aktif datanya
    PendingIntent apnPendingIntent = getApnSettingsPendingIntent(this);

    // 3. PendingIntent untuk tombol Disconnect langsung dari bar notifikasi
    Intent disconnectIntent = new Intent(this, TunnelVpnService.class);
    disconnectIntent.setAction(ACTION_DISCONNECT_VPN);
    PendingIntent disconnectPendingIntent = PendingIntent.getService(this, 1, disconnectIntent, pFlags);

    NotificationCompat.Builder builder =
        new NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.drawable.idl_launcher)
            .setContentTitle(getString(R.string.app_name) + " Active")
            .setContentText("Layanan VPN sedang berjalan")
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_cloud, "APN SETTING", apnPendingIntent)
            .addAction(R.drawable.ic_cloud_off, "DISCONNECT", disconnectPendingIntent);

    startForeground(NOTIF_ID, builder.build());
  }

  private void createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) {
        NotificationChannel channel = nm.getNotificationChannel(NOTIF_CHANNEL_ID);
        if (channel == null) {
          channel = new NotificationChannel(
              NOTIF_CHANNEL_ID,
              "VPN Status Service",
              NotificationManager.IMPORTANCE_LOW
          );
          channel.setDescription("Notifikasi status koneksi VPN IDLVPN");
          channel.setShowBadge(false);
          nm.createNotificationChannel(channel);
        }
      }
    }
  }

  /**
   * Mengambil Subscription ID dari SIM data yang aktif lalu membuka pengaturan APN langsung
   */
  private PendingIntent getApnSettingsPendingIntent(Context context) {
    Intent apnIntent = new Intent(Settings.ACTION_APN_SETTINGS);
    apnIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      try {
        int defaultDataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
        if (defaultDataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
          apnIntent.putExtra("sub_id", defaultDataSubId);
          apnIntent.putExtra("subscription", defaultDataSubId);
        }
      } catch (Exception ignored) {}
    }

    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      flags |= PendingIntent.FLAG_IMMUTABLE;
    }

    return PendingIntent.getActivity(context, 101, apnIntent, flags);
  }

  // ========================================================
  // MONITOR SPEED METER
  // ========================================================

  private void startTrafficStatsMonitor() {
    if (isMonitoringTraffic) return;
    isMonitoringTraffic = true;

    StatisticGraphData.DataTransferStats stats =
        StatisticGraphData.getStatisticData().getDataTransferStats();
    stats.startSession();
    stats.startConnected();

    trafficMonitorThread =
        new Thread(
            new Runnable() {
              @Override
              public void run() {
                int uid = getApplicationInfo().uid;
                long lastTx = TrafficStats.getUidTxBytes(uid);
                long lastRx = TrafficStats.getUidRxBytes(uid);

                if (lastTx == TrafficStats.UNSUPPORTED) lastTx = TrafficStats.getTotalTxBytes();
                if (lastRx == TrafficStats.UNSUPPORTED) lastRx = TrafficStats.getTotalRxBytes();

                while (isMonitoringTraffic) {
                  try {
                    Thread.sleep(1000);
                  } catch (InterruptedException e) {
                    break;
                  }

                  long currentTx = TrafficStats.getUidTxBytes(uid);
                  long currentRx = TrafficStats.getUidRxBytes(uid);

                  if (currentTx == TrafficStats.UNSUPPORTED)
                    currentTx = TrafficStats.getTotalTxBytes();
                  if (currentRx == TrafficStats.UNSUPPORTED)
                    currentRx = TrafficStats.getTotalRxBytes();

                  long deltaTx = currentTx - lastTx;
                  long deltaRx = currentRx - lastRx;

                  if (deltaTx > 0) {
                    stats.addBytesSent(deltaTx);
                    lastTx = currentTx;
                  }
                  if (deltaRx > 0) {
                    stats.addBytesReceived(deltaRx);
                    lastRx = currentRx;
                  }
                }
              }
            });
    trafficMonitorThread.start();
  }

  private void stopTrafficStatsMonitor() {
    isMonitoringTraffic = false;
    if (trafficMonitorThread != null) {
      trafficMonitorThread.interrupt();
      trafficMonitorThread = null;
    }
    StatisticGraphData.getStatisticData().getDataTransferStats().stop();
  }
}
