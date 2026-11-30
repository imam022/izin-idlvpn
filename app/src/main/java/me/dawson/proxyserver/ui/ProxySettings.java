/*WifiShare By JotchuaStudiosOfficial*/
package me.dawson.proxyserver.ui;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.text.Html;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.CompoundButton.OnCheckedChangeListener;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.idlvpn.premium.R;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.TunnelUtils;
import me.dawson.proxyserver.core.ProxyServer;

public class ProxySettings extends AppCompatActivity
    implements ServiceConnection, OnCheckedChangeListener {
  public static final String TAG = "ProxySettings";

  protected static final String KEY_PREFS = "proxy_pref";
  protected static final String KEY_ENABALE = "proxy_enable";
  private static final int NOTIFICATION_ID = 20140701;
  private IProxyControl proxyControl = null;
  private TextView tvInfo;
  private TextView ipproxy;
  private MaterialSwitch cbEnable;
  private Button restart, wifiTetherButton;
  private TextView OnOffText;

  @SuppressLint({"SetTextI18n", "SourceLockedOrientationActivity", "MissingPermission"})
  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.proxy_settings);

    tvInfo = (TextView) findViewById(R.id.tv_info);
    ipproxy = (TextView) findViewById(R.id.ipproxy);
    String localIp = getHotspotIp();
    int currentPort = ProxyServer.getInstance().getPort();
    ipproxy.setText(localIp + ":" + currentPort);
    ipproxy.setTextIsSelectable(true);

    ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
    if (clipboard != null) {
      clipboard.setPrimaryClip(ClipData.newPlainText("Hotspot Proxy", ipproxy.getText()));
    }

    cbEnable = (MaterialSwitch) findViewById(R.id.cb_enable);
    cbEnable.setOnCheckedChangeListener(this);
    OnOffText = findViewById(R.id.onofftext);

    Intent intent = new Intent(this, ProxyService.class);
    startService(intent);
    bindService(intent, this, Context.BIND_AUTO_CREATE);

    wifiTetherButton = (Button) findViewById(R.id.WiFiTetherButton);
    wifiTetherButton.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            launchHotspotSettings();
          }
        });

    restart = (Button) findViewById(R.id.restart);
    restart.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            restartapp();
          }
        });
  }

  private String getHotspotIp() {
    String ip = TunnelUtils.getLocalIpAddress();
    if (ip == null || ip.trim().isEmpty() || "0.0.0.0".equals(ip) || "127.0.0.1".equals(ip)) {
      return "192.168.43.1";
    }
    return ip.trim();
  }

  @Override
  public void onServiceConnected(ComponentName cn, IBinder binder) {
    proxyControl = (IProxyControl) binder;
    if (proxyControl != null) {
      updateProxy();
    }
  }

  @Override
  public void onServiceDisconnected(ComponentName cn) {
    proxyControl = null;
  }

  @Override
  protected void onDestroy() {
    unbindService(this);
    super.onDestroy();
  }

  @Override
  public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
    SharedPreferences sp = getSharedPreferences(KEY_PREFS, MODE_PRIVATE);
    sp.edit().putBoolean(KEY_ENABALE, isChecked).commit();
    updateProxy();
  }

  public void restartapp() {
    Intent intent = new Intent(this, ProxySettings.class);
    int i = 123456;
    PendingIntent pendingIntent =
        PendingIntent.getActivity(this, i, intent, PendingIntent.FLAG_IMMUTABLE);
    AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
    alarmManager.set(AlarmManager.RTC, System.currentTimeMillis() + ((long) 4000), pendingIntent);
    System.runFinalizersOnExit(true);
    System.exit(0);
  }

  private void launchHotspotSettings() {
    Intent tetherSettings = new Intent();
    tetherSettings.setClassName("com.android.settings", "com.android.settings.TetherSettings");
    startActivity(tetherSettings);
  }

  private void updateProxy() {
    if (proxyControl == null) {
      return;
    }

    boolean isRunning = false;
    try {
      isRunning = proxyControl.isRunning();
    } catch (RemoteException e) {
      e.printStackTrace();
    }

    boolean shouldRun =
        getSharedPreferences(KEY_PREFS, MODE_PRIVATE).getBoolean(KEY_ENABALE, false);
    if (shouldRun && !isRunning) {
      startProxy();
    } else if (!shouldRun && isRunning) {
      stopProxy();
    }

    try {
      isRunning = proxyControl.isRunning();
    } catch (RemoteException e) {
      e.printStackTrace();
    }

    int activePort = ProxyServer.getInstance().getPort();
    String hotspotIp = getHotspotIp();
    if (ipproxy != null) {
      ipproxy.setText(hotspotIp + ":" + activePort);
    }

    if (isRunning) {
      tvInfo.setText("Proxy Aktif — Isi Proxy HP Client: " + hotspotIp + " Port: " + activePort);
      OnOffText.setText(Html.fromHtml("<font color='#31A952'>Hotspot ON (" + activePort + ")</font>"));
      cbEnable.setChecked(true);
    } else {
      tvInfo.setText(R.string.proxy_off);
      OnOffText.setText(Html.fromHtml("<font color='#C61C19'>Hotspot OFF</font>"));
      cbEnable.setChecked(false);
    }
  }

  private void startProxy() {
    boolean started = false;
    try {
      started = proxyControl.start();
    } catch (RemoteException e) {
      e.printStackTrace();
    }

    if (!started) {
      return;
    }

    int activePort = ProxyServer.getInstance().getPort();
    String hotspotIp = getHotspotIp();
    if (ipproxy != null) {
      ipproxy.setText(hotspotIp + ":" + activePort);
    }

    ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
    if (clipboard != null) {
      clipboard.setPrimaryClip(ClipData.newPlainText("Hotspot Proxy", hotspotIp + ":" + activePort));
    }

    SkStatus.logInfo(
        "Hotspot proxy aktif: "
            + "<font color='#00E5FF'><b>"
            + hotspotIp
            + ":"
            + activePort
            + "</b></font>");

    NotificationManager notificationManager =
        (NotificationManager) this.getSystemService(Context.NOTIFICATION_SERVICE);
    Notification.Builder notification = new Notification.Builder(this);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      notification.setChannelId(this.getPackageName() + ".mdevz");
      createNotification(notificationManager, this.getPackageName() + ".mdevz");
    }

    notification
        .setContentTitle("Hotspot Proxy (" + activePort + ")")
        .setContentText("Host: " + hotspotIp + " • Port: " + activePort)
        .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.drawable.ic_airplane_takeoff))
        .setDefaults(Notification.DEFAULT_ALL)
        .setPriority(Notification.PRIORITY_HIGH)
        .setShowWhen(true)
        .setSmallIcon(R.drawable.ic_router_wireless);
    notificationManager.notify(4130, notification.getNotification());
  }

  private void createNotification(NotificationManager notificationManager, String id) {
    NotificationChannel mNotif = null;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      mNotif = new NotificationChannel(id, "Developer", NotificationManager.IMPORTANCE_HIGH);
      mNotif.setShowBadge(true);
      notificationManager.createNotificationChannel(mNotif);
    }
  }

  private void stopProxy() {
    boolean stopped = false;

    try {
      SkStatus.logWarning("<font color='#6750A4'>Hotspot Proxy has been turned off</font>");
      stopped = proxyControl.stop();
    } catch (RemoteException e) {
      e.printStackTrace();
    }

    if (!stopped) {
      return;
    }

    tvInfo.setText(R.string.proxy_off);
    NotificationManager manager =
        (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    manager.cancel(NOTIFICATION_ID);
    Toast.makeText(this, getResources().getString(R.string.proxy_off), Toast.LENGTH_SHORT).show();
  }
}
