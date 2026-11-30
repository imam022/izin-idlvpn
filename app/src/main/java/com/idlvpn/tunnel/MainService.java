package com.idlvpn.tunnel;

import android.annotation.TargetApi;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.preference.PreferenceManager;
import android.util.Log;
import androidx.annotation.RequiresApi;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.idlvpn.premium.MainActivity;
import com.idlvpn.premium.R;
import com.idlvpn.premium.v2ray.V2RayController;
import com.idlvpn.premium.v2ray.V2RayParser;
import com.idlvpn.tunnel.aidl.IUltraSSHServiceInternal;
import com.idlvpn.tunnel.config.Settings;
import com.idlvpn.tunnel.logger.ConnectionStatus;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.DNSTunnelThread;
import com.idlvpn.tunnel.tunnel.TunnelManagerThread;
import com.idlvpn.tunnel.tunnel.TunnelUtils;
import com.idlvpn.tunnel.util.DummyActivity;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;

public class MainService extends Service implements SkStatus.StateListener {
  private static final String TAG = MainService.class.getSimpleName();
  public static final String START_SERVICE = "com.idlvpn.premium:startTunnel";

  private static final int PRIORITY_MIN = -2;
  private static final int PRIORITY_DEFAULT = 0;
  private static final int PRIORITY_MAX = 2;

  private NotificationManager mNotificationManager;
  private static SharedPreferences sp;
  private Handler mHandler;
  private Settings mPrefs;
  private Thread mTunnelThread;
  private TunnelManagerThread mTunnelManager;
  private ConnectivityManager connMgr;
  private DNSTunnelThread mDnsThread;

  // Lock untuk mencegah deep-sleep CPU & radio Wi-Fi tertidur saat layar mati
  private PowerManager.WakeLock mWakeLock;
  private WifiManager.WifiLock mWifiLock;

  // Watchdog Auto Reconnect / Anti-RTO
  private Handler mWatchdogHandler = new Handler();
  private int rtoFailCount = 0;
  private static final int MAX_RTO_COUNT = 3;
  private boolean isWatchdogRunning = false;

  private final IBinder mBinder =
      new IUltraSSHServiceInternal.Stub() {
        @Override
        public void stopVPN() {
          MainService.this.stopTunnel();
        }
      };

  @Override
  public void onCreate() {
    Log.i(TAG, "onCreate");

    super.onCreate();
    sp = new Settings(this).getPrefsPrivate();
    mPrefs = new Settings(this);
    mHandler = new Handler();

    connMgr = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
    mNotificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    Log.i(TAG, "onStartCommand");

    startTunnelBroadcast();

    SkStatus.addStateListener(this);

    if (intent != null && START_SERVICE.equals(intent.getAction())) return START_NOT_STICKY;

    String stateMsg = getString(SkStatus.getLocalizedState(SkStatus.getLastState()));
    showNotification(
        stateMsg, NOTIFICATION_CHANNEL_NEWSTATUS_ID, 0, ConnectionStatus.LEVEL_START, null);

    new Thread(
            new Runnable() {
              @Override
              public void run() {
                startTunnel();
              }
            })
        .start();

    return Service.START_NOT_STICKY;
  }

  public static SharedPreferences getSharedPrefs() {
    return sp;
  }

  /** Helper untuk mengecek apakah SlowDNS harus aktif (baik SSH SlowDNS maupun V2Ray+SlowDNS) */
  private boolean isAnySlowDnsActive(SharedPreferences prefs) {
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);
    boolean isV2RayMode = prefs.getBoolean("IS_V2RAY_MODE", false);
    boolean isV2RaySlowDns = prefs.getBoolean("IS_V2RAY_SLOWDNS", false);
    return (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) || (isV2RayMode && isV2RaySlowDns);
  }

  /** Tunnel */
  public synchronized void startTunnel() {
    SkStatus.updateStateString(SkStatus.SSH_INICIANDO, getString(R.string.starting_service_ssh));

    networkStateChange(this, true);

    SkStatus.logInfo(String.format("Ip Local: %s", getIpPublic()));

    try {
      SharedPreferences prefs = mPrefs.getPrefsPrivate();

      // Jalankan core biner SlowDNS sebelum manager thread (untuk SSH SlowDNS & V2Ray+SlowDNS)
      if (isAnySlowDnsActive(prefs)) {
        mPrefs.setBypass(true);
        if (mDnsThread != null) {
          mDnsThread.interrupt();
          mDnsThread = null;
        }
        mDnsThread = new DNSTunnelThread(this);
        mDnsThread.start();
      }

      mTunnelManager = new TunnelManagerThread(mHandler, this);
      mTunnelManager.setOnStopClienteListener(
          new TunnelManagerThread.OnStopCliente() {
            @Override
            public void onStop() {
              endTunnelService();
            }
          });

      acquireWakeLock();

      mTunnelThread = new Thread(mTunnelManager);
      mTunnelThread.start();

      SkStatus.logInfo("started Tunnel Thread");

    } catch (Exception e) {
      SkStatus.logException(e);
      endTunnelService();
    }
  }

  public synchronized void stopTunnel() {
    releaseWakeLock();
    stopWatchdog();

    SharedPreferences prefs = mPrefs.getPrefsPrivate();
    if (isAnySlowDnsActive(prefs)) {
      mPrefs.setBypass(false);
      if (mDnsThread != null) {
        mDnsThread.interrupt();
        mDnsThread = null;
      }
    }

    if (mTunnelManager != null) {
      mTunnelManager.stopAll();
      networkStateChange(this, true);

      if (mTunnelThread != null) {
        mTunnelThread.interrupt();
        SkStatus.logInfo("stopped Tunnel Thread");
      }
      mTunnelManager = null;
    }
  }

  // --- Manajemen Pengendali WakeLock & WifiLock ---

  private synchronized void acquireWakeLock() {
    SharedPreferences defaultPrefs = PreferenceManager.getDefaultSharedPreferences(this);
    boolean isWakelockEnabled = defaultPrefs.getBoolean(Settings.WAKELOCK_KEY, false);

    if (!isWakelockEnabled) {
      return;
    }

    try {
      if (mWakeLock == null) {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
          mWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG + ":WakeLock");
          mWakeLock.setReferenceCounted(false);
        }
      }
      if (mWakeLock != null && !mWakeLock.isHeld()) {
        mWakeLock.acquire();
        SkStatus.logInfo("[WakeLock] CPU Lock diaktifkan");
      }

      if (mWifiLock == null) {
        WifiManager wm =
            (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm != null) {
          int lockMode = WifiManager.WIFI_MODE_FULL_HIGH_PERF;
          mWifiLock = wm.createWifiLock(lockMode, TAG + ":WifiLock");
          mWifiLock.setReferenceCounted(false);
        }
      }
      if (mWifiLock != null && !mWifiLock.isHeld()) {
        mWifiLock.acquire();
      }
    } catch (Exception e) {
      SkStatus.logWarning("[WakeLock] Gagal acquire lock: " + e.getMessage());
    }
  }

  private synchronized void releaseWakeLock() {
    try {
      if (mWakeLock != null && mWakeLock.isHeld()) {
        mWakeLock.release();
        SkStatus.logInfo("[WakeLock] CPU Lock dilepaskan");
      }
      mWakeLock = null;

      if (mWifiLock != null && mWifiLock.isHeld()) {
        mWifiLock.release();
      }
      mWifiLock = null;
    } catch (Exception ignored) {}
  }

  // --- Watchdog Pemantau Anti-RTO ---

  private final Runnable rtoWatchdogTask =
      new Runnable() {
        @Override
        public void run() {
          if (mTunnelThread == null || !SkStatus.isTunnelActive()) {
            isWatchdogRunning = false;
            return;
          }

          SharedPreferences defaultPrefs =
              PreferenceManager.getDefaultSharedPreferences(MainService.this);
          boolean isAutoReconnectEnabled = defaultPrefs.getBoolean("pref_auto_reconnect", false);

          if (isAutoReconnectEnabled) {
            new Thread(
                    new Runnable() {
                      @Override
                      public void run() {
                        boolean isOnline = pingCheck();
                        if (isOnline) {
                          rtoFailCount = 0;
                        } else {
                          rtoFailCount++;
                          SkStatus.logWarning(
                              "[AutoReconnect] RTO terdeteksi ("
                                  + rtoFailCount
                                  + "/"
                                  + MAX_RTO_COUNT
                                  + ")");
                          if (rtoFailCount >= MAX_RTO_COUNT) {
                            rtoFailCount = 0;
                            triggerSoftReconnect();
                          }
                        }
                      }
                    })
                .start();
          }

          SharedPreferences prefs = mPrefs.getPrefsPrivate();
          // Berikan jeda 15 detik untuk SlowDNS (SSH & V2Ray) agar tidak membebani tunneling kueri
          int interval = isAnySlowDnsActive(prefs) ? 15000 : 10000;
          mWatchdogHandler.postDelayed(rtoWatchdogTask, interval);
        }
      };

  private boolean pingCheck() {
    HttpURLConnection conn = null;
    try {
      SharedPreferences defaultPrefs = PreferenceManager.getDefaultSharedPreferences(this);
      SharedPreferences prefsPrivate = mPrefs.getPrefsPrivate();

      int localPort = 10808;
      try {
        localPort = Integer.parseInt(prefsPrivate.getString(Settings.PORTA_LOCAL_KEY, "10808"));
      } catch (Exception ignored) {}

      String customHost = defaultPrefs.getString(Settings.PINGER, "clients3.google.com").trim();
      if (customHost.isEmpty()) {
        customHost = "clients3.google.com";
      }

      if (!customHost.startsWith("http://") && !customHost.startsWith("https://")) {
        customHost = "http://" + customHost;
      }

      Proxy proxy =
          new Proxy(Proxy.Type.SOCKS, new InetSocketAddress("127.0.0.1", localPort));

      URL url = new URL(customHost);
      conn = (HttpURLConnection) url.openConnection(proxy);

      int timeout = isAnySlowDnsActive(prefsPrivate) ? 10000 : 6000;

      conn.setConnectTimeout(timeout);
      conn.setReadTimeout(timeout);
      conn.setUseCaches(false);
      conn.setInstanceFollowRedirects(true);
      conn.setRequestMethod("GET");

      int code = conn.getResponseCode();
      return (code > 0 && code < 400);

    } catch (Exception e) {
      return false;
    } finally {
      if (conn != null) {
        conn.disconnect();
      }
    }
  }

  private void triggerSoftReconnect() {
    new Thread(
            new Runnable() {
              @Override
              public void run() {
                try {
                  SharedPreferences prefs = mPrefs.getPrefsPrivate();
                  String serverInput = prefs.getString("etServer", "").trim();

                  if (V2RayParser.isV2RayLink(serverInput)) {
                    SkStatus.logInfo("[AutoReconnect] RTO V2Ray terdeteksi, me-restart core V2Ray...");

                    V2RayController.stop(MainService.this);

                    try {
                      Thread.sleep(1200);
                    } catch (InterruptedException ignored) {}

                    int selectedPos = prefs.getInt("LastSelectedServer", 0);
                    com.idlvpn.premium.util.ConfigUtil cfg =
                        new com.idlvpn.premium.util.ConfigUtil(MainService.this);
                    org.json.JSONObject selectedServer =
                        cfg.getServersArray().getJSONObject(selectedPos);

                    boolean restarted =
                        V2RayController.start(MainService.this, serverInput, selectedServer);
                    if (restarted) {
                      SkStatus.logInfo("[AutoReconnect] V2Ray core berhasil dihidupkan ulang");
                    } else {
                      SkStatus.logWarning("[AutoReconnect] Gagal menghidupkan ulang V2Ray");
                    }

                  } else {
                    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);
                    if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
                      SkStatus.logInfo("[AutoReconnect] RTO SlowDNS terdeteksi, menjaga biner dan menyambung ulang SSH...");
                    } else {
                      SkStatus.logInfo("[AutoReconnect] RTO SSH terdeteksi, me-restart tunnel SSH...");
                    }

                    if (mTunnelManager != null) {
                      mTunnelManager.reconnectSSH();
                    }
                  }
                } catch (Exception e) {
                  SkStatus.logWarning("[AutoReconnect] Error restart: " + e.getMessage());
                }
              }
            })
        .start();
  }

  private void startWatchdog() {
    if (!isWatchdogRunning) {
      isWatchdogRunning = true;
      rtoFailCount = 0;
      mWatchdogHandler.postDelayed(rtoWatchdogTask, 8000);
    }
  }

  private void stopWatchdog() {
    isWatchdogRunning = false;
    mWatchdogHandler.removeCallbacks(rtoWatchdogTask);
  }

  protected String getIpPublic() {
    final android.net.NetworkInfo network = connMgr.getActiveNetworkInfo();

    if (network != null && network.isConnectedOrConnecting()) {
      return TunnelUtils.getLocalIpAddress();
    } else {
      return "Indisponivel";
    }
  }

  @Override
  public IBinder onBind(Intent intent) {
    return mBinder;
  }

  @Override
  public void onDestroy() {
    Log.i(TAG, "onDestroy");
    super.onDestroy();

    releaseWakeLock();
    stopTunnel();
    stopTunnelBroadcast();
    SkStatus.removeStateListener(this);
  }

  @Override
  public void onTaskRemoved(Intent rootIntent) {
    Log.d(TAG, "task removed");
    Intent intent = new Intent(this, DummyActivity.class);
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    startActivity(intent);
  }

  @Override
  public void onLowMemory() {
    super.onLowMemory();
    SkStatus.logWarning("Low Memory Warning!");
  }

  public void endTunnelService() {
    mHandler.post(
        new Runnable() {
          @Override
          public void run() {
            releaseWakeLock();
            stopWatchdog();
            stopForeground(true);

            stopSelf();
            SkStatus.removeStateListener(MainService.this);
          }
        });
  }

  /** Notificacao */
  public static final String NOTIFICATION_CHANNEL_BG_ID = "openvpn_bg";
  public static final String NOTIFICATION_CHANNEL_NEWSTATUS_ID = "openvpn_newstat";
  private String type = "Direct Connection";
  private Notification.Builder mNotifyBuilder = null;
  private String lastChannel;

  private void showNotification(
      final String msg, final String channel, long when, ConnectionStatus status, Intent intent) {

    SharedPreferences prefs = mPrefs.getPrefsPrivate();
    int icon = getIconByConnectionStatus(status);
    boolean isV2RayMode = prefs.getBoolean("IS_V2RAY_MODE", false);
    boolean isV2RaySlowDns = prefs.getBoolean("IS_V2RAY_SLOWDNS", false);
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

    if (isV2RayMode && isV2RaySlowDns) {
      type = "V2Ray + SlowDNS";
    } else if (isV2RayMode) {
      type = "V2Ray Core";
    } else if (tunnelType == Settings.bTUNNEL_TYPE_SSH_PROXY) {
      type = "Secure Shell (SSH)";
    } else if (tunnelType == Settings.bTUNNEL_TYPE_SSH_SSL) {
      type = "Secure Shell (SSL)";
    } else if (tunnelType == Settings.bTUNNEL_TYPE_SSL_PAYLOAD) {
      type = "Secure Shell (SSL + SSH)";
    } else if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
      type = "Secure Shell (SlowDNS)";
    } else {
      type = "Direct Connection";
    }

    if (mNotifyBuilder == null) {
      mNotifyBuilder =
          new Notification.Builder(this)
              .setContentTitle(type)
              .setOnlyAlertOnce(true)
              .setOngoing(true);

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
        addVpnActionsToNotification(mNotifyBuilder);
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
        lpNotificationExtras(mNotifyBuilder, Notification.CATEGORY_SERVICE);
    }

    int priority = PRIORITY_DEFAULT;
    if (channel.equals(NOTIFICATION_CHANNEL_BG_ID)) priority = PRIORITY_MIN;

    mNotifyBuilder.setSmallIcon(icon);
    mNotifyBuilder.setContentText(msg);

    if (status == ConnectionStatus.LEVEL_WAITING_FOR_USER_INPUT) {
      PendingIntent pIntent = PendingIntent.getActivity(this, 0, intent, 0);
      mNotifyBuilder.setContentIntent(pIntent);
    } else {
      mNotifyBuilder.setContentIntent(getGraphPendingIntent(this));
    }

    if (when != 0) mNotifyBuilder.setWhen(when);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
      jbNotificationExtras(priority, mNotifyBuilder);
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      mNotifyBuilder.setChannelId(channel);
    }

    String tickerText = msg;
    if (tickerText != null && !tickerText.equals("")) mNotifyBuilder.setTicker(tickerText);

    Notification notification = mNotifyBuilder.build();
    int notificationId = channel.hashCode();

    startForeground(notificationId, notification);
    mNotificationManager.notify(notificationId, notification);

    if (lastChannel != null && !channel.equals(lastChannel)) {
      mNotificationManager.cancel(lastChannel.hashCode());
    }

    lastChannel = channel;
  }

  @TargetApi(Build.VERSION_CODES.LOLLIPOP)
  private void lpNotificationExtras(Notification.Builder nbuilder, String category) {
    nbuilder.setCategory(category);
    nbuilder.setLocalOnly(true);
  }

  @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
  private void jbNotificationExtras(int priority, Notification.Builder nbuilder) {
    try {
      if (priority != 0) {
        Method setpriority = nbuilder.getClass().getMethod("setPriority", int.class);
        setpriority.invoke(nbuilder, priority);

        Method setUsesChronometer =
            nbuilder.getClass().getMethod("setUsesChronometer", boolean.class);
        setUsesChronometer.invoke(nbuilder, true);
      }
    } catch (NoSuchMethodException
        | IllegalArgumentException
        | InvocationTargetException
        | IllegalAccessException e) {
      SkStatus.logException(e);
    }
  }

  @RequiresApi(api = Build.VERSION_CODES.JELLY_BEAN)
  private void addVpnActionsToNotification(Notification.Builder nbuilder) {
    int flags =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_CANCEL_CURRENT
            : PendingIntent.FLAG_CANCEL_CURRENT;
    Intent reconnectVPN = new Intent(this, MainReceiver.class);
    reconnectVPN.setAction(MainReceiver.ACTION_SERVICE_RESTART);
    PendingIntent reconnectPendingIntent = PendingIntent.getBroadcast(this, 0, reconnectVPN, flags);

    nbuilder.addAction(
        R.drawable.ic_autorenew, getString(R.string.reconnect), reconnectPendingIntent);

    Intent disconnectVPN = new Intent(this, MainReceiver.class);
    disconnectVPN.setAction(MainReceiver.ACTION_SERVICE_STOP);
    PendingIntent disconnectPendingIntent =
        PendingIntent.getBroadcast(this, 0, disconnectVPN, flags);

    nbuilder.addAction(R.drawable.ic_power, getString(R.string.stop), disconnectPendingIntent);
  }

  private int getIconByConnectionStatus(ConnectionStatus level) {
    switch (level) {
      case LEVEL_CONNECTED:
        return R.drawable.ic_shield_connected;
      case LEVEL_AUTH_FAILED:
      case LEVEL_NONETWORK:
      case LEVEL_NOTCONNECTED:
      case LEVEL_CONNECTING_NO_SERVER_REPLY_YET:
      case LEVEL_CONNECTING_SERVER_REPLIED:
      case UNKNOWN_LEVEL:
      default:
        return R.drawable.ic_shield_disconnected;
    }
  }

  public static PendingIntent getGraphPendingIntent(Context context) {
    int flags =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_IMMUTABLE | 0 : 0;
    Intent intent = new Intent();
    intent.setComponent(new ComponentName(context, MainActivity.class));
    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);

    return PendingIntent.getActivity(context, 0, intent, flags);
  }

  /** SkStatus.StateListener */
  @Override
  public void updateState(
      String state, String msg, int resid, ConnectionStatus level, Intent intent) {

    if (mTunnelThread == null) return;

    String channel = NOTIFICATION_CHANNEL_BG_ID;
    if (level.equals(ConnectionStatus.LEVEL_CONNECTED)) {
      startWatchdog();
    } else if (level.equals(ConnectionStatus.LEVEL_NOTCONNECTED)
        || level.equals(ConnectionStatus.UNKNOWN_LEVEL)
        || level.equals(ConnectionStatus.LEVEL_NONETWORK)
        || level.equals(ConnectionStatus.LEVEL_AUTH_FAILED)) {
      stopWatchdog();
    }

    String stateMsg = getString(SkStatus.getLocalizedState(SkStatus.getLastState()));
    showNotification(stateMsg, channel, 0, level, null);
  }

  /** Tunnel Broadcast */
  private ConnectivityManager.NetworkCallback networkCallback =
      new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(Network net) {
          SkStatus.logDebug("Rede disponivel");
        }

        @Override
        public void onLost(Network net) {
          SkStatus.logDebug("Rede perdida");
        }

        @Override
        public void onUnavailable() {
          SkStatus.logDebug("Rede indisponivel");
        }
      };

  public static final String
      TUNNEL_SSH_RESTART_SERVICE = MainService.class.getName() + "::restartservicebroadcast",
      TUNNEL_SSH_STOP_SERVICE = MainService.class.getName() + "::stopservicebroadcast";

  private void startTunnelBroadcast() {
    if (Build.VERSION.SDK_INT >= 24) {
      connMgr.registerDefaultNetworkCallback(networkCallback);
    }

    IntentFilter broadcastFilter = new IntentFilter();
    broadcastFilter.addAction(TUNNEL_SSH_STOP_SERVICE);
    broadcastFilter.addAction(TUNNEL_SSH_RESTART_SERVICE);

    LocalBroadcastManager.getInstance(this)
        .registerReceiver(mTunnelSSHBroadcastReceiver, broadcastFilter);
  }

  private void stopTunnelBroadcast() {
    LocalBroadcastManager.getInstance(this).unregisterReceiver(mTunnelSSHBroadcastReceiver);

    if (Build.VERSION.SDK_INT >= 24) connMgr.unregisterNetworkCallback(networkCallback);
  }

  private BroadcastReceiver mTunnelSSHBroadcastReceiver =
      new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
          final String action = intent.getAction();

          if (action == null) {
            return;
          }

          if (action.equals(TUNNEL_SSH_RESTART_SERVICE)) {
            new Thread(
                    new Runnable() {
                      @Override
                      public void run() {
                        if (mTunnelManager != null) {
                          mTunnelManager.reconnectSSH();
                        }
                      }
                    })
                .start();
          } else if (action.equals(TUNNEL_SSH_STOP_SERVICE)) {
            endTunnelService();
          }
        }
      };

  private static String lastStateMsg;

  protected void networkStateChange(Context context, boolean showStatusRepetido) {
    String netstatestring;

    try {
      NetworkInfo networkInfo = connMgr.getActiveNetworkInfo();

      if (networkInfo == null) {
        netstatestring = "not connected";
      } else {
        String subtype = networkInfo.getSubtypeName();
        if (subtype == null) subtype = "";
        String extrainfo = networkInfo.getExtraInfo();
        if (extrainfo == null) extrainfo = "";

        netstatestring =
            String.format(
                "%2$s %4$s to %1$s %3$s",
                networkInfo.getTypeName(), networkInfo.getDetailedState(), extrainfo, subtype);
      }

    } catch (Exception e) {
      netstatestring = e.getMessage();
    }

    if (showStatusRepetido || !netstatestring.equals(lastStateMsg))
      SkStatus.logInfo(netstatestring);

    lastStateMsg = netstatestring;
  }
}
