package com.idlvpn.premium;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.VpnService;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Handler;
import android.os.PersistableBundle;
import android.os.Vibrator;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.widget.CheckBox;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import java.util.Objects;
import android.telephony.TelephonyManager;
import android.text.Editable;
import android.text.Html;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatRadioButton;
import androidx.appcompat.widget.Toolbar;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import cn.pedant.SweetAlert.SweetAlertDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.idlvpn.premium.BuildConfig;
import com.idlvpn.premium.MainActivity;
import com.idlvpn.premium.R;
import com.idlvpn.premium.activities.BaseActivity;
import com.idlvpn.premium.activities.ConfigGeralActivity;
import com.idlvpn.premium.adapter.LogsAdapter;
import com.idlvpn.premium.adapter.SpinnerAdapter;
import com.idlvpn.premium.util.AESCrypt;
import com.idlvpn.premium.util.ConfigUpdate;
import com.idlvpn.premium.util.ConfigUtil;
import com.idlvpn.premium.util.CustomConfigDialog;
import com.idlvpn.premium.util.CustomConfigManager;
import com.idlvpn.premium.util.Utils;
import com.idlvpn.tunnel.StatisticGraphData;
import com.idlvpn.tunnel.StatisticGraphData.DataTransferStats;
import com.idlvpn.tunnel.config.ConfigParser;
import com.idlvpn.tunnel.config.ExceptionHandler;
import com.idlvpn.tunnel.config.Settings;
import com.idlvpn.tunnel.logger.ConnectionStatus;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.TunnelManagerHelper;
import com.idlvpn.tunnel.tunnel.TunnelUtils;
import com.idlvpn.tunnel.util.Ae;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URL;
import java.security.GeneralSecurityException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;
import me.dawson.proxyserver.ui.ProxySettings;
import org.json.JSONException;
import org.json.JSONObject;
import smartdevelop.ir.eram.showcaseviewlib.GuideView;
import smartdevelop.ir.eram.showcaseviewlib.config.Gravity;
import android.widget.CompoundButton;

// Import modul V2Ray IDL VPN
import com.idlvpn.premium.v2ray.V2RayController;
import com.idlvpn.premium.v2ray.V2RayParser;

public class MainActivity extends AppCompatActivity
    implements View.OnClickListener,
        SkStatus.StateListener,
        CompoundButton.OnCheckedChangeListener {

  public static final String app_name =
      new Object() {
        int MDevz;

        public String toString() {
          byte[] buf = new byte[7];
          MDevz = -2981896;
          buf[0] = (byte) (MDevz >>> 14);
          MDevz = 137;
          buf[1] = (byte) (MDevz >>> 1);
          MDevz = -2932854;
          buf[2] = (byte) (MDevz >>> 14);
          MDevz = 2074;
          buf[3] = (byte) (MDevz >>> 6);
          MDevz = -22151232;
          buf[4] = (byte) (MDevz >>> 17);
          MDevz = -89649;
          buf[5] = (byte) (MDevz >>> 9);
          MDevz = -11599948;
          buf[6] = (byte) (MDevz >>> 16);
          return new String(buf);
        }
      }.toString();

  public static final String pckg =
      new Object() {
        int MDevz;

        public String toString() {
          byte[] buf = new byte[18];
          MDevz = -1250;
          buf[0] = (byte) (MDevz >>> 3);
          MDevz = -289;
          buf[1] = (byte) (MDevz >>> 1);
          MDevz = -1171;
          buf[2] = (byte) (MDevz >>> 3);
          MDevz = 3014718;
          buf[3] = (byte) (MDevz >>> 16);
          MDevz = -9641;
          buf[4] = (byte) (MDevz >>> 6);
          MDevz = 400;
          buf[5] = (byte) (MDevz >>> 2);
          MDevz = -38535278;
          buf[6] = (byte) (MDevz >>> 18);
          MDevz = 1996488688;
          buf[7] = (byte) (MDevz >>> 24);
          MDevz = -9371674;
          buf[8] = (byte) (MDevz >>> 16);
          MDevz = -608174128;
          buf[9] = (byte) (MDevz >>> 22);
          MDevz = -838;
          buf[10] = (byte) (MDevz >>> 2);
          MDevz = 469762073;
          buf[11] = (byte) (MDevz >>> 22);
          MDevz = -18481221;
          buf[12] = (byte) (MDevz >>> 17);
          MDevz = 12998;
          buf[13] = (byte) (MDevz >>> 7);
          MDevz = -4784157;
          buf[14] = (byte) (MDevz >>> 15);
          MDevz = 53782;
          buf[15] = (byte) (MDevz >>> 9);
          MDevz = 1917012;
          buf[16] = (byte) (MDevz >>> 14);
          MDevz = 27905;
          buf[17] = (byte) (MDevz >>> 8);
          return new String(buf);
        }
      }.toString();

  private boolean isConnected = true;
  private CoordinatorLayout coordinatorLayout;

  public static String your_link = "https://bitbin.it/ofUoV4cG/raw/";

  public static final String GITHUB_INFO_URL = "https://raw.githubusercontent.com/imam022/Confiq/refs/heads/main/info.txt";
  private static final String PREF_SAVED_GITHUB_INFO = "saved_github_info_key";
  private static final String DEFAULT_INFO_TEXT = "Info/SSH Gratis Akan Tampil Disini";

  private TextView tvGithubInfo;
  private TextView tvInfoCounter;
  private ImageView btnPrevInfo;
  private ImageView btnNextInfo;
  private ImageView btnCopyInfo;

  private final List<String> infoList = new ArrayList<>();
  private int currentInfoIndex = 0;

  private ImageView Owner;
  private ImageView WhatsApp;
  private ImageView Telegram;
  private boolean mShown, mShown2;
  public String versionName;

  private TextInputEditText EditServer;
  private TextInputEditText inputPwServer;
  private TextInputEditText inputPwUser;
  private TextInputEditText inputPwPass;

  private View view6;
  private View view5;
  private View view4;
  private View view2;
  private View view1;
  private ImageView MDevz;
  public String ip, state, country;
  JSONObject jsonObject;
  String s;

  private GuideView mGuideView;
  public static int PICK_FILE = 1;
  public static final int PICK_IDL_FILE = 2;
  private static final String DNS_BIN = "libdns";
  private Process dnsProcess;
  private File filedns;
  private static final String UPDATE_VIEWS = "MainUpdate";
  private Settings mConfig;
  private Toolbar toolbar_main;
  private Handler mHandler;
  private Button starterButton;
  private ImageView inputPwShowPass;
  private DrawerLayout drawerLayout;
  private ConfigUtil config;
  private CustomConfigManager customConfigManager;
  private TextView btnEditCustomConfig;
  private TextView status;
  private Spinner serverSpinner;
  private SpinnerAdapter serverAdapter;
  private ArrayList<JSONObject> serverList;
  private SweetAlertDialog nops;
  private SweetAlertDialog progressDialog;
  private BottomSheetBehavior<View> bottomSheetBehavior;
  private SharedPreferences sp;
  private static final int START_VPN_PROFILE = 2002;
  private TextView bytesIn;
  private TextView bytesOut;
  private TextView SaputraTechOperator;

  private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 100;
  private static final String PERMISSION_GRANTED_KEY = "notification_permission_granted";

  private CheckBox CBAutoPing;
  private CheckBox CBADNS;
  private CheckBox CBUDPGW;
  private CheckBox CBSPEEEMETER;
  private CheckBox CBWAKELOCK;
  private CheckBox CBDATACOMPRESS;
  private CheckBox CBAutoReconnect;
  private CheckBox CBBlockAds;

  private void openlogs() {
    if (!(((String) getPackageManager().getApplicationLabel(getApplicationInfo()))
            .equals(MainActivity.app_name)
        && getPackageName().equals(MainActivity.pckg))) {
      AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.HiroDialog);
      builder.setView(getLayoutInflater().inflate(R.layout.layout_spinner_row, null));
      builder.setCancelable(false);
      builder.setPositiveButton(
          "Exit",
          new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface p1, int p2) {
              if (android.os.Build.VERSION.SDK_INT >= 21) {
                finishAndRemoveTask();
              } else {
                android.os.Process.killProcess(android.os.Process.myPid());
              }
              System.exit(0);
            }
          });
      builder.show();
    }
  }

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    SharedPreferences defaultPrefs = PreferenceManager.getDefaultSharedPreferences(this);
    boolean isTransparent = defaultPrefs.getBoolean("pref_transparent_theme", true);
    if (isTransparent) {
      setTheme(R.style.AppTheme_Transparent);
    } else {
      setTheme(R.style.AppTheme);
    }

    super.onCreate(savedInstanceState);
    Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));

    mHandler = new Handler();
    mConfig = new Settings(this);
    customConfigManager = new CustomConfigManager(this);

    doLayout();
    initBytesInAndOut();
    doUpdateLayout();

    SharedPreferences prefs = getSharedPreferences(MainApp.PREFS_GERAL, Context.MODE_PRIVATE);
    boolean showFirstTime = prefs.getBoolean("connect_first_time", true);
    if (!prefs.contains(PERMISSION_GRANTED_KEY)) {
      checkAndRequestNotificationPermission();
    } else {
      boolean isGranted = prefs.getBoolean(PERMISSION_GRANTED_KEY, false);
      if (isGranted) {
        sendWelcomeNotification();
      }
    }

    if (showFirstTime) {
      SharedPreferences.Editor pEdit = prefs.edit();
      pEdit.putBoolean("connect_first_time", false);
      pEdit.apply();
      Settings.setDefaultConfig(this);
    }

    applyTransparencyIfEnabled();
    handleIncomingIdlIntent(getIntent());
    com.idlvpn.premium.util.AppUpdater.checkUpdate(this, false);
    mHandler.post(
        new Runnable() {
          @Override
          public void run() {
            openlogs();
            Ae.CharlieProtect();
          }
        });
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    handleIncomingIdlIntent(intent);
  }

  private void handleIncomingIdlIntent(Intent intent) {
    if (intent == null) return;
    Uri dataUri = intent.getData();
    if (dataUri != null && Intent.ACTION_VIEW.equals(intent.getAction())) {
      importIdlFromUri(dataUri);
    }
  }

  private void importIdlFromUri(Uri uri) {
    try {
      String importedName = customConfigManager.importFromUri(uri);
      loadServer();
      int customPos = serverList.size() - 1;
      if (customPos >= 0 && serverSpinner != null) {
        serverSpinner.setSelection(customPos);
        mConfig.getPrefsPrivate().edit().putInt("LastSelectedServer", customPos).apply();
      }
      applyCustomPresetAccountIfNeeded();
      loadServerData();
      updateCustomEditButtonVisibility();
      Toast.makeText(this, "Berhasil import config: " + importedName, Toast.LENGTH_LONG).show();
    } catch (Exception e) {
      Toast.makeText(this, "Gagal import .idl: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private void applyCustomPresetAccountIfNeeded() {
    if (customConfigManager == null || !customConfigManager.hasCustomConfig()) return;
    String presetAcc = customConfigManager.getPresetAccount();
    if (EditServer != null) {
      if (customConfigManager.isLockAccount() && !presetAcc.isEmpty()) {
        EditServer.setText("******** [AKUN TERKUNCI DALAM .IDL] ********");
        EditServer.setEnabled(false);
      } else {
        EditServer.setEnabled(!SkStatus.isTunnelActive());
        if (!presetAcc.isEmpty()) {
          EditServer.setText(presetAcc);
        }
      }
    }
  }

  private boolean isCustomServerSelected() {
    if (serverSpinner == null || serverList == null || serverList.isEmpty()) return false;
    int pos = serverSpinner.getSelectedItemPosition();
    return pos >= 0 && pos < serverList.size() && serverList.get(pos).optBoolean("isCustomUser", false);
  }

  private void updateCustomEditButtonVisibility() {
    if (btnEditCustomConfig == null) return;
    if (isCustomServerSelected()) {
      btnEditCustomConfig.setVisibility(View.VISIBLE);
    } else {
      btnEditCustomConfig.setVisibility(View.GONE);
      if (EditServer != null && !SkStatus.isTunnelActive()) {
        EditServer.setEnabled(true);
        String currentText = EditServer.getText() != null ? EditServer.getText().toString() : "";
        if (currentText.contains("[AKUN TERKUNCI DALAM .IDL]")) {
          EditServer.setText("");
        }
      }
    }
  }

  private void openCustomConfigEditor() {
    if (SkStatus.isTunnelActive()) {
      Toast.makeText(this, "Hentikan koneksi VPN terlebih dahulu untuk mengedit config!", Toast.LENGTH_SHORT).show();
      return;
    }
    CustomConfigDialog.show(
        this,
        new CustomConfigDialog.OnCustomConfigSavedListener() {
          @Override
          public void onCustomConfigSaved(String importedAccount) {
            loadServer();
            int customPos = serverList.size() - 1;
            if (customPos >= 0 && serverSpinner != null) {
              serverSpinner.setSelection(customPos);
              mConfig.getPrefsPrivate().edit().putInt("LastSelectedServer", customPos).apply();
            }
            applyCustomPresetAccountIfNeeded();
            loadServerData();
            updateCustomEditButtonVisibility();
          }

          @Override
          public void onRequestImportIdlFile() {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            startActivityForResult(intent, PICK_IDL_FILE);
          }
        });
  }

  void initBytesInAndOut() {
    bytesIn = (TextView) findViewById(R.id.bytes_in);
    bytesOut = (TextView) findViewById(R.id.bytes_out);
    StatisticGraphData.getStatisticData().setDisplayDataTransferStats(true);
  }

  private void updateHeaderCallback() {
    DataTransferStats dataTransferStats =
        StatisticGraphData.getStatisticData().getDataTransferStats();
    bytesIn.setText(Utils.byteCountToDisplaySize(dataTransferStats.getTotalBytesReceived(), false));
    bytesOut.setText(Utils.byteCountToDisplaySize(dataTransferStats.getTotalBytesSent(), false));
  }

  private void doLayout() {
    setContentView(R.layout.activity_main_drawer);
    final SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(this);
    toolbar_main = (Toolbar) findViewById(R.id.toolbar_main);

    setSupportActionBar(toolbar_main);

    drawerLayout = (DrawerLayout) findViewById(R.id.drawerLayout);
    NavigationView navigationView = (NavigationView) findViewById(R.id.shitstuff);

    navigationView.setNavigationItemSelectedListener(
        new NavigationView.OnNavigationItemSelectedListener() {
          @Override
          public boolean onNavigationItemSelected(MenuItem menuItem) {
            switch (menuItem.getItemId()) {
              case R.id.notif:
                drawerLayout.closeDrawers();
                Changelogs();
                return true;

              case R.id.item1:
                drawerLayout.closeDrawers();
                updateConfig(false);
                return true;

              case R.id.miCustDNS:
                addDnsDialog();
                break;

              case R.id.UDPGWku:
                addUdpgwDialog();
                break;

              case R.id.UrlPinger:
                addDestinationPing();
                break;

              case R.id.cfg1:
                offlineUpdate();
                break;

              case R.id.hotspot:
                Intent hostshare2 = new Intent(MainActivity.this, ProxySettings.class);
                startActivity(hostshare2);
                break;

              case R.id.menuTheme:
                drawerLayout.closeDrawers();
                showThemeDialog();
                return true;

              case R.id.miExit:
                showExitDialog();
                break;

              case R.id.Restore:
                drawerLayout.closeDrawers();
                clearz();
                return true;

              default:
                return true;
            }
            return false;
          }
        });

    view1 = findViewById(R.id.serverSpinner);
    view2 = findViewById(R.id.activity_starterButtonMain);
    view4 = findViewById(R.id.activity_starterButtonMain);
    view5 = findViewById(R.id.bytes_in);
    view6 = findViewById(R.id.bytes_out);

    tvGithubInfo = (TextView) findViewById(R.id.tvGithubInfo);
    tvInfoCounter = (TextView) findViewById(R.id.tvInfoCounter);
    btnPrevInfo = (ImageView) findViewById(R.id.btnPrevInfo);
    btnNextInfo = (ImageView) findViewById(R.id.btnNextInfo);
    btnCopyInfo = (ImageView) findViewById(R.id.btnCopyInfo);

    String savedInfo = mPref.getString(PREF_SAVED_GITHUB_INFO, DEFAULT_INFO_TEXT);
    parseInfoText(savedInfo);

    if (btnPrevInfo != null) {
      btnPrevInfo.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public void onClick(View v) {
              if (infoList.isEmpty()) return;
              currentInfoIndex--;
              if (currentInfoIndex < 0) {
                currentInfoIndex = infoList.size() - 1;
              }
              displayCurrentInfo();
            }
          });
    }

    if (btnNextInfo != null) {
      btnNextInfo.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public void onClick(View v) {
              if (infoList.isEmpty()) return;
              currentInfoIndex++;
              if (currentInfoIndex >= infoList.size()) {
                currentInfoIndex = 0;
              }
              displayCurrentInfo();
            }
          });
    }

    if (btnCopyInfo != null) {
      btnCopyInfo.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public void onClick(View v) {
              if (infoList.isEmpty() || currentInfoIndex < 0 || currentInfoIndex >= infoList.size()) {
                return;
              }

              String fullText = infoList.get(currentInfoIndex).trim();
              if (fullText.isEmpty() || fullText.equals(DEFAULT_INFO_TEXT)) {
                return;
              }

              String textToCopy = fullText;
              if (fullText.contains("\"")) {
                int firstQuote = fullText.indexOf("\"");
                int lastQuote = fullText.lastIndexOf("\"");
                if (firstQuote != -1 && lastQuote != -1 && lastQuote > firstQuote) {
                  textToCopy = fullText.substring(firstQuote + 1, lastQuote).trim();
                }
              }

              ClipboardManager clipboard =
                  (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
              ClipData clip = ClipData.newPlainText("IDL Info", textToCopy);
              if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(MainActivity.this, "Tersalin: " + textToCopy, Toast.LENGTH_SHORT).show();
              }
            }
          });
    }

    fetchGithubInfo();

    inputPwShowPass = (ImageView) findViewById(R.id.activity_mainInputShowPassImageButton);
    if (inputPwShowPass != null) {
      inputPwShowPass.setOnClickListener(this);
    }
    EditServer = (TextInputEditText) findViewById(R.id.ServerEdit);
    EditServer.setText(mConfig.getPrefsPrivate().getString("etServer", ""));

    CBAutoPing = (CheckBox) findViewById(R.id.CBAutoPing);
    CBAutoPing.setChecked(mPref.getBoolean(Settings.AUTO_PINGER, true));
    CBAutoPing.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            mPref.edit().putBoolean(Settings.AUTO_PINGER, isChecked).apply();
          }
        });
    CBAutoPing.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);

    CBADNS = (CheckBox) findViewById(R.id.CBDns);
    CBADNS.setChecked(mPref.getBoolean(Settings.DNSFORWARD_KEY, false));
    CBADNS.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            mPref.edit().putBoolean(Settings.DNSFORWARD_KEY, isChecked).apply();
          }
        });
    CBADNS.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);

    CBUDPGW = (CheckBox) findViewById(R.id.CBUdpgw);
    CBUDPGW.setChecked(mPref.getBoolean(Settings.UDPFORWARD_KEY, false));
    CBUDPGW.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            mPref.edit().putBoolean(Settings.UDPFORWARD_KEY, isChecked).apply();
          }
        });
    CBUDPGW.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);

    CBSPEEEMETER = (CheckBox) findViewById(R.id.CBSpeedMeter);
    CBSPEEEMETER.setChecked(mPref.getBoolean(Settings.SPEED_METER, false));
    CBSPEEEMETER.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            mPref.edit().putBoolean(Settings.SPEED_METER, isChecked).apply();
          }
        });
    CBSPEEEMETER.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);

    CBWAKELOCK = (CheckBox) findViewById(R.id.CBWakeLock);
    CBWAKELOCK.setChecked(mPref.getBoolean(Settings.WAKELOCK_KEY, false));
    CBWAKELOCK.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            mPref.edit().putBoolean(Settings.WAKELOCK_KEY, isChecked).apply();
          }
        });
    CBWAKELOCK.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);

    CBDATACOMPRESS = (CheckBox) findViewById(R.id.CBDataCompress);
    CBDATACOMPRESS.setChecked(mPref.getBoolean(Settings.SSH_COMPRESSION, false));
    CBDATACOMPRESS.setOnCheckedChangeListener(
        new CompoundButton.OnCheckedChangeListener() {
          @Override
          public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            mPref.edit().putBoolean(Settings.SSH_COMPRESSION, isChecked).apply();
          }
        });
    CBDATACOMPRESS.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);

    CBAutoReconnect = (CheckBox) findViewById(R.id.CBAutoReconnect);
    if (CBAutoReconnect != null) {
      CBAutoReconnect.setChecked(mPref.getBoolean("pref_auto_reconnect", false));
      CBAutoReconnect.setOnCheckedChangeListener(
          new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
              mPref.edit().putBoolean("pref_auto_reconnect", isChecked).apply();
            }
          });
      CBAutoReconnect.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
    }

    CBBlockAds = (CheckBox) findViewById(R.id.CBBlockAds);
    if (CBBlockAds != null) {
      CBBlockAds.setChecked(mPref.getBoolean("pref_block_ads", false));
      CBBlockAds.setOnCheckedChangeListener(
          new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
              mPref.edit().putBoolean("pref_block_ads", isChecked).apply();

              if (isChecked) {
                mPref.edit()
                    .putString(Settings.DNSRESOLVER_KEY1, "94.140.14.14")
                    .putString(Settings.DNSRESOLVER_KEY2, "94.140.15.15")
                    .putBoolean(Settings.DNSFORWARD_KEY, true)
                    .apply();

                if (CBADNS != null) {
                  CBADNS.setChecked(true);
                }
              } else {
                mPref.edit()
                    .putString(Settings.DNSRESOLVER_KEY1, "1.1.1.1")
                    .putString(Settings.DNSRESOLVER_KEY2, "8.8.8.8")
                    .apply();
              }
            }
          });
      CBBlockAds.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
    }

    coordinatorLayout = (CoordinatorLayout) findViewById(R.id.coordinator);
    Vibrator vb = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
    TextView ipTextView = findViewById(R.id.ipTextView);
    String ipAddress = getIpAddress();
    if (ipTextView != null) {
      if (ipAddress != null) {
        ipTextView.setText("IP Address : " + ipAddress);
      } else {
        ipTextView.setText("Tidak ada jaringan terhubung");
      }
    }

    MDevz = findViewById(R.id.sptr);
    if (MDevz != null) MDevz.setOnClickListener(this);
    Owner = findViewById(R.id.owner);
    if (Owner != null) Owner.setOnClickListener(this);
    WhatsApp = findViewById(R.id.whatsapp);
    if (WhatsApp != null) WhatsApp.setOnClickListener(this);
    Telegram = findViewById(R.id.telegram);
    if (Telegram != null) Telegram.setOnClickListener(this);

    starterButton = (Button) findViewById(R.id.activity_starterButtonMain);
    if (starterButton != null) starterButton.setOnClickListener(this);
    status = (TextView) findViewById(R.id.activity_starterButtonMain);

    config = new ConfigUtil(this);
    serverSpinner = (Spinner) findViewById(R.id.serverSpinner);
    btnEditCustomConfig = (TextView) findViewById(R.id.btnEditCustomConfig);
    if (btnEditCustomConfig != null) {
      btnEditCustomConfig.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public void onClick(View v) {
              openCustomConfigEditor();
            }
          });
    }

    serverList = new ArrayList<>();
    serverAdapter = new SpinnerAdapter(this, R.id.serverSpinner, serverList);
    serverSpinner.setAdapter(serverAdapter);
    loadServer();
    updateConfig(true);
    SharedPreferences sPrefs = mConfig.getPrefsPrivate();
    sPrefs.edit().putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, false).apply();
    sPrefs.edit().putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_PROXY).apply();

    TextView configVer = (TextView) findViewById(R.id.configv);
    if (configVer != null) {
      configVer.setText(config.getVersion());
    }

    int savedPos = sPrefs.getInt("LastSelectedServer", 0);
    if (savedPos >= serverList.size()) {
      savedPos = 0;
    }
    serverSpinner.setSelection(savedPos);
    serverSpinner.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(AdapterView<?> p1, View p2, int p3, long p4) {
            SharedPreferences sPrefs = mConfig.getPrefsPrivate();
            SharedPreferences.Editor edit = sPrefs.edit();
            edit.putInt("LastSelectedServer", p3).apply();
            updateCustomEditButtonVisibility();
            if (isCustomServerSelected()) {
              if (!customConfigManager.hasCustomConfig()) {
                openCustomConfigEditor();
                return;
              }
              applyCustomPresetAccountIfNeeded();
            }
            loadServerData();
          }

          @Override
          public void onNothingSelected(AdapterView<?> p1) {}
        });

    boolean isRunning = SkStatus.isTunnelActive();
    if (isRunning) {
      serverSpinner.setEnabled(false);
    } else {
      serverSpinner.setEnabled(true);
    }
  }

  private void parseInfoText(String raw) {
    infoList.clear();
    if (raw != null && !raw.trim().isEmpty()) {
      String[] lines = raw.split("\n");
      for (String line : lines) {
        String trimmed = line.trim();
        if (!trimmed.isEmpty()) {
          infoList.add(trimmed);
        }
      }
    }
    if (infoList.isEmpty()) {
      infoList.add(DEFAULT_INFO_TEXT);
    }
    currentInfoIndex = 0;
    displayCurrentInfo();
  }

  private void displayCurrentInfo() {
    if (tvGithubInfo == null) return;
    if (infoList.isEmpty()) {
      tvGithubInfo.setText(DEFAULT_INFO_TEXT);
      if (btnPrevInfo != null) btnPrevInfo.setVisibility(View.GONE);
      if (btnNextInfo != null) btnNextInfo.setVisibility(View.GONE);
      if (tvInfoCounter != null) tvInfoCounter.setVisibility(View.GONE);
      return;
    }

    tvGithubInfo.setText(infoList.get(currentInfoIndex));

    if (infoList.size() > 1) {
      if (btnPrevInfo != null) btnPrevInfo.setVisibility(View.VISIBLE);
      if (btnNextInfo != null) btnNextInfo.setVisibility(View.VISIBLE);
      if (tvInfoCounter != null) {
        tvInfoCounter.setVisibility(View.VISIBLE);
        tvInfoCounter.setText((currentInfoIndex + 1) + "/" + infoList.size());
      }
    } else {
      if (btnPrevInfo != null) btnPrevInfo.setVisibility(View.GONE);
      if (btnNextInfo != null) btnNextInfo.setVisibility(View.GONE);
      if (tvInfoCounter != null) tvInfoCounter.setVisibility(View.GONE);
    }
  }

  private void applyTransparencyIfEnabled() {
    SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(this);
    boolean isTransparent = mPref.getBoolean("pref_transparent_theme", true);

    MaterialCardView cardStats = findViewById(R.id.cardStatsTransfer);
    MaterialCardView cardServer = findViewById(R.id.cardServerSelector);
    View layoutBanner = findViewById(R.id.layoutBanner);
    TextInputLayout til = findViewById(R.id.etInpit);
    View layoutInfoCard = findViewById(R.id.layoutInfoCard);
    Button btnStart = findViewById(R.id.activity_starterButtonMain);

    ImageView btnMenu = findViewById(R.id.btnMenu);
    ImageView btnLog = findViewById(R.id.sptr);
    ImageView ivOwner = findViewById(R.id.owner);
    ImageView ivWhatsapp = findViewById(R.id.whatsapp);
    ImageView ivTelegram = findViewById(R.id.telegram);
    ImageView ivInfoIcon = findViewById(R.id.ivInfoIcon);
        
    int strokeWidth = (int) TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, 1.5f, getResources().getDisplayMetrics());
    float uniformRadius = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, 14, getResources().getDisplayMetrics());
    int padHorizontal = (int) TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, 12, getResources().getDisplayMetrics());
    int padVertical = (int) TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics());

    View rootHome = findViewById(R.id.rootHomeContainer);
    if (isTransparent) {
      getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      if (rootHome != null) rootHome.setBackgroundColor(Color.TRANSPARENT);

      View rootDrawerMain = findViewById(R.id.drawerLayoutMain);
      if (rootDrawerMain != null) rootDrawerMain.setBackgroundColor(Color.parseColor("#66000000"));
      if (drawerLayout != null) drawerLayout.setBackgroundColor(Color.TRANSPARENT);

      View container = findViewById(R.id.mainContentContainer);
      if (container != null) container.setBackgroundColor(Color.TRANSPARENT);

      View includedDrawer = findViewById(R.id.includedDrawerLayout);
      if (includedDrawer != null) includedDrawer.setBackgroundColor(Color.TRANSPARENT);

      View homeContent = findViewById(R.id.mdz);
      if (homeContent != null) {
        View parent = (View) homeContent.getParent();
        while (parent != null) {
          parent.setBackgroundColor(Color.TRANSPARENT);
          if (parent.getId() == R.id.drawerLayoutMain) break;
          if (parent.getParent() instanceof View) {
            parent = (View) parent.getParent();
          } else {
            break;
          }
        }
      }

      int glassBg = Color.parseColor("#CC000E1F"); 
      int glassStroke = Color.parseColor("#00E5FF"); 
      int neonStrokeWidth = (int) TypedValue.applyDimension(
          TypedValue.COMPLEX_UNIT_DIP, 1.8f, getResources().getDisplayMetrics());

      if (cardStats != null) {
        cardStats.setCardBackgroundColor(glassBg);
        cardStats.setRadius(uniformRadius);
        cardStats.setStrokeWidth(neonStrokeWidth);
        cardStats.setStrokeColor(glassStroke);
        makeAllTextViewsWhite(cardStats);
      }

      if (cardServer != null) {
        cardServer.setCardBackgroundColor(glassBg);
        cardServer.setRadius(uniformRadius);
        cardServer.setStrokeWidth(neonStrokeWidth);
        cardServer.setStrokeColor(glassStroke);
      }
      if (btnEditCustomConfig != null) {
        btnEditCustomConfig.setTextColor(Color.parseColor("#00E5FF"));
        GradientDrawable gdCustom = new GradientDrawable();
        gdCustom.setColor(Color.parseColor("#2200E5FF"));
        gdCustom.setCornerRadius(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics()));
        gdCustom.setStroke(2, Color.parseColor("#00E5FF"));
        btnEditCustomConfig.setBackground(gdCustom);
      }
      if (serverSpinner != null) {
        serverSpinner.setBackground(null);
        serverSpinner.setBackgroundColor(Color.TRANSPARENT);

        GradientDrawable popupDrawable = new GradientDrawable();
        popupDrawable.setColor(Color.parseColor("#E60B192E"));
        popupDrawable.setCornerRadius(uniformRadius);
        popupDrawable.setStroke(neonStrokeWidth, glassStroke);
        serverSpinner.setPopupBackgroundDrawable(popupDrawable);
      }

      if (layoutBanner != null) {
        layoutBanner.setBackground(null);
        layoutBanner.setBackgroundColor(Color.TRANSPARENT);
        TextView tvBanner = findViewById(R.id.tvBannerText);
        if (tvBanner != null) {
          tvBanner.setTextColor(Color.parseColor("#00E5FF"));
        }
      }

      if (til != null) {
        GradientDrawable inputDrawable = new GradientDrawable();
        inputDrawable.setColor(glassBg);
        inputDrawable.setCornerRadius(uniformRadius);
        inputDrawable.setStroke(neonStrokeWidth, glassStroke);

        til.setBackground(inputDrawable);
        til.setPadding(padHorizontal, padVertical, padHorizontal, padVertical);
        til.setStartIconTintList(ColorStateList.valueOf(Color.parseColor("#00E5FF")));
        til.setEndIconTintList(ColorStateList.valueOf(Color.parseColor("#00E5FF")));
        til.setBoxStrokeWidth(0);
        til.setBoxStrokeWidthFocused(0);
      }
      if (EditServer != null) {
        EditServer.setBackground(null);
        EditServer.setTextColor(Color.WHITE);
        EditServer.setHintTextColor(Color.parseColor("#80B0FF"));
      }

      if (layoutInfoCard != null) {
        GradientDrawable infoDrawable = new GradientDrawable();
        infoDrawable.setColor(glassBg);
        infoDrawable.setCornerRadius(uniformRadius);
        infoDrawable.setStroke(neonStrokeWidth, glassStroke);
        layoutInfoCard.setBackground(infoDrawable);
      }
      if (ivInfoIcon != null) {
        ivInfoIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#00E5FF")));
      }
      if (tvGithubInfo != null) tvGithubInfo.setTextColor(Color.WHITE);
      if (tvInfoCounter != null) tvInfoCounter.setTextColor(Color.parseColor("#B0BEC5"));
      if (btnPrevInfo != null) btnPrevInfo.setImageTintList(ColorStateList.valueOf(Color.WHITE));
      if (btnNextInfo != null) btnNextInfo.setImageTintList(ColorStateList.valueOf(Color.WHITE));
      if (btnCopyInfo != null) {
        btnCopyInfo.setImageTintList(ColorStateList.valueOf(Color.parseColor("#00E5FF")));
      }

      if (btnStart != null) {
        btnStart.setBackgroundResource(R.drawable.bg_power_ring_idle);
        btnStart.setTextColor(Color.WHITE);
      }

      int whiteText = Color.WHITE;
      if (CBAutoPing != null) CBAutoPing.setTextColor(whiteText);
      if (CBADNS != null) CBADNS.setTextColor(whiteText);
      if (CBUDPGW != null) CBUDPGW.setTextColor(whiteText);
      if (CBSPEEEMETER != null) CBSPEEEMETER.setTextColor(whiteText);
      if (CBWAKELOCK != null) CBWAKELOCK.setTextColor(whiteText);
      if (CBDATACOMPRESS != null) CBDATACOMPRESS.setTextColor(whiteText);
      if (CBAutoReconnect != null) CBAutoReconnect.setTextColor(whiteText);
      if (CBBlockAds != null) CBBlockAds.setTextColor(whiteText);

      NavigationView navigationView = (NavigationView) findViewById(R.id.shitstuff);
      if (navigationView != null) {
        navigationView.setBackgroundColor(Color.parseColor("#B30F172A"));
        navigationView.setItemTextColor(ColorStateList.valueOf(Color.WHITE));
        navigationView.setItemIconTintList(ColorStateList.valueOf(Color.parseColor("#00E5FF")));
      }

      ColorStateList neonTintList = ColorStateList.valueOf(Color.parseColor("#00E5FF"));
      if (btnMenu != null) btnMenu.setImageTintList(neonTintList);
      if (btnLog != null) btnLog.setImageTintList(neonTintList);
      if (ivOwner != null) ivOwner.setImageTintList(neonTintList);
      if (ivWhatsapp != null) ivWhatsapp.setImageTintList(neonTintList);
      if (ivTelegram != null) ivTelegram.setImageTintList(neonTintList);

    } else {
      if (rootHome != null) rootHome.setBackgroundResource(R.drawable.bg_home_navy_standard);
      int solidCardBg = Color.parseColor("#B3071929");
      int solidStroke = Color.parseColor("#8000E5FF");
      int darkText = Color.WHITE;

      if (cardStats != null) {
        cardStats.setCardBackgroundColor(solidCardBg);
        cardStats.setRadius(uniformRadius);
        cardStats.setStrokeWidth(strokeWidth);
        cardStats.setStrokeColor(solidStroke);
      }

      if (cardServer != null) {
        cardServer.setCardBackgroundColor(solidCardBg);
        cardServer.setRadius(uniformRadius);
        cardServer.setStrokeWidth(strokeWidth);
        cardServer.setStrokeColor(solidStroke);
      }
      if (btnEditCustomConfig != null) {
        btnEditCustomConfig.setTextColor(Color.WHITE);
        GradientDrawable gdCustom = new GradientDrawable();
        gdCustom.setColor(Color.parseColor("#33FFFFFF"));
        gdCustom.setCornerRadius(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics()));
        gdCustom.setStroke(2, Color.WHITE);
        btnEditCustomConfig.setBackground(gdCustom);
      }
      if (serverSpinner != null) {
        serverSpinner.setBackground(null);
        serverSpinner.setBackgroundColor(Color.TRANSPARENT);
      }

      if (layoutBanner != null) {
        layoutBanner.setBackground(null);
        layoutBanner.setBackgroundColor(Color.TRANSPARENT);
        TextView tvBanner = findViewById(R.id.tvBannerText);
        if (tvBanner != null) {
          tvBanner.setTextColor(darkText);
        }
      }

      GradientDrawable standardInputBg = new GradientDrawable();
      standardInputBg.setColor(solidCardBg);
      standardInputBg.setCornerRadius(uniformRadius);
      standardInputBg.setStroke(strokeWidth, solidStroke);

      if (til != null) {
        til.setBackground(standardInputBg);
        til.setPadding(padHorizontal, padVertical, padHorizontal, padVertical);
        til.setStartIconTintList(ColorStateList.valueOf(Color.parseColor("#64748B")));
        til.setEndIconTintList(ColorStateList.valueOf(Color.parseColor("#64748B")));
        til.setBoxStrokeWidth(0);
        til.setBoxStrokeWidthFocused(0);
      }
      if (EditServer != null) {
        EditServer.setBackground(null);
        EditServer.setTextColor(darkText);
        EditServer.setHintTextColor(Color.parseColor("#94A3B8"));
      }

      GradientDrawable standardInfoBg = new GradientDrawable();
      standardInfoBg.setColor(solidCardBg);
      standardInfoBg.setCornerRadius(uniformRadius);
      standardInfoBg.setStroke(strokeWidth, solidStroke);

      if (layoutInfoCard != null) {
        layoutInfoCard.setBackground(standardInfoBg);
      }
      if (tvGithubInfo != null) tvGithubInfo.setTextColor(darkText);
      if (tvInfoCounter != null) tvInfoCounter.setTextColor(Color.parseColor("#64748B"));
      if (btnPrevInfo != null) btnPrevInfo.setImageTintList(ColorStateList.valueOf(Color.parseColor("#374151")));
      if (btnNextInfo != null) btnNextInfo.setImageTintList(ColorStateList.valueOf(Color.parseColor("#374151")));
      if (btnCopyInfo != null) {
        btnCopyInfo.setImageTintList(ContextCompat.getColorStateList(this, R.color.colorPrimary));
      }
      if (ivInfoIcon != null) {
        ivInfoIcon.setImageTintList(ContextCompat.getColorStateList(this, R.color.colorPrimary));
      }

      if (btnStart != null) {
        btnStart.setBackgroundResource(R.drawable.bg_power_ring_idle);
        btnStart.setTextColor(Color.WHITE);
      }

      if (CBAutoPing != null) CBAutoPing.setTextColor(darkText);
      if (CBADNS != null) CBADNS.setTextColor(darkText);
      if (CBUDPGW != null) CBUDPGW.setTextColor(darkText);
      if (CBSPEEEMETER != null) CBSPEEEMETER.setTextColor(darkText);
      if (CBWAKELOCK != null) CBWAKELOCK.setTextColor(darkText);
      if (CBDATACOMPRESS != null) CBDATACOMPRESS.setTextColor(darkText);
      if (CBAutoReconnect != null) CBAutoReconnect.setTextColor(darkText);
      if (CBBlockAds != null) CBBlockAds.setTextColor(darkText);

      ColorStateList primaryTintList = ColorStateList.valueOf(Color.parseColor("#00E5FF"));
      if (btnMenu != null) btnMenu.setImageTintList(primaryTintList);
      if (btnLog != null) btnLog.setImageTintList(primaryTintList);
      if (ivOwner != null) ivOwner.setImageTintList(primaryTintList);
      if (ivWhatsapp != null) ivWhatsapp.setImageTintList(primaryTintList);
      if (ivTelegram != null) ivTelegram.setImageTintList(primaryTintList);
    }
  }

  private void makeAllTextViewsWhite(ViewGroup parent) {
    for (int i = 0; i < parent.getChildCount(); i++) {
      View v = parent.getChildAt(i);
      if (v instanceof TextView) {
        ((TextView) v).setTextColor(Color.WHITE);
      } else if (v instanceof ViewGroup) {
        makeAllTextViewsWhite((ViewGroup) v);
      }
    }
  }

  private void showThemeDialog() {
    final SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(this);
    final boolean isCurrentlyTransparent = mPref.getBoolean("pref_transparent_theme", true);

    String[] themes = new String[] {"Mode Standar (Bawaan)", "Mode Transparan (Tembus Wallpaper)"};
    int checkedIndex = isCurrentlyTransparent ? 1 : 0;

    AlertDialog.Builder builder = new AlertDialog.Builder(this);
    builder.setTitle("Pilih Tampilan Aplikasi");
    builder.setSingleChoiceItems(
        themes,
        checkedIndex,
        new DialogInterface.OnClickListener() {
          @Override
          public void onClick(DialogInterface dialog, int which) {
            boolean wantTransparent = (which == 1);
            if (wantTransparent != isCurrentlyTransparent) {
              mPref.edit().putBoolean("pref_transparent_theme", wantTransparent).apply();
              dialog.dismiss();
              recreate();
            } else {
              dialog.dismiss();
            }
          }
        });
    builder.setNegativeButton("Batal", null);
    builder.show();
  }

  private void fetchGithubInfo() {
    if (!TunnelUtils.isNetworkOnline(this)) {
      return;
    }

    new Thread(
            new Runnable() {
              @Override
              public void run() {
                HttpURLConnection conn = null;
                BufferedReader reader = null;
                try {
                  URL url = new URL(GITHUB_INFO_URL);
                  conn = (HttpURLConnection) url.openConnection();
                  conn.setConnectTimeout(6000);
                  conn.setReadTimeout(6000);
                  conn.setRequestMethod("GET");

                  if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    final StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                      sb.append(line).append("\n");
                    }
                    final String result = sb.toString().trim();

                    if (!result.isEmpty()) {
                      PreferenceManager.getDefaultSharedPreferences(MainActivity.this)
                          .edit()
                          .putString(PREF_SAVED_GITHUB_INFO, result)
                          .apply();

                      mHandler.post(
                          new Runnable() {
                            @Override
                            public void run() {
                              parseInfoText(result);
                            }
                          });
                    }
                  }
                } catch (Exception ignored) {
                } finally {
                  if (reader != null) {
                    try {
                      reader.close();
                    } catch (IOException ignored) {
                    }
                  }
                  if (conn != null) {
                    conn.disconnect();
                  }
                }
              }
            })
        .start();
  }

  private void checkAndRequestNotificationPermission() {
    if (!isNotificationPermissionGranted()) {
      ActivityCompat.requestPermissions(
          this,
          new String[] {Manifest.permission.POST_NOTIFICATIONS},
          NOTIFICATION_PERMISSION_REQUEST_CODE);
    }
  }

  private boolean isNotificationPermissionGranted() {
    return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
        == PackageManager.PERMISSION_GRANTED;
  }

  @Override
  public void onRequestPermissionsResult(
      int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
    if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
      SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
      SharedPreferences.Editor editor = prefs.edit();

      if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
        Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show();
        editor.putBoolean(PERMISSION_GRANTED_KEY, true);
        sendWelcomeNotification();
      } else {
        Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
        editor.putBoolean(PERMISSION_GRANTED_KEY, false);
      }

      editor.apply();
    }
  }

  private void sendWelcomeNotification() {
    NotificationManager notificationManager =
        (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

    NotificationChannel channel =
        new NotificationChannel(
            "default_channel", "Default Channel", NotificationManager.IMPORTANCE_DEFAULT);
    notificationManager.createNotificationChannel(channel);

    NotificationCompat.Builder builder =
        new NotificationCompat.Builder(this, "default_channel")
            .setSmallIcon(R.drawable.idl_launcher)
            .setContentTitle("Welcome")
            .setContentText("Thank you for granting notification permission in IDL VPN!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT);

    notificationManager.notify(1, builder.build());
  }

  private void doUpdateLayout() {
    SharedPreferences prefs = mConfig.getPrefsPrivate();
    final SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(this);
    boolean isRunning = SkStatus.isTunnelActive();
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

    boolean isLockedCustomAcc =
        isCustomServerSelected()
            && customConfigManager != null
            && customConfigManager.isLockAccount()
            && !customConfigManager.getPresetAccount().isEmpty();
    if (EditServer != null) EditServer.setEnabled(!isRunning && !isLockedCustomAcc);
    if (CBAutoPing != null) CBAutoPing.setEnabled(!isRunning);
    if (CBADNS != null) CBADNS.setEnabled(!isRunning);
    if (CBUDPGW != null) CBUDPGW.setEnabled(!isRunning);
    if (CBSPEEEMETER != null) CBSPEEEMETER.setEnabled(!isRunning);
    if (CBWAKELOCK != null) CBWAKELOCK.setEnabled(!isRunning);
    if (CBDATACOMPRESS != null) CBDATACOMPRESS.setEnabled(!isRunning);

    if (CBAutoReconnect != null) {
      CBAutoReconnect.setEnabled(!isRunning);
      CBAutoReconnect.setChecked(mPref.getBoolean("pref_auto_reconnect", false));
    }

    if (CBBlockAds != null) {
      CBBlockAds.setEnabled(!isRunning);
      CBBlockAds.setChecked(mPref.getBoolean("pref_block_ads", false));
    }

    if (CBAutoPing != null) CBAutoPing.setChecked(mPref.getBoolean(Settings.AUTO_PINGER, true));
    if (CBADNS != null) CBADNS.setChecked(mPref.getBoolean(Settings.DNSFORWARD_KEY, true));
    if (CBSPEEEMETER != null) CBSPEEEMETER.setChecked(mPref.getBoolean(Settings.SPEED_METER, true));
    if (CBWAKELOCK != null) CBWAKELOCK.setChecked(mPref.getBoolean(Settings.WAKELOCK_KEY, true));
    if (CBDATACOMPRESS != null) CBDATACOMPRESS.setChecked(mPref.getBoolean(Settings.SSH_COMPRESSION, true));
    if (CBUDPGW != null) CBUDPGW.setChecked(mPref.getBoolean(Settings.UDPFORWARD_KEY, true));

    setStarterButton(starterButton, this);

    View rbDirect = findViewById(R.id.activity_mainSSHDirectRadioButton);
    View rbProxy = findViewById(R.id.activity_mainSSHProxyRadioButton);

    if (rbDirect instanceof AppCompatRadioButton && rbProxy instanceof AppCompatRadioButton) {
      switch (tunnelType) {
        case Settings.bTUNNEL_TYPE_SSH_DIRECT:
          ((AppCompatRadioButton) rbDirect).setChecked(true);
          break;
        case Settings.bTUNNEL_TYPE_SSH_PROXY:
          ((AppCompatRadioButton) rbProxy).setChecked(true);
          break;
      }
    }

    SharedPreferences sPrefs = mConfig.getPrefsPrivate();
    if (prefs.getBoolean(Settings.CONFIG_PROTEGER_KEY, false)) {
      if (prefs.getBoolean(Settings.CONFIG_INPUT_PASSWORD_KEY, false)) {
        loginVisibility = View.VISIBLE;
        if (inputPwServer != null) inputPwServer.setText(mConfig.getPrivString(Settings.SERVIDOR_KEY));
        if (inputPwUser != null) inputPwUser.setText(mConfig.getPrivString(Settings.USUARIO_KEY));
        if (inputPwPass != null) inputPwPass.setText(mConfig.getPrivString(Settings.SENHA_KEY));
      }
    }

    if (serverSpinner != null) {
      serverSpinner.setEnabled(!isRunning);
    }
    if (btnEditCustomConfig != null) {
      btnEditCustomConfig.setEnabled(!isRunning);
    }
  }

  private void setStarterButton(Button starterButton, MainActivity p1) {}

  int loginVisibility = View.VISIBLE;

  private synchronized void doSaveData() {
    try {
      SharedPreferences prefs = mConfig.getPrefsPrivate();
      SharedPreferences.Editor edit = prefs.edit();
      edit.apply();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private String getEffectiveAccountInput() {
    if (isCustomServerSelected()
        && customConfigManager != null
        && customConfigManager.isLockAccount()
        && !customConfigManager.getPresetAccount().isEmpty()) {
      return customConfigManager.getPresetAccount().trim();
    }
    return EditServer != null && EditServer.getText() != null
        ? EditServer.getText().toString().trim()
        : "";
  }

  // =========================================================================
  // PARSER INPUT AKUN UTAMA (Mendukung V2Ray, SlowDNS `dns://`, & SSH Biasa)
  // =========================================================================
  private void Sserver() {
    SharedPreferences prefs = mConfig.getPrefsPrivate();
    String getServer = getEffectiveAccountInput();

    if (!getServer.isEmpty()) {
      if (!isCustomServerSelected() || !customConfigManager.isLockAccount()) {
        prefs.edit().putString("etServer", getServer).apply();
      }

      // Reset flag V2Ray+SlowDNS setiap kali parse dimulai agar tidak bocor ke metode lain
      prefs.edit().putBoolean("IS_V2RAY_SLOWDNS", false).apply();

      // 1. Cek Protokol V2Ray/Xray (vmess://, vless://, trojan://, ss://)
      String cleanV2RayLink = getServer;
      String v2rayDnsExtra = "";

      int dnsTagIndex = getServer.toLowerCase().indexOf("#dns://");
      if (dnsTagIndex != -1) {
        cleanV2RayLink = getServer.substring(0, dnsTagIndex).trim();
        v2rayDnsExtra = getServer.substring(dnsTagIndex + 7).trim();
      }

      if (V2RayParser.isV2RayLink(cleanV2RayLink)) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("IS_V2RAY_MODE", true);

        if (isCustomServerSelected()
            && customConfigManager != null
            && CustomConfigManager.MODE_V2RAY.equals(customConfigManager.getMode())
            && !customConfigManager.getNameserver().isEmpty()
            && !customConfigManager.getPublicKey().isEmpty()) {
          editor.putBoolean("IS_V2RAY_SLOWDNS", true);
          editor.putString(Settings.NAMESERVER_KEY, customConfigManager.getNameserver());
          editor.putString(Settings.CHAVE_KEY, customConfigManager.getPublicKey());
          editor.putString(Settings.DNS_KEY, customConfigManager.getDnsResolver());
          editor.putString("etServer_v2ray_clean", cleanV2RayLink);
        } else if (!v2rayDnsExtra.isEmpty()) {
          String[] dnsTokens = v2rayDnsExtra.split(":", 3);
          if (dnsTokens.length >= 2) {
            String nameserver = dnsTokens[0].trim();
            String pubKey = dnsTokens[1].trim();
            String resolver = "auto";
            if (dnsTokens.length >= 3 && !dnsTokens[2].trim().isEmpty()) {
              resolver = dnsTokens[2].trim();
            }

            editor.putBoolean("IS_V2RAY_SLOWDNS", true);
            editor.putString(Settings.NAMESERVER_KEY, nameserver);
            editor.putString(Settings.CHAVE_KEY, pubKey);
            editor.putString(Settings.DNS_KEY, resolver);
            editor.putString("etServer_v2ray_clean", cleanV2RayLink);

            SkStatus.logInfo("<b>[Config] Mode: V2Ray + SlowDNS</b>");
            SkStatus.logInfo("<b>[Config] SlowDNS NS: " + nameserver + "</b>");
            SkStatus.logInfo("<b>[Config] Resolver Target: " + resolver + "</b>");
          }
        }

        editor.apply();
        doSaveData();
        return;
      }

      // Pastikan mode V2Ray mati jika memasukkan format SSH / SlowDNS
      prefs.edit()
          .putBoolean("IS_V2RAY_MODE", false)
          .putBoolean("IS_V2RAY_SLOWDNS", false)
          .apply();

      // 2. Cek Format SlowDNS (dns:// atau Dns://) — Mendukung URI standar (?pubkey=&host=&dns=&type=) & format lama
      if (getServer.toLowerCase().startsWith("dns://")) {
        try {
          String clean = getServer.substring(6).trim();

          String queryPart = "";
          int qIndex = clean.indexOf("?");
          if (qIndex != -1) {
            String afterQ = clean.substring(qIndex + 1);
            clean = clean.substring(0, qIndex);
            int labelHash = afterQ.indexOf("#");
            queryPart = (labelHash != -1) ? afterQ.substring(0, labelHash) : afterQ;
          } else {
            int atCheck = clean.lastIndexOf("@");
            int hashCheck = clean.lastIndexOf("#");
            if (hashCheck != -1 && hashCheck > atCheck) {
              clean = clean.substring(0, hashCheck);
            }
          }

          int atIndex = clean.lastIndexOf("@");
          if (atIndex != -1) {
            String leftPart = clean.substring(0, atIndex).trim();
            String rightPart = clean.substring(atIndex + 1).trim();

            String nameserver = "";
            String pubKey = "";
            String resolver = "auto";
            String engineType = "";
            String sshHost = "127.0.0.1";
            String sshPort = "22";

            if (!queryPart.isEmpty()) {
              if (leftPart.contains(":")) {
                nameserver = leftPart.substring(0, leftPart.indexOf(":")).trim();
              } else {
                nameserver = leftPart.trim();
              }
              sshHost = nameserver;

              for (String param : queryPart.split("&")) {
                String[] kv = param.split("=", 2);
                if (kv.length == 2) {
                  String k = kv[0].trim().toLowerCase();
                  String v = java.net.URLDecoder.decode(kv[1].trim(), "UTF-8");
                  if ((k.equals("pubkey") || k.equals("key")) && !v.isEmpty()) {
                    pubKey = v;
                  } else if (k.equals("host") && !v.isEmpty()) {
                    if (v.contains(":")) {
                      sshHost = v.substring(0, v.indexOf(":")).trim();
                      sshPort = v.substring(v.indexOf(":") + 1).trim();
                    } else {
                      sshHost = v;
                    }
                  } else if (k.equals("dns") && !v.isEmpty()) {
                    resolver = v;
                  } else if (k.equals("type") && !v.isEmpty()) {
                    engineType = v.toLowerCase();
                  }
                }
              }

              // Pastikan resolver memakai port :53 jika tidak dituliskan port & langsung kunci ke mode NULL bila type tidak diisi
              if (!resolver.equalsIgnoreCase("auto")
                  && !resolver.equalsIgnoreCase("default")
                  && !resolver.equalsIgnoreCase("otomatis")
                  && !resolver.equalsIgnoreCase("null")
                  && !resolver.startsWith("http")
                  && !resolver.startsWith("tls")
                  && !resolver.startsWith("dot")) {
                String baseRes = resolver.contains("#") ? resolver.substring(0, resolver.indexOf("#")) : resolver;
                String tagRes = resolver.contains("#") ? resolver.substring(resolver.indexOf("#")) : "";
                if (!baseRes.contains(":")) {
                  resolver = baseRes + ":53" + tagRes;
                }
              }

              if (!engineType.isEmpty() && !resolver.contains("#")) {
                resolver = resolver + "#" + engineType;
              } else if (engineType.isEmpty() && !resolver.contains("#")) {
                resolver = resolver + "#null";
              }
            } else {
              // Format lama: dns://sshHost:sshPort#ns:pubkey:dns@user:pass
              String dnsPart = leftPart;
              if (leftPart.contains("#")) {
                int hashSplit = leftPart.indexOf("#");
                String sshPart = leftPart.substring(0, hashSplit).trim();
                dnsPart = leftPart.substring(hashSplit + 1).trim();

                if (sshPart.contains(":")) {
                  int lastColon = sshPart.lastIndexOf(":");
                  sshHost = sshPart.substring(0, lastColon).trim();
                  sshPort = sshPart.substring(lastColon + 1).trim();
                } else if (!sshPart.isEmpty()) {
                  sshHost = sshPart;
                  sshPort = "22";
                }
              }

              String[] dnsTokens = dnsPart.split(":", 3);
              if (dnsTokens.length >= 2) {
                nameserver = dnsTokens[0].trim();
                pubKey = dnsTokens[1].trim();
                if (dnsTokens.length >= 3 && !dnsTokens[2].trim().isEmpty()) {
                  resolver = dnsTokens[2].trim();
                }
              }
              if (!resolver.contains("#")) {
                resolver = resolver + "#null";
              }
            }

            if (!nameserver.isEmpty() && !pubKey.isEmpty()) {
              String[] userPass = rightPart.split(":", 2);
              String user = userPass[0].trim();
              String pass = userPass.length > 1 ? userPass[1].trim() : "";

              prefs.edit()
                  .putString(Settings.NAMESERVER_KEY, nameserver)
                  .putString(Settings.CHAVE_KEY, pubKey)
                  .putString(Settings.DNS_KEY, resolver)
                  .putString(Settings.SERVIDOR_KEY, sshHost)
                  .putString(Settings.SERVIDOR_PORTA_KEY, sshPort)
                  .putString(Settings.USUARIO_KEY, user)
                  .putString(Settings.SENHA_KEY, pass)
                  .putString(Settings.CUSTOM_PAYLOAD_KEY, "")
                  .putString(Settings.CUSTOM_SNI, "")
                  .putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SLOWDNS)
                  .putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, true)
                  .apply();

              SkStatus.logInfo("<b>[Config] SlowDNS NS: " + nameserver + "</b>");
              SkStatus.logInfo("<b>[Config] Host Asli SSH: " + sshHost + ":" + sshPort + "</b>");
              SkStatus.logInfo("<b>[Config] Resolver Target: " + resolver + "</b>");

              doSaveData();
              return;
            }
          }
        } catch (Exception e) {
          Log.e("MainActivity", "Error parsing dns:// format", e);
          SkStatus.logError("Gagal parse tautan dns://: " + e.getMessage());
        }
      }

      // 3. Format SSH Biasa (host:port@user:pass)
      String[] arr = getServer.split("[:@]");

      if (arr.length >= 4) {
        prefs
            .edit()
            .putString(Settings.SERVIDOR_KEY, arr[0].trim())
            .putString(Settings.SERVIDOR_PORTA_KEY, arr[1].trim())
            .putString(Settings.USUARIO_KEY, arr[2].trim())
            .putString(Settings.SENHA_KEY, arr[3].trim())
            .apply();
      }

      doSaveData();
    } else {
      EditServer.setError("Please insert server information!");
      EditServer.requestFocus();
    }
  }


  private void loadServerData() {
    try {
      SharedPreferences prefs = mConfig.getPrefsPrivate();
      SharedPreferences.Editor edit = prefs.edit();
      int honeblack = serverSpinner.getSelectedItemPosition();

      JSONObject selectedObj =
          (honeblack >= 0 && honeblack < serverList.size())
              ? serverList.get(honeblack)
              : config.getServersArray().getJSONObject(honeblack);

      String ssh_server = selectedObj.optString("ServerIP", "");
      String remote_proxy = selectedObj.optString("ProxyIP", "");
      String proxy_port = selectedObj.optString("ProxyPort", "80");
      String ssh_port = selectedObj.optString("ServerPort", "80");
      String ssl_port = selectedObj.optString("SSLPort", "443");
      String payload = selectedObj.optString("Payload", "");
      String sni = selectedObj.optString("Slowchave", "");
      String chaveKey = selectedObj.optString("Slowchave", "");
      String serverNameKey = selectedObj.optString("Nameserver", "");
      String dnsKey = selectedObj.optString("Slowdns", "");

      String combinedText = getEffectiveAccountInput();
      boolean isDirectDnsUri = combinedText.toLowerCase().startsWith("dns://");

      if (!combinedText.isEmpty() && !V2RayParser.isV2RayLink(combinedText) && !isDirectDnsUri) {
        String[] parts = combinedText.split("[:@]");
        if (parts.length == 4) {
          String servidor = parts[0];
          String port = parts[1];
          String usuario = parts[2];
          String senha = parts[3];

          edit.putString(Settings.SERVIDOR_KEY, servidor);
          edit.putString(Settings.SERVIDOR_PORTA_KEY, port);
          edit.putString(Settings.USUARIO_KEY, usuario);
          edit.putString(Settings.SENHA_KEY, senha);
        }
      }

      edit.putString(Settings.PROXY_IP_KEY, remote_proxy);
      edit.putString(Settings.PROXY_PORTA_KEY, proxy_port);

      boolean sslType = selectedObj.optBoolean("isSSL", false);
      boolean sslpayload = selectedObj.optBoolean("isPayloadSSL", false);
      boolean inject = selectedObj.optBoolean("isInject", false);
      boolean direct = selectedObj.optBoolean("isDirect", false);
      boolean slow = selectedObj.optBoolean("isSlow", false);
      boolean isCustomUser = selectedObj.optBoolean("isCustomUser", false);

      // Lindungi parameter SlowDNS dari tautan dns:// (case-insensitive) agar tidak tertimpa config spinner
      if (isDirectDnsUri) {
        prefs.edit()
            .putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, true)
            .putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SLOWDNS)
            .apply();
        edit.apply();
        return;
      }

      if (direct) {
        prefs.edit().putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, false).apply();
        prefs.edit().putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT).apply();

        if (!isCustomUser) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, ssh_server).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, ssh_port).apply();
        }

        prefs.edit().putString(Settings.PROXY_IP_KEY, remote_proxy).apply();
        prefs.edit().putString(Settings.PROXY_PORTA_KEY, proxy_port).apply();
        prefs.edit().putString(Settings.CUSTOM_PAYLOAD_KEY, payload).apply();
      }

      if (inject) {
        prefs.edit().putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, false).apply();
        prefs.edit().putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_PROXY).apply();

        if (!isCustomUser) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, ssh_server).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, ssh_port).apply();
        }

        prefs.edit().putString(Settings.PROXY_IP_KEY, remote_proxy).apply();
        prefs.edit().putString(Settings.PROXY_PORTA_KEY, proxy_port).apply();
        prefs.edit().putString(Settings.CUSTOM_PAYLOAD_KEY, payload).apply();
      }

      if (sslType) {
        prefs.edit().putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, true).apply();
        prefs.edit().putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_SSL).apply();

        if (!isCustomUser) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, ssh_server).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, ssl_port).apply();
        } else if (!remote_proxy.isEmpty()) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, remote_proxy).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, proxy_port).apply();
        } else {
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, proxy_port).apply();
        }

        prefs.edit().putString(Settings.PROXY_IP_KEY, remote_proxy).apply();
        prefs.edit().putString(Settings.PROXY_PORTA_KEY, proxy_port).apply();

        prefs.edit().putString(Settings.CUSTOM_PAYLOAD_KEY, payload).apply();
        prefs.edit().putString(Settings.CUSTOM_SNI, sni).apply();
      }

      if (sslpayload) {
        prefs.edit().putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, false).apply();
        prefs.edit().putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSL_PAYLOAD).apply();

        if (!isCustomUser) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, ssh_server).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, ssl_port).apply();
        } else if (!remote_proxy.isEmpty()) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, remote_proxy).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, proxy_port).apply();
        } else {
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, proxy_port).apply();
        }

        prefs.edit().putString(Settings.CUSTOM_PAYLOAD_KEY, payload).apply();
        prefs.edit().putString(Settings.CUSTOM_SNI, sni).apply();
      }

      if (slow) {
        prefs.edit().putString(Settings.CHAVE_KEY, chaveKey).apply();
        prefs.edit().putString(Settings.NAMESERVER_KEY, serverNameKey).apply();
        prefs.edit().putString(Settings.DNS_KEY, dnsKey).apply();

        if (!isCustomUser) {
          prefs.edit().putString(Settings.SERVIDOR_KEY, ssh_server).apply();
          prefs.edit().putString(Settings.SERVIDOR_PORTA_KEY, ssh_port).apply();
        }

        prefs.edit().putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, true).apply();
        prefs.edit().putInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SLOWDNS).apply();
      }

      edit.apply();

    } catch (Exception e) {
      SkStatus.logInfo(e.getMessage());
    }
  }

  private void loadServer() {
    try {
      if (serverList.size() > 0) {
        serverList.clear();
      }
      if (config.getServersArray() != null) {
        for (int i = 0; i < config.getServersArray().length(); i++) {
          JSONObject obj = config.getServersArray().getJSONObject(i);
          serverList.add(obj);
        }
      }
      if (customConfigManager == null) {
        customConfigManager = new CustomConfigManager(this);
      }
      serverList.add(customConfigManager.buildServerJsonObject());
      serverAdapter.notifyDataSetChanged();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private void updateConfig(final boolean isOnCreate) {
    new ConfigUpdate(
            this,
            new ConfigUpdate.OnUpdateListener() {
              @Override
              public void onUpdateListener(String result) {
                try {
                  if (!result.contains("Error on getting data")) {
                    String json_data = AESCrypt.decrypt(config.PASSWORD, result);
                    if (isNewVersion(json_data)) {
                      newUpdateDialog(result);
                    } else {
                      if (!isOnCreate) {
                        noUpdateDialog();
                      }
                    }
                  } else if (result.contains("Error on getting data") && !isOnCreate) {
                    errorUpdateDialog(result);
                  }
                } catch (Exception e) {
                  SkStatus.logInfo(e.getMessage());
                }
              }
            })
        .start(isOnCreate);
  }

  private boolean isNewVersion(String result) {
    try {
      String current = config.getVersion();
      String update = new JSONObject(result).getString("Version");
      return config.versionCompare(update, current);
    } catch (JSONException e) {
      e.printStackTrace();
    }
    return false;
  }

  private void welcomeNotif() {
    NotificationManager notificationManager =
        (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    Notification.Builder notification = new Notification.Builder(this);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      notification.setChannelId(getPackageName() + "Config.json");
      createNotification(notificationManager, getPackageName() + "Config.json");
    }

    notification
        .setContentTitle(getString(R.string.app_name))
        .setContentText(("Update Config Successfull"))
        .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.drawable.idl_launcher))
        .setDefaults(Notification.DEFAULT_ALL)
        .setPriority(Notification.PRIORITY_HIGH)
        .setShowWhen(true)
        .setSmallIcon(R.drawable.idl_launcher);
    notificationManager.notify(4130, notification.getNotification());
  }

  private void createNotification(NotificationManager notificationManager, String id) {
    NotificationChannel mNotif =
        new NotificationChannel(id, "Config.json", NotificationManager.IMPORTANCE_HIGH);
    mNotif.setShowBadge(true);
    notificationManager.createNotificationChannel(mNotif);
  }

  private void newUpdateDialog(final String result) throws JSONException, GeneralSecurityException {
    String json_data = AESCrypt.decrypt(config.PASSWORD, result);
    String notes = new JSONObject(json_data).getString("ReleaseNotes");
    LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    View inflate = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builer = new AlertDialog.Builder(this);
    builer.setView(inflate);
    ImageView iv = inflate.findViewById(R.id.icon);
    TextView title = inflate.findViewById(R.id.title);
    TextView ms = inflate.findViewById(R.id.message);
    TextView bubu = inflate.findViewById(R.id.positiveTxt);
    iv.setImageResource(R.drawable.ic_bell_ring);
    title.setText("NEW UPDATE!");
    ms.setText(notes);
    bubu.setText("Update Now");
    final AlertDialog alert = builer.create();
    alert.setCanceledOnTouchOutside(false);
    alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    alert.getWindow().setGravity(Gravity.CENTER);
    alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    alert.show();
    bubu.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            welcomeNotif();
            try {
              alert.dismiss();
              File file = new File(getFilesDir(), "Config.json");
              OutputStream out = new FileOutputStream(file);
              out.write(result.getBytes());
              out.flush();
              out.close();
              restart_app();
            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });

    alert.show();
  }

  private void noUpdateDialog() {
    LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    View inflate = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builer = new AlertDialog.Builder(this);
    builer.setView(inflate);
    ImageView iv = inflate.findViewById(R.id.icon);
    TextView title = inflate.findViewById(R.id.title);
    TextView ms = inflate.findViewById(R.id.message);
    TextView bubu = inflate.findViewById(R.id.positiveTxt);
    iv.setImageResource(R.drawable.ic_alert_outline);
    title.setText("No Update");
    ms.setText("Please Be Patient....");
    bubu.setText("Okay");
    final AlertDialog alert = builer.create();
    alert.setCanceledOnTouchOutside(false);
    alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    alert.getWindow().setGravity(Gravity.CENTER);
    alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    alert.show();
    bubu.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            try {
              alert.dismiss();
            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });

    alert.show();
  }

  private void errorUpdateDialog(String error) {
    LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    View inflate = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builer = new AlertDialog.Builder(this);
    builer.setView(inflate);
    ImageView iv = inflate.findViewById(R.id.icon);
    TextView title = inflate.findViewById(R.id.title);
    TextView ms = inflate.findViewById(R.id.message);
    TextView bubu = inflate.findViewById(R.id.positiveTxt);
    iv.setImageResource(R.drawable.ic_bell_ring);
    title.setText("Update Error");
    ms.setText("Please contact Developer\n\nhttps://t.me/\n\nThanks You For Feedback!");
    bubu.setText("GO IT");
    final AlertDialog alert = builer.create();
    alert.setCanceledOnTouchOutside(false);
    alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    alert.getWindow().setGravity(Gravity.CENTER);
    alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    alert.show();
    bubu.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            try {
              alert.dismiss();
            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });

    alert.show();
  }

  private void restart_app() {
    Context context = MainApp.getApp();
    PackageManager packageManager = context.getPackageManager();
    Intent intent = packageManager.getLaunchIntentForPackage(context.getPackageName());
    ComponentName componentName = intent.getComponent();
    Intent mainIntent = Intent.makeRestartActivityTask(componentName);
    context.startActivity(mainIntent);
    Runtime.getRuntime().exit(0);
  }

  private void snack(String msg) {
    Snackbar.make(coordinatorLayout, msg, Snackbar.LENGTH_SHORT).show();
  }

  void showSnackBar(String message) {
    View customPos = (View) findViewById(R.id.coordinator);
    final Snackbar snac = Snackbar.make(customPos, message, Snackbar.LENGTH_LONG);
    snac.getView()
        .setBackgroundColor(ContextCompat.getColor(customPos.getContext(), R.color.white));
    snac.setActionTextColor(getResources().getColor(R.color.white));
    customPos = snac.getView();
    TextView setTxtGravity =
        (TextView) customPos.findViewById(com.google.android.material.R.id.snackbar_text);
    setTxtGravity.setTextAlignment(customPos.TEXT_ALIGNMENT_CENTER);
    snac.show();
  }

  public void offlineUpdate() {
    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
    intent.setType("*/*");
    startActivityForResult(intent, PICK_FILE);
  }

  private String importer(Uri uri) {
    BufferedReader reader = null;
    StringBuilder builder = new StringBuilder();
    try {
      reader = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri)));

      String line = "";
      while ((line = reader.readLine()) != null) {
        builder.append(line);
      }
      reader.close();
    } catch (IOException e) {
      e.printStackTrace();
    }
    return builder.toString();
  }

  public void startOrStopTunnel(Activity activity) {
    if (SkStatus.isTunnelActive()) {
      SharedPreferences prefs = mConfig.getPrefsPrivate();
      TunnelManagerHelper.stopSocksHttp(activity);
      V2RayController.stop(activity);
    } else {
      if (isCustomServerSelected() && customConfigManager != null && customConfigManager.isExpired()) {
        Toast.makeText(this, "Custom Config (.idl) sudah kadaluarsa!", Toast.LENGTH_LONG).show();
        return;
      }
      DialogFragment LogLog = new DrawerLog();
      LogLog.show(getSupportFragmentManager(), "Log");
      launchVPN();
    }
  }

  private void launchVPN() {
    Intent intent = VpnService.prepare(this);

    if (intent != null) {
      SkStatus.updateStateString(
          "USER_VPN_PERMISSION",
          "",
          R.string.state_user_vpn_permission,
          ConnectionStatus.LEVEL_WAITING_FOR_USER_INPUT);
      try {
        startActivityForResult(intent, START_VPN_PROFILE);
      } catch (ActivityNotFoundException ane) {
        SkStatus.logError(R.string.no_vpn_support_image);
      }
    } else {
      onActivityResult(START_VPN_PROFILE, Activity.RESULT_OK, null);
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == PICK_IDL_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
      importIdlFromUri(data.getData());
      return;
    }
    if (requestCode == PICK_FILE) {
      if (resultCode == RESULT_OK) {
        try {
          Uri uri = data.getData();
          if (uri != null && uri.toString().toLowerCase().endsWith(".idl")) {
            importIdlFromUri(uri);
            return;
          }
          String intentData = importer(uri);
          if (intentData.startsWith("IDLVPN_CFG_V1:")) {
            importIdlFromUri(uri);
            return;
          }
          File file = new File(getFilesDir(), "Config.json");
          OutputStream out = new FileOutputStream(file);
          out.write(intentData.getBytes());
          out.flush();
          out.close();
          restart_app();
        } catch (IOException e) {
          e.printStackTrace();
        }
      }
    }
    if (requestCode == START_VPN_PROFILE) {
      if (resultCode == Activity.RESULT_OK) {
        SharedPreferences prefs = mConfig.getPrefsPrivate();

        if (!TunnelUtils.isNetworkOnline(this)) {
          Toast.makeText(
                  getApplicationContext(), "Tidak Ada Koneksi Internet !", Toast.LENGTH_SHORT)
              .show();
        } else {
          String rawInput = getEffectiveAccountInput();

          if (V2RayParser.isV2RayLink(rawInput)) {
            try {
              int selectedPos = serverSpinner.getSelectedItemPosition();
              JSONObject selectedServer =
                  (selectedPos >= 0 && selectedPos < serverList.size())
                      ? serverList.get(selectedPos)
                      : config.getServersArray().getJSONObject(selectedPos);

              SkStatus.logInfo("Memulai V2Ray Core...");
              boolean v2Started = V2RayController.start(this, rawInput, selectedServer);

              if (v2Started) {
                prefs.edit().putString(Settings.PORTA_LOCAL_KEY, String.valueOf(V2RayController.LOCAL_SOCKS_PORT)).apply();

                mHandler.postDelayed(new Runnable() {
                  @Override
                  public void run() {
                    TunnelManagerHelper.startSocksHttp(MainActivity.this);
                  }
                }, 800);
              } else {
                SkStatus.logError("Gagal menyusun konfigurasi V2Ray JSON");
                Toast.makeText(this, "Gagal merakit konfigurasi V2Ray!", Toast.LENGTH_SHORT).show();
              }
            } catch (Exception e) {
              e.printStackTrace();
              SkStatus.logError("Error V2Ray: " + e.getMessage());
              Toast.makeText(this, "Error membaca server spinner: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
          } else {
            TunnelManagerHelper.startSocksHttp(this);
          }
        }
      }
    }
  }

  public void setStarterButton(Button starterButton, Activity activity) {
    String state = SkStatus.getLastState();
    boolean isRunning = SkStatus.isTunnelActive();

    if (starterButton != null) {
      int resId;

      SharedPreferences prefsPrivate = new Settings(activity).getPrefsPrivate();

      if (ConfigParser.isValidadeExpirou(prefsPrivate.getLong(Settings.CONFIG_VALIDADE_KEY, 0))) {
        resId = R.string.expired;
        starterButton.setEnabled(false);

        if (isRunning) {
          startOrStopTunnel(activity);
        }
      } else if (prefsPrivate.getBoolean(Settings.BLOQUEAR_ROOT_KEY, false)
          && ConfigParser.isDeviceRooted(activity)) {
        resId = R.string.blocked;
        starterButton.setEnabled(false);

        Toast.makeText(getApplicationContext(), "Root Detected !", Toast.LENGTH_SHORT).show();

        if (isRunning) {
          startOrStopTunnel(activity);
        }
      } else if (SkStatus.SSH_INICIANDO.equals(state)) {
        resId = R.string.stop;
        starterButton.setEnabled(false);
      } else if (SkStatus.SSH_PARANDO.equals(state)) {
        resId = R.string.state_stopping;
        starterButton.setEnabled(false);
        StatisticGraphData.getStatisticData().getDataTransferStats().stop();
      } else {
        resId = isRunning ? R.string.stop : R.string.start;
        starterButton.setEnabled(true);
      }
    }
  }

  @Override
  public void onPostCreate(Bundle savedInstanceState, PersistableBundle persistentState) {
    super.onPostCreate(savedInstanceState, persistentState);
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
  }

  private boolean isMostrarSenha = false;

  @Override
  public void onClick(View p1) {
    switch (p1.getId()) {
      case R.id.activity_starterButtonMain:
        doSaveData();
        loadServerData();
        Sserver();
        startOrStopTunnel(this);
        mShown = false;
        mShown2 = false;
        break;

      case R.id.sptr:
        DialogFragment loglog = new DrawerLog();
        loglog.show(getSupportFragmentManager(), "Log");
        break;

      case R.id.owner:
        String urlOwner = "https://wa.me/+6282337977057";
        Intent ownerIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(urlOwner));
        ownerIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(Intent.createChooser(ownerIntent, getText(R.string.open_with)));
        break;

      case R.id.whatsapp:
        String urlWhatsapp = "https://chat.whatsapp.com/K7ZhIHwm1AQ7CBjBZVV1EZ";
        Intent whatsappIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(urlWhatsapp));
        whatsappIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(Intent.createChooser(whatsappIntent, getText(R.string.open_with)));
        break;

      case R.id.telegram:
        String urlTelegram = "https://t.me/idlvpn";
        Intent telegramIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(urlTelegram));
        telegramIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(Intent.createChooser(telegramIntent, getText(R.string.open_with)));
        break;

      case R.id.activity_mainInputShowPassImageButton:
        isMostrarSenha = !isMostrarSenha;
        if (isMostrarSenha) {
          SharedPreferences prefs = mConfig.getPrefsPrivate();
          if (inputPwPass != null) {
            inputPwPass.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
          }
          if (inputPwShowPass != null) {
            inputPwShowPass.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.show1));
          }
        } else {
          SharedPreferences prefs = mConfig.getPrefsPrivate();
          if (inputPwPass != null) {
            inputPwPass.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
          }
          if (inputPwShowPass != null) {
            inputPwShowPass.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.show2));
          }
        }
        break;

      default:
        break;
    }
  }

  @Override
  public void onCheckedChanged(CompoundButton p1, boolean p2) {
    SharedPreferences prefs = mConfig.getPrefsPrivate();
    SharedPreferences.Editor edit = prefs.edit();

    switch (p1.getId()) {
      case R.id.activity_mainCustomPayloadSwitch:
        edit.putBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, !p2);
        break;
    }

    edit.apply();
    doSaveData();
  }

  private void vip() {
    LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    View inflate = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builer = new AlertDialog.Builder(this);
    builer.setView(inflate);
    ImageView iv = inflate.findViewById(R.id.icon);
    TextView title = inflate.findViewById(R.id.title);
    TextView ms = inflate.findViewById(R.id.message);
    TextView bubu = inflate.findViewById(R.id.positiveTxt);
    iv.setImageResource(R.drawable.vip);
    title.setText(
        "ADMIN GROUP\nIDL VPN\n\nIDLVPN Premium™\n\nAwy_\nYainudin Syahrul Hidayat\nEga Saputra\nY༙྇O༙྇U༙྇ ༙྇A༙྇R༙྇E༙྇ ༙྇F༙྇R༙྇E༙྇E༙྇\nN҉҉s҉҉\nNaura Engineer\nDragon Emperor\nAndyyudha Store\nK.N.C\nYINN STORE\nK.E.V.I.N");
    bubu.setText(Html.fromHtml("<strong><a href='https://wa.me/+6282337977057'>GO IT"));
    final AlertDialog alert = builer.create();
    alert.setCanceledOnTouchOutside(false);
    alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    alert.getWindow().setGravity(Gravity.CENTER);
    alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    alert.show();
    bubu.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            try {
              alert.dismiss();
            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });

    alert.show();
  }

  @Override
  public void updateState(
      final String state,
      String msg,
      int localizedResId,
      final ConnectionStatus level,
      Intent intent) {
    mHandler.post(
        new Runnable() {
          @Override
          public void run() {
            doUpdateLayout();
            if (SkStatus.isTunnelActive()) {
              if (level.equals(ConnectionStatus.LEVEL_CONNECTED)) {
                if (!mShown) {
                  Toast.makeText(getApplicationContext(), "Connected", Toast.LENGTH_SHORT).show();
                  mShown = true;
                }
                status.setText("STOP");
                status.setTextColor(Color.parseColor("#FFFFFF"));
                status.setBackgroundResource(R.drawable.bg_power_ring_connected);
                TextView tvPill = findViewById(R.id.tvStatusPill);
                if (tvPill != null) { tvPill.setText("Connected"); tvPill.setTextColor(Color.parseColor("#00E5FF")); }
                android.widget.Chronometer cm = findViewById(R.id.cmTimer); if (cm != null && cm.getTag() == null) { cm.setBase(android.os.SystemClock.elapsedRealtime()); cm.start(); cm.setTag("running"); }
              }
              if (level.equals(ConnectionStatus.LEVEL_NOTCONNECTED)) {
                status.setText("START");
                status.setBackgroundResource(R.drawable.bg_power_ring_idle);
                TextView tvPillDisc = findViewById(R.id.tvStatusPill);
                if (tvPillDisc != null) { tvPillDisc.setText("Disconnected"); tvPillDisc.setTextColor(Color.WHITE); }
                android.widget.Chronometer cmStop = findViewById(R.id.cmTimer); if (cmStop != null) { cmStop.stop(); cmStop.setBase(android.os.SystemClock.elapsedRealtime()); cmStop.setTag(null); }
              }
              if (level.equals(ConnectionStatus.LEVEL_CONNECTING_SERVER_REPLIED)) {
                status.setText(R.string.state_auth);
              }
              if (level.equals(ConnectionStatus.LEVEL_CONNECTING_NO_SERVER_REPLY_YET)) {
                status.setText(R.string.state_connecting);
                status.setTextColor(Color.parseColor("#FFFFFF"));
              }
              if (level.equals(ConnectionStatus.UNKNOWN_LEVEL)) {
                if (!mShown2) {
                  Toast.makeText(getApplicationContext(), "Disconnect", Toast.LENGTH_SHORT).show();
                  mShown2 = true;
                }
                status.setText("START");
                status.setBackgroundResource(R.drawable.bg_power_ring_idle);
                TextView tvPillDisc = findViewById(R.id.tvStatusPill);
                if (tvPillDisc != null) { tvPillDisc.setText("Disconnected"); tvPillDisc.setTextColor(Color.WHITE); }
                android.widget.Chronometer cmStop = findViewById(R.id.cmTimer); if (cmStop != null) { cmStop.stop(); cmStop.setBase(android.os.SystemClock.elapsedRealtime()); cmStop.setTag(null); }
                status.setTextColor(Color.parseColor("#FFFFFF"));
              }
            }
            if (level.equals(ConnectionStatus.LEVEL_NONETWORK)) {
              status.setText("START");
                status.setBackgroundResource(R.drawable.bg_power_ring_idle);
                TextView tvPillDisc = findViewById(R.id.tvStatusPill);
                if (tvPillDisc != null) { tvPillDisc.setText("Disconnected"); tvPillDisc.setTextColor(Color.WHITE); }
                android.widget.Chronometer cmStop = findViewById(R.id.cmTimer); if (cmStop != null) { cmStop.stop(); cmStop.setBase(android.os.SystemClock.elapsedRealtime()); cmStop.setTag(null); }
            }
            if (level.equals(ConnectionStatus.LEVEL_AUTH_FAILED)) {
              status.setText("START");
                status.setBackgroundResource(R.drawable.bg_power_ring_idle);
                TextView tvPillDisc = findViewById(R.id.tvStatusPill);
                if (tvPillDisc != null) { tvPillDisc.setText("Disconnected"); tvPillDisc.setTextColor(Color.WHITE); }
                android.widget.Chronometer cmStop = findViewById(R.id.cmTimer); if (cmStop != null) { cmStop.stop(); cmStop.setBase(android.os.SystemClock.elapsedRealtime()); cmStop.setTag(null); }
            }
          }
        });

    switch (state) {
      case SkStatus.SSH_CONECTADO:
        break;
    }
  }

  private BroadcastReceiver mActivityReceiver =
      new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
          String action = intent.getAction();
          if (action == null) return;

          if (action.equals(UPDATE_VIEWS) && !isFinishing()) {
            doUpdateLayout();
          }
        }
      };

  @Override
  public void onBackPressed() {
    showExitDialog();
  }

  public void showExitDialog() {
    new AlertDialog.Builder(this)
        .setTitle("Attention")
        .setMessage("Do you want to exit?")
        .setPositiveButton(
            "Exit",
            new DialogInterface.OnClickListener() {
              @Override
              public void onClick(DialogInterface dialog, int which) {
                finish();
              }
            })
        .setNegativeButton(
            "Minimize",
            new DialogInterface.OnClickListener() {
              @Override
              public void onClick(DialogInterface dialog, int which) {
                Intent startMain = new Intent(Intent.ACTION_MAIN);
                startMain.addCategory(Intent.CATEGORY_HOME);
                startMain.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(startMain);
              }
            })
        .show();
  }

  public void settings(View v) {
    Intent intentSettings = new Intent(MainActivity.this, ConfigGeralActivity.class);
    startActivity(intentSettings);
  }

  @Override
  public void onResume() {
    super.onResume();

    SharedPreferences sPrefs = mConfig.getPrefsPrivate();
    int server = sPrefs.getInt("LastSelectedServer", 0);
    if (server >= serverList.size()) {
      server = 0;
    }
    serverSpinner.setSelection(server);
    updateCustomEditButtonVisibility();

    SkStatus.addStateListener(this);

    new Timer()
        .schedule(
            new TimerTask() {
              @Override
              public void run() {
                runOnUiThread(
                    new Runnable() {
                      @Override
                      public void run() {
                        updateHeaderCallback();
                      }
                    });
              }
            },
            0,
            1000);
  }

  @Override
  protected void onPause() {
    super.onPause();
    doSaveData();
    SkStatus.removeStateListener(this);
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();

    SharedPreferences prefs = mConfig.getPrefsPrivate();
    SharedPreferences.Editor edit = prefs.edit();
    int server = serverSpinner.getSelectedItemPosition();
    edit.putInt("LastSelectedServer", server);
    edit.apply();
  }

  public static void updateMainViews(Context context) {
    Intent updateView = new Intent(UPDATE_VIEWS);
    LocalBroadcastManager.getInstance(context).sendBroadcast(updateView);
  }

  private void walangLaman() {
    LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    View inflate = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builer = new AlertDialog.Builder(this);
    builer.setView(inflate);
    ImageView iv = inflate.findViewById(R.id.icon);
    TextView title = inflate.findViewById(R.id.title);
    TextView ms = inflate.findViewById(R.id.message);
    TextView bubu = inflate.findViewById(R.id.positiveTxt);
    iv.setImageResource(R.drawable.ic_help_circle);
    title.setText("Help");
    ms.setText(
        "If you are connected to but no internet data connection please go to menu,settings and enable DNS Forwarder then try to connect\n\nIf enabling DNS Forwarder still no internet data connection try again to Disable DNS Forwarder and start to connect");
    bubu.setText("Got It");
    final AlertDialog alert = builer.create();
    alert.setCanceledOnTouchOutside(false);
    alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    alert.getWindow().setGravity(Gravity.CENTER);
    alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    alert.show();
    bubu.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            try {
              alert.dismiss();
            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });

    alert.show();
  }

  private void Changelogs() {
    LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    View inflate = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builer = new AlertDialog.Builder(this);
    builer.setView(inflate);
    ImageView iv = inflate.findViewById(R.id.icon);
    TextView title = inflate.findViewById(R.id.title);
    TextView ms = inflate.findViewById(R.id.message);
    TextView bubu = inflate.findViewById(R.id.positiveTxt);
    iv.setImageResource(R.drawable.ic_bell_ring);
    title.setText("Notifications");
    ms.setText(this.config.geNote());
    bubu.setText("Close");
    final AlertDialog alert = builer.create();
    alert.setCanceledOnTouchOutside(false);
    alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    alert.getWindow().setGravity(Gravity.CENTER);
    alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    alert.show();
    bubu.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View v) {
            try {
              alert.dismiss();
            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });

    alert.show();
  }

  private void clearz() {
    nops = new SweetAlertDialog(MainActivity.this, SweetAlertDialog.WARNING_TYPE);
    nops.setTitleText("Warning !!");
    nops.setContentText("Are you sure to clear application data including config updates?");
    nops.setCancelText("CANCEL");
    nops.setConfirmText("YES");
    nops.showCancelButton(true);
    nops.setCancelClickListener(
        new SweetAlertDialog.OnSweetClickListener() {
          @Override
          public void onClick(SweetAlertDialog sDialog) {
            nops.cancel();
          }
        });
    nops.setConfirmClickListener(
        new SweetAlertDialog.OnSweetClickListener() {
          @Override
          public void onClick(SweetAlertDialog sDialog) {
            sDialog.dismissWithAnimation();
            try {
              if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
                android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(android.content.Context.ACTIVITY_SERVICE);
                if (am != null) {
                  am.clearApplicationUserData();
                  return;
                }
              }

              android.content.SharedPreferences prefs = android.preference.PreferenceManager.getDefaultSharedPreferences(MainActivity.this);
              prefs.edit().clear().commit();

              getSharedPreferences("com.idlvpn.premium_preferences", android.content.Context.MODE_PRIVATE).edit().clear().commit();

              android.content.Intent intent = getBaseContext().getPackageManager()
                  .getLaunchIntentForPackage(getBaseContext().getPackageName());
              if (intent != null) {
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
              }
              finish();
              Runtime.getRuntime().exit(0);

            } catch (Exception e) {
              e.printStackTrace();
            }
          }
        });
    nops.show();
  }

  public void Changelogs1(View v) {
    this.nops = new SweetAlertDialog(MainActivity.this, SweetAlertDialog.SUCCESS_TYPE);
    this.nops.setTitleText("Message");
    this.nops.setContentText(this.config.geNote());
    this.nops.show();
  }

  public void offlinez(View v) {
    drawerLayout.openDrawer(GravityCompat.START);
  }

  private String getIpAddress() {
    ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
    NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
    if (activeNetwork != null) {
      if (activeNetwork.getType() == ConnectivityManager.TYPE_WIFI) {
        return getWifiIpAddress();
      } else if (activeNetwork.getType() == ConnectivityManager.TYPE_MOBILE) {
        return getMobileIpAddress();
      }
    }
    return null;
  }

  private String getWifiIpAddress() {
    WifiManager wifiManager =
        (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    WifiInfo wifiInfo = wifiManager.getConnectionInfo();
    int ipAddress = wifiInfo.getIpAddress();

    return String.format(
        "%d.%d.%d.%d",
        (ipAddress & 0xff),
        (ipAddress >> 8 & 0xff),
        (ipAddress >> 16 & 0xff),
        (ipAddress >> 24 & 0xff));
  }

  private String getMobileIpAddress() {
    try {
      List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
      for (NetworkInterface intf : interfaces) {
        List<InetAddress> addrs = Collections.list(intf.getInetAddresses());
        for (InetAddress addr : addrs) {
          if (!addr.isLoopbackAddress()) {
            String sAddr = addr.getHostAddress();
            boolean isIPv4 = sAddr.indexOf(':') < 0;
            if (isIPv4) {
              return sAddr;
            }
          }
        }
      }
    } catch (Exception ignored) {
    }
    return null;
  }

  private void addDestinationPing() {
    final SharedPreferences defaultSharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(this);
    View inflate = LayoutInflater.from(this).inflate(R.layout.pinger, null);
    AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.RoundedDialogStyle);
    builder.setView(inflate);

    Button button = inflate.findViewById(R.id.pingerku_cancel);
    Button button2 = inflate.findViewById(R.id.pingerku_save);
    final EditText editText = inflate.findViewById(R.id.fragment_destination_pinger);
    editText.setText(defaultSharedPreferences.getString(Settings.PINGER, ""));

    builder.setCancelable(false);
    final AlertDialog dialog = builder.create();
    dialog.show();

    Objects.requireNonNull(dialog.getWindow())
        .setLayout(
            (int)
                (getResources().getDisplayMetrics().widthPixels
                    * 0.9),
            ViewGroup.LayoutParams.WRAP_CONTENT);

    button2.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View view) {
            if (editText.getText().toString().isEmpty()) {
              defaultSharedPreferences.edit().remove(Settings.PINGER).apply();
            } else {
              defaultSharedPreferences
                  .edit()
                  .putString(Settings.PINGER, editText.getText().toString().trim())
                  .apply();
            }
            dialog.dismiss();
          }
        });

    button.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View view) {
            dialog.dismiss();
          }
        });
  }

  public void addDnsDialog() {
    final SharedPreferences defaultSharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(this);
    View inflate = LayoutInflater.from(this).inflate(R.layout.custom_dns, (ViewGroup) null);
    AlertDialog.Builder builder = new AlertDialog.Builder(this);
    builder.setView(inflate);
    Button button = (Button) inflate.findViewById(R.id.dnsku_cancel);
    Button button2 = (Button) inflate.findViewById(R.id.dnsku_save);
    final EditText editText = (EditText) inflate.findViewById(R.id.fragment_primary_dns);
    editText.setText(defaultSharedPreferences.getString(Settings.DNSRESOLVER_KEY1, ""));
    final EditText editText2 = (EditText) inflate.findViewById(R.id.fragment_secondary_dns);
    editText2.setText(defaultSharedPreferences.getString(Settings.DNSRESOLVER_KEY2, ""));
    builder.setCancelable(false);
    final AlertDialog create = builder.create();
    create.show();
    create.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 1.0d), -2);
    button2.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View view) {
            if (editText.getText().toString().isEmpty()
                || editText2.getText().toString().isEmpty()) {
              defaultSharedPreferences.edit().remove(Settings.DNSRESOLVER_KEY1).apply();
              defaultSharedPreferences.edit().remove(Settings.DNSRESOLVER_KEY2).apply();
            } else {
              defaultSharedPreferences
                  .edit()
                  .putString(Settings.DNSRESOLVER_KEY1, editText.getText().toString())
                  .apply();
              defaultSharedPreferences
                  .edit()
                  .putString(Settings.DNSRESOLVER_KEY2, editText2.getText().toString())
                  .apply();
            }

            create.dismiss();
          }
        });
    button.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View view) {
            create.dismiss();
          }
        });
  }

  public void addUdpgwDialog() {
    final SharedPreferences defaultSharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(this);
    View inflate = LayoutInflater.from(this).inflate(R.layout.custom_udpgw, (ViewGroup) null);
    AlertDialog.Builder builder = new AlertDialog.Builder(this);
    builder.setView(inflate);
    Button button = (Button) inflate.findViewById(R.id.btnSaveUdpgw);
    final EditText editText = (EditText) inflate.findViewById(R.id.cusUdpgw);
    editText.setText(
        defaultSharedPreferences.getString(Settings.UDPRESOLVER_KEY, "").replace("127.0.0.1:", ""));
    builder.setCancelable(false);
    final AlertDialog create = builder.create();
    create.show();
    create.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 1d), -2);
    button.setOnClickListener(
        new View.OnClickListener() {
          @Override
          public void onClick(View view) {
            if (!editText.getText().toString().isEmpty()) {
              SharedPreferences.Editor edit = defaultSharedPreferences.edit();
              edit.putString(Settings.UDPRESOLVER_KEY, "127.0.0.1:" + editText.getText().toString())
                  .apply();
            } else {
              defaultSharedPreferences.edit().remove(Settings.UDPRESOLVER_KEY).apply();
            }
            create.dismiss();
          }
        });
    ((Button) inflate.findViewById(R.id.btnCancelUdpgw))
        .setOnClickListener(
            new View.OnClickListener() {
              @Override
              public void onClick(View view) {
                create.dismiss();
              }
            });
  }
}
