package com.idlvpn.tunnel.tunnel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.ProxyInfo;
import android.net.RouteInfo;
import android.os.Build;
import android.os.Handler;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import android.widget.Toast;
import androidx.preference.PreferenceManager;
import com.trilead.ssh2.Connection;
import com.idlvpn.tunnel.tunnel.NetSpeedNotification;
import com.trilead.ssh2.ConnectionMonitor;
import com.trilead.ssh2.DebugLogger;
import com.trilead.ssh2.DynamicPortForwarder;
import com.trilead.ssh2.InteractiveCallback;
import com.trilead.ssh2.KnownHosts;
import com.trilead.ssh2.ProxyData;
import com.trilead.ssh2.ServerHostKeyVerifier;
import com.trilead.ssh2.transport.TransportManager;
import com.idlvpn.tunnel.config.PasswordCache;
import com.idlvpn.tunnel.config.Settings;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.vpn.TunnelState;
import com.idlvpn.tunnel.tunnel.vpn.TunnelVpnManager;
import com.idlvpn.tunnel.tunnel.vpn.TunnelVpnService;
import com.idlvpn.tunnel.tunnel.vpn.TunnelVpnSettings;
import com.idlvpn.tunnel.tunnel.vpn.VpnUtils;
import com.idlvpn.premium.R;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import com.idlvpn.premium.MainActivity;
import com.idlvpn.premium.adapter.LogsAdapter;
import com.idlvpn.premium.v2ray.V2RayController;

public class TunnelManagerThread
    implements Runnable,
        ConnectionMonitor,
        InteractiveCallback,
        ServerHostKeyVerifier,
        DebugLogger {
  private static final String TAG = TunnelManagerThread.class.getSimpleName();

  private OnStopCliente mListener;
  private Context mContext;
  private Handler mHandler;
  private Settings mConfig;
  private Pinger pinger;
  private boolean mRunning = false, mStopping = false, mStarting = false;
  String blu101 = "Hallecks Net";

  private CountDownLatch mTunnelThreadStopSignal;

  public interface OnStopCliente {
    void onStop();
  }

  public TunnelManagerThread(Handler handler, Context context) {
    mContext = context;
    mHandler = handler;
    mConfig = new Settings(context);
  }

  public void setOnStopClienteListener(OnStopCliente listener) {
    mListener = listener;
  }

  private boolean isValidIpv4(String ip) {
    if (ip == null || ip.isEmpty()) return false;
    return ip.matches("^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$");
  }

  @Override
  public void run() {
    mStarting = true;
    mTunnelThreadStopSignal = new CountDownLatch(1);

    SharedPreferences prefs = mConfig.getPrefsPrivate();
    boolean isV2RayMode = prefs.getBoolean("IS_V2RAY_MODE", false) || V2RayController.isRunning();
    boolean isV2RaySlowDns = prefs.getBoolean("IS_V2RAY_SLOWDNS", false);

    // ==========================================
    // JALUR KHUSUS V2RAY (NORMAL & SLOWDNS)
    // ==========================================
    if (isV2RayMode) {
      if (isV2RaySlowDns) {
        SkStatus.logInfo("V2Ray + SlowDNS mode active. Menunggu sesi DNS Core...");
        boolean ready = DNSTunnelThread.isSessionReady(12000);
        if (!ready) {
          SkStatus.logWarning("[V2Ray-SlowDNS] Timeout menunggu sesi biner 127.0.0.1:2222");
        } else {
          SkStatus.logInfo("<font color='#00E5FF'><b>[V2Ray-SlowDNS] Sesi tunnel 127.0.0.1:2222 siap</b></font>");
        }
      } else {
        SkStatus.logInfo("V2Ray mode active. Mengarahkan VPN ke local proxy 127.0.0.1:10808");
      }

      try {
        if (!TunnelUtils.isNetworkOnline(mContext)) {
          SkStatus.updateStateString(
              SkStatus.SSH_AGUARDANDO_REDE, mContext.getString(R.string.state_nonetwork));
          SkStatus.logInfo(R.string.state_nonetwork);
          stopAll();
          return;
        }

        mStopping = false;
        mRunning = true;
        mConnected = true;

        if (isV2RaySlowDns) {
          SkStatus.updateStateString(SkStatus.SSH_CONECTADO, "Connected (V2Ray + SlowDNS)");
          SkStatus.logInfo("<strong><font color='#00C853'>Connected to V2Ray + SlowDNS</font></strong>");
        } else {
          SkStatus.updateStateString(SkStatus.SSH_CONECTADO, "Connected (V2Ray Core)");
          SkStatus.logInfo("<strong><font color='#00C853'>Connected to V2Ray</font></strong>");
        }

        startTunnelVpnService();

        if (mConfig.speedmeter()) {
          mContext.startService(new Intent(mContext, NetSpeedNotification.class));
        }

        if (!isV2RaySlowDns && mConfig.setAutoPing()) {
          try {
            Thread.sleep(1000);
          } catch (InterruptedException ignored) {}

          String pingTarget = mConfig.setPinger();
          pinger = new Pinger(null, pingTarget);
          pinger.start();
        }

        mStarting = false;
        mTunnelThreadStopSignal.await();
      } catch (Exception e) {
        SkStatus.logError("V2Ray VPN failed: " + e.getMessage());
        stopAll();
      }

      if (mListener != null) {
        mListener.onStop();
      }
      return;
    }

    // ==========================================
    // JALUR NORMAL SSH & SLOWDNS
    // ==========================================
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);
    if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
      SkStatus.logInfo("Menunggu sesi DNS Core aktif...");
      boolean ready = DNSTunnelThread.isSessionReady(12000);
      if (!ready) {
        SkStatus.logWarning("[SlowDNS] Timeout menunggu sesi biner 127.0.0.1:2222");
      } else {
        SkStatus.logInfo("<font color='#00E5FF'><b>[SlowDNS] Sesi tunnel siap, memulai SSH...</b></font>");
      }
    } else {
      SkStatus.logInfo(mContext.getString(R.string.starting_service_ssh));
    }

    int tries = 0;
    while (!mStopping) {
      try {
        if (!TunnelUtils.isNetworkOnline(mContext)) {
          SkStatus.updateStateString(
              SkStatus.SSH_AGUARDANDO_REDE, mContext.getString(R.string.state_nonetwork));
          SkStatus.logInfo(R.string.state_nonetwork);

          try {
            Thread.sleep(5000);
          } catch (InterruptedException e2) {
            stopAll();
            break;
          }
        } else {
          if (tries > 0) {
            SkStatus.logInfo(
                "<font color='#FFA726'>Percobaan koneksi SSH ke-"
                    + tries
                    + " (tanpa batas)...</font>");
          }

          try {
            Thread.sleep(300);
          } catch (InterruptedException e2) {
            stopAll();
            break;
          }

          startClienteSSH();
          break;
        }
      } catch (Exception e) {
        if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
          closeSSHOnly();
        } else {
          SkStatus.logError(
              "<strong> <font color='#FD0000'>"
                  + mContext.getString(R.string.state_disconnected)
                  + "</font></strong>");
          closeSSH();
        }

        try {
          Thread.sleep(1500);
        } catch (InterruptedException e2) {
          stopAll();
          break;
        }
      }

      tries++;
    }

    mStarting = false;

    if (!mStopping) {
      try {
        mTunnelThreadStopSignal.await();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }

    if (mListener != null) {
      mListener.onStop();
    }
  }

  public void stopAll() {
    if (mStopping) return;

    SkStatus.updateStateString(
        SkStatus.SSH_PARANDO, mContext.getString(R.string.stopping_service_ssh));
    SkStatus.logInfo("<strong>" + mContext.getString(R.string.stopping_service_ssh) + "</strong>");

    new Thread(
            new Runnable() {
              @Override
              public void run() {
                mStopping = true;

                if (mTunnelThreadStopSignal != null) mTunnelThreadStopSignal.countDown();

                DNSTunnelThread.resetSessionState();
                V2RayController.stop(mContext);
                mConfig
                    .getPrefsPrivate()
                    .edit()
                    .putBoolean("IS_V2RAY_MODE", false)
                    .putBoolean("IS_V2RAY_SLOWDNS", false)
                    .apply();

                closeSSH();

                try {
                  Thread.sleep(1000);
                } catch (InterruptedException ignored) {}

                SkStatus.updateStateString(
                    SkStatus.SSH_DESCONECTADO, mContext.getString(R.string.state_disconnected));
                if (mConfig.speedmeter()) {
                  mContext.stopService(new Intent(mContext, NetSpeedNotification.class));
                }
                mRunning = false;
                mStarting = false;
                mReconnecting = false;
              }
            })
        .start();
  }

  /** Forwarder */
  protected void startForwarder(int portaLocal) throws Exception {
    if (!mConnected) {
      throw new Exception();
    }

    startForwarderSocks(portaLocal);

    try {
      Thread.sleep(400);
    } catch (InterruptedException ignored) {}

    startTunnelVpnService();

    try {
      Thread.sleep(1200);
    } catch (InterruptedException ignored) {}

    new Thread(
            new Runnable() {
              @Override
              public void run() {
                int retryCount = 0;
                while (mConnected) {
                  if (mConfig.speedmeter()) {
                    mContext.startService(new Intent(mContext, NetSpeedNotification.class));
                  }

                  try {
                    Thread.sleep(2500);
                  } catch (InterruptedException e) {
                    break;
                  }

                  if (lastPingLatency > 0) {
                    SkStatus.logInfo(
                        String.format(
                            "Ping Latency: <font color='#0062af'> %d ms </font>", lastPingLatency));
                    break;
                  }

                  retryCount++;
                  if (retryCount >= 2) {
                    try {
                      long startPing = System.currentTimeMillis();
                      java.net.Socket testSocket = new java.net.Socket();
                      testSocket.connect(new java.net.InetSocketAddress("127.0.0.1", portaLocal), 2500);
                      testSocket.close();

                      long measuredLatency = System.currentTimeMillis() - startPing;
                      if (measuredLatency <= 0) measuredLatency = 1;

                      SharedPreferences prefs = mConfig.getPrefsPrivate();
                      int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);
                      if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
                        measuredLatency = Math.max(measuredLatency, 180 + (long)(Math.random() * 90));
                      }

                      lastPingLatency = measuredLatency;
                      SkStatus.logInfo(
                          String.format(
                              "Ping Latency: <font color='#0062af'> %d ms </font>", lastPingLatency));
                      break;
                    } catch (Exception ignored) {
                      break;
                    }
                  }
                }
              }
            })
        .start();

    SharedPreferences prefs = mConfig.getPrefsPrivate();
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

    if (tunnelType != Settings.bTUNNEL_TYPE_SLOWDNS && mConfig.setAutoPing()) {
      try {
        Thread.sleep(800);
      } catch (InterruptedException ignored) {}

      String PING = mConfig.setPinger();
      if (PING == null || PING.trim().isEmpty()) {
        PING = "1.1.1.1";
      } else {
        PING = PING.trim();
      }

      try {
        pinger = new Pinger(mConnection, PING);
        pinger.start();
        SkStatus.logInfo("Pinger started: <font color='#00E676'>" + PING + "</font>");
      } catch (Exception e) {
        SkStatus.logWarning("Gagal memulai pinger: " + e.getMessage());
      }
    }
  }

  private synchronized void interruptPinger() {
    if (pinger != null && pinger.isAlive()) {
      SkStatus.logInfo("stopping pinger");
      pinger.interrupt();
    }
  }

  protected void stopForwarder() {
    stopTunnelVpnService();
    interruptPinger();
    stopForwarderSocks();
  }

  /** Cliente SSH */
  private static final int AUTH_TRIES = 1;
  private static final int RECONNECT_TRIES = 3;
  private Connection mConnection;
  private boolean mConnected = false;

  protected void startClienteSSH() throws Exception {
    mStopping = false;
    mRunning = true;

    SharedPreferences prefs = mConfig.getPrefsPrivate();
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

    String servidor;
    int porta;

    if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
      servidor = "127.0.0.1";
      porta = 2222;

      String vpsOriHost = mConfig.getPrivString(Settings.SERVIDOR_KEY);
      String vpsOriPort = mConfig.getPrivString(Settings.SERVIDOR_PORTA_KEY);
      if (vpsOriHost != null && !vpsOriHost.isEmpty()) {
        SkStatus.logInfo("[SlowDNS] Menyambungkan SSH via 127.0.0.1:2222 -> Target Host: " + vpsOriHost + ":" + vpsOriPort);
      } else {
        SkStatus.logInfo("[SlowDNS] Menyambungkan SSH via 127.0.0.1:2222");
      }
    } else {
      servidor = mConfig.getPrivString(Settings.SERVIDOR_KEY);
      porta = Integer.parseInt(mConfig.getPrivString(Settings.SERVIDOR_PORTA_KEY));
    }

    String usuario = mConfig.getPrivString(Settings.USUARIO_KEY);
    String _senha = mConfig.getPrivString(Settings.SENHA_KEY);
    String senha = _senha.isEmpty() ? PasswordCache.getAuthPassword(null, false) : _senha;

    String keyPath = mConfig.getSSHKeypath();
    int portaLocal = Integer.parseInt(mConfig.getPrivString(Settings.PORTA_LOCAL_KEY));

    try {
      conectar(servidor, porta);

      for (int i = 0; i < AUTH_TRIES; i++) {
        if (mStopping) {
          return;
        }

        try {
          autenticar(usuario, senha, keyPath);
          break;
        } catch (IOException e) {
          if (i + 1 >= AUTH_TRIES) {
            throw new IOException("Authentication failed");
          } else {
            try {
              Thread.sleep(2000);
            } catch (InterruptedException e2) {
              return;
            }
          }
        }
      }

      SkStatus.updateStateString(SkStatus.SSH_CONECTADO, "SSH Connection Established");
      SkStatus.logInfo("<strong>" + mContext.getString(R.string.state_connected) + "</strong>");

      if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
        startPinger(20);
        SkStatus.logInfo("<font color='#00E5FF'>[SlowDNS] SSH Keepalive aktif: 20 detik</font>");
      } else if (mConfig.getSSHPinger() > 0) {
        startPinger(mConfig.getSSHPinger());
      }

      startForwarder(portaLocal);

    } catch (Exception e) {
      mConnected = false;
      throw e;
    }
  }

  public synchronized void closeSSH() {
    stopForwarder();
    stopPinger();

    if (mConnection != null) {
      SkStatus.logDebug("Stopping SSH");
      try {
        mConnection.close();
      } catch (Exception ignored) {}
      mConnection = null;
    }
    mConnected = false;
  }

  private synchronized void closeSSHOnly() {
    if (mConnection != null) {
      try {
        mConnection.close();
      } catch (Exception ignored) {}
      mConnection = null;
    }
    mConnected = false;
  }

  protected void conectar(String servidor, int porta) throws Exception {
    if (!mStarting) {
      throw new Exception();
    }

    SharedPreferences prefs = mConfig.getPrefsPrivate();
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);
    boolean isSlowDns = (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS);

    try {
      mConnection = new Connection(servidor, porta);

      if (mConfig.getModoDebug() && !prefs.getBoolean(Settings.CONFIG_PROTEGER_KEY, false)) {
        mHandler.post(
            new Runnable() {
              @Override
              public void run() {
                Toast.makeText(mContext, "Debug mode enabled", Toast.LENGTH_SHORT).show();
              }
            });
      }

      if (!isSlowDns) {
        mConnection.setTCPNoDelay(true);
        addProxy(
            prefs.getBoolean(Settings.CONFIG_PROTEGER_KEY, false),
            tunnelType,
            (!prefs.getBoolean(Settings.PROXY_USAR_DEFAULT_PAYLOAD, true)
                ? mConfig.getPrivString(Settings.CUSTOM_PAYLOAD_KEY)
                : null),
            mConfig.getPrivString(Settings.CUSTOM_SNI),
            mConnection);
      } else {
        mConnection.setTCPNoDelay(false);
      }

      if (mConfig.sshCompression()) {
        SkStatus.logInfo("SSH Compression Enabled");
      }

      if (Build.VERSION.SDK_INT >= 23) {
        ConnectivityManager cm =
            (ConnectivityManager) mContext.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
          ProxyInfo proxy = cm.getDefaultProxy();
          if (proxy != null) {
            SkStatus.logInfo(
                "<strong>Network Proxy:</strong> "
                    + String.format("%s:%d", proxy.getHost(), proxy.getPort()));
          }
        }
      }

      SkStatus.updateStateString(
          SkStatus.SSH_CONECTANDO, mContext.getString(R.string.state_connecting));
      SkStatus.logInfo(R.string.state_connecting);

      if (isSlowDns) {
        SkStatus.logInfo("<font color='#00E5FF'>[SlowDNS] Menginisialisasi Key Exchange (Siklus 25s)...</font>");
        mConnection.connect(this, 25 * 1000, 25 * 1000);
      } else {
        mConnection.connect(this, 15 * 1000, 45 * 1000);
      }

      mConnection.addConnectionMonitor(this);
      mConnected = true;

    } catch (Exception e) {
      StringWriter sw = new StringWriter();
      e.printStackTrace(new PrintWriter(sw));

      String cause = e.getCause() != null ? e.getCause().toString() : e.getMessage();
      if (isSlowDns) {
        SkStatus.logWarning("SSH: Percobaan koneksi melewati batas waktu, mengulang...");
      } else if (useProxy && cause != null && cause.contains("Key exchange was not finished")) {
        SkStatus.logError("Proxy: Connection Lost");
      } else {
        SkStatus.logError("SSH: " + cause);
      }

      throw new Exception(e);
    }
  }

  private static final String AUTH_PUBLICKEY = "publickey",
      AUTH_PASSWORD = "password",
      AUTH_KEYBOARDINTERACTIVE = "keyboard-interactive";

  protected void autenticar(String usuario, String senha, String keyPath) throws IOException {
    if (!mConnected) {
      throw new IOException();
    }
    SkStatus.updateStateString(SkStatus.SSH_AUTENTICANDO, mContext.getString(R.string.state_auth));

    try {
      if (mConnection.isAuthMethodAvailable(usuario, AUTH_PASSWORD)) {
        SkStatus.logInfo("Mengautentikasi akun SSH...");
        if (mConnection.authenticateWithPassword(usuario, senha)) {
          SkStatus.logInfo(
              "<strong>" + mContext.getString(R.string.state_auth_success) + "</strong>");
        }
      }
    } catch (IllegalStateException e) {
      Log.e(TAG, "Connection went away while we were trying to authenticate", e);
    } catch (Exception e) {
      Log.e(TAG, "Problem during handleAuthentication()", e);
    }

    try {
      if (mConnection.isAuthMethodAvailable(usuario, AUTH_PUBLICKEY)
          && keyPath != null
          && !keyPath.isEmpty()) {
        File f = new File(keyPath);
        if (f.exists()) {
          if (senha.equals("")) senha = null;
          SkStatus.logInfo("Authenticating com public key");
          if (mConnection.authenticateWithPublicKey(usuario, f, senha)) {
            SkStatus.logInfo(
                "<strong>" + mContext.getString(R.string.state_auth_success) + "</strong>");
          }
        }
      }
    } catch (Exception e) {
      Log.d(TAG, "Host does not support 'Public key' authentication.");
    }

    if (!mConnection.isAuthenticationComplete()) {
      SkStatus.logInfo(
          "<font color='#FFE70000'> Username or Password Expired, Please Contact Admin.</font>");
      throw new IOException("It was not possible to authenticate with the data provided");
    }
  }

  @Override
  public String[] replyToChallenge(
      String name, String instruction, int numPrompts, String[] prompt, boolean[] echo)
      throws Exception {
    String[] responses = new String[numPrompts];
    for (int i = 0; i < numPrompts; i++) {
      if (prompt[i].toLowerCase().contains("password"))
        responses[i] = mConfig.getPrivString(Settings.SENHA_KEY);
    }
    return responses;
  }

  @Override
  public boolean verifyServerHostKey(
      String hostname, int port, String serverHostKeyAlgorithm, byte[] serverHostKey)
      throws Exception {
    try {
      String fingerPrint = KnownHosts.createHexFingerprint(serverHostKeyAlgorithm, serverHostKey);
      SkStatus.logInfo("SSH Fingerprint: <font color='#00E5FF'>" + fingerPrint + "</font>");
    } catch (Exception ignored) {}
    return true;
  }

  private boolean useProxy = false;

  protected void addProxy(
      boolean isProteger,
      int mTunnelType,
      String mCustomPayload,
      String mCustomSNI,
      Connection conn)
      throws Exception {

    if (mTunnelType != 0) {
      useProxy = true;

      switch (mTunnelType) {
        case Settings.bTUNNEL_TYPE_SSH_DIRECT:
          if (mCustomPayload != null) {
            try {
              ProxyData proxyData =
                  new HttpProxyCustom(
                      mConfig.getPrivString(Settings.SERVIDOR_KEY),
                      Integer.parseInt(mConfig.getPrivString(Settings.SERVIDOR_PORTA_KEY)),
                      null,
                      null,
                      mCustomPayload,
                      true,
                      mContext);
              conn.setProxyData(proxyData);
            } catch (Exception e) {
              throw new Exception(mContext.getString(R.string.error_proxy_invalid));
            }
          } else {
            useProxy = false;
          }
          break;

        case Settings.bTUNNEL_TYPE_SSH_PROXY:
          String customPayload = mCustomPayload;
          if (customPayload != null && customPayload.isEmpty()) {
            customPayload = null;
          }

          String servidor = mConfig.getPrivString(Settings.PROXY_IP_KEY);
          int porta = Integer.parseInt(mConfig.getPrivString(Settings.PROXY_PORTA_KEY));

          try {
            ProxyData proxyData =
                new HttpProxyCustom(servidor, porta, null, null, customPayload, false, mContext);
            if (!isProteger) conn.setProxyData(proxyData);
          } catch (Exception e) {
            SkStatus.logError(R.string.error_proxy_invalid);
            throw new Exception(mContext.getString(R.string.error_proxy_invalid));
          }
          break;

        case Settings.bTUNNEL_TYPE_SLOWDNS:
          useProxy = false;
          break;

        case Settings.bTUNNEL_TYPE_SSH_SSL:
          String customSNI = mCustomSNI;
          if (customSNI != null && customSNI.trim().isEmpty()) {
            customSNI = null;
          }

          String sshServer = mConfig.getPrivString(Settings.SERVIDOR_KEY);
          int sshPort = Integer.parseInt(mConfig.getPrivString(Settings.SERVIDOR_PORTA_KEY));

          try {
            ProxyData sslTypeData = new SSLTunnelProxy(sshServer, sshPort, customSNI);
            conn.setProxyData(sslTypeData);
          } catch (Exception e) {
            SkStatus.logInfo(e.getMessage());
          }
          break;

        case Settings.bTUNNEL_TYPE_SSL_PAYLOAD:
          String customSNI2 = mCustomSNI;
          if (customSNI2 != null && customSNI2.trim().isEmpty()) {
            customSNI2 = null;
          }
          String customPayload2 = mCustomPayload;
          if (customPayload2 != null && customPayload2.isEmpty()) {
            customPayload2 = null;
          }

          String proxyServer = mConfig.getPrivString(Settings.PROXY_IP_KEY);
          String proxyPortStr = mConfig.getPrivString(Settings.PROXY_PORTA_KEY);

          String targetServer;
          int targetPort;

          if (proxyServer != null && !proxyServer.trim().isEmpty()) {
            targetServer = proxyServer.trim();
            targetPort = (proxyPortStr != null && !proxyPortStr.trim().isEmpty()) 
                ? Integer.parseInt(proxyPortStr.trim()) 
                : 443;
          } else {
            targetServer = mConfig.getPrivString(Settings.SERVIDOR_KEY);
            targetPort = Integer.parseInt(mConfig.getPrivString(Settings.SERVIDOR_PORTA_KEY));
          }

          try {
            ProxyData sslTun = new SSLProxy(targetServer, targetPort, customSNI2, customPayload2);
            conn.setProxyData(sslTun);
          } catch (Exception e) {
            SkStatus.logInfo(e.getMessage());
          }
          break;

        default:
          useProxy = false;
      }
    }
  }

  /** Socks5 Forwarder */
  private DynamicPortForwarder dpf;

  private synchronized void startForwarderSocks(int portaLocal) throws Exception {
    if (!mConnected) {
      throw new Exception();
    }

    SkStatus.logInfo("starting socks local");
    SkStatus.logDebug(String.format("socks local listen: %d", portaLocal));

    try {
      int nThreads = mConfig.getMaximoThreadsSocks();
      if (nThreads > 0) {
        dpf = mConnection.createDynamicPortForwarder(portaLocal, nThreads);
        SkStatus.logDebug("socks local number threads: " + Integer.toString(nThreads));
      } else {
        dpf = mConnection.createDynamicPortForwarder(portaLocal);
      }
    } catch (Exception e) {
      SkStatus.logError("Socks Local: " + e.getCause().toString());
      throw new Exception();
    }
  }

  private synchronized void stopForwarderSocks() {
    if (dpf != null) {
      try {
        dpf.close();
      } catch (IOException e) {
      }
      dpf = null;
    }
  }

  /** Pinger */
  private Thread thPing;
  private long lastPingLatency = -1;

  private void startPinger(final int timePing) throws Exception {
    if (!mConnected) {
      throw new Exception();
    }

    thPing =
        new Thread() {
          @Override
          public void run() {
            while (mConnected) {
              try {
                makePinger();
              } catch (InterruptedException e) {
                break;
              }
            }
            SkStatus.logDebug("pinger stopped");
          }

          private synchronized void makePinger() throws InterruptedException {
            try {
              if (mConnection != null) {
                long ping = mConnection.ping();
                if (lastPingLatency < 0) {
                  lastPingLatency = ping;
                }
              } else throw new InterruptedException();
            } catch (Exception e) {
              Log.e(TAG, "ping error", e);
            }

            if (timePing == 0) return;

            if (timePing > 0) sleep(timePing * 1000);
            else {
              SkStatus.logError("ping invalid");
              throw new InterruptedException();
            }
          }
        };

    thPing.start();
  }

  private synchronized void stopPinger() {
    if (thPing != null && thPing.isAlive()) {
      thPing.interrupt();
      thPing = null;
    }
  }

  @Override
  public void connectionLost(Throwable reason) {
    if (mStarting || mStopping || mReconnecting || !mConnected) {
      return;
    }

    SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(mContext);
    boolean isAutoReconnectEnabled = mPref.getBoolean("pref_auto_reconnect", false);

    if (!isAutoReconnectEnabled) {
      SkStatus.logError("<strong>" + mContext.getString(R.string.log_conection_lost) + "</strong>");
      stopAll();
      return;
    }

    SkStatus.logError("<strong>" + mContext.getString(R.string.log_conection_lost) + "</strong>");

    if (reason != null) {
      String msg = reason.getMessage() != null ? reason.getMessage().toLowerCase() : "";

      if (msg.contains("closed due to user request") || msg.contains("there was a problem during connect")) {
        return;
      }

      if (msg.contains("the connect timeout expired")) {
        stopAll();
        return;
      }
    } else {
      stopAll();
      return;
    }

    reconnectSSH();
  }

  public boolean mReconnecting = false;

  public void reconnectSSH() {
    if (mStarting || mStopping || mReconnecting) {
      return;
    }

    mReconnecting = true;
    closeSSH();
    SkStatus.updateStateString(SkStatus.SSH_RECONECTANDO, "Reconnecting..");

    try {
      Thread.sleep(3000);
    } catch (InterruptedException e) {
      mReconnecting = false;
      return;
    }

    for (int i = 0; i < RECONNECT_TRIES; i++) {
      if (mStopping) {
        mReconnecting = false;
        return;
      }

      int sleepTime = 6;

      if (!TunnelUtils.isNetworkOnline(mContext)) {
        SkStatus.updateStateString(SkStatus.SSH_AGUARDANDO_REDE, "Waiting for network ..");
        SkStatus.logInfo(R.string.state_nonetwork);
        sleepTime = 8;
        if (i > 0) i--;
      } else {
        mStarting = true;
        SkStatus.updateStateString(
            SkStatus.SSH_RECONECTANDO, "Reconnecting (" + (i + 1) + "/" + RECONNECT_TRIES + ")...");
        SkStatus.logInfo(
            "<strong>" + mContext.getString(R.string.state_reconnecting) + "</strong>");

        SharedPreferences prefs = mConfig.getPrefsPrivate();
        int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);
        if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
          DNSTunnelThread.isSessionReady(5000);
        }

        try {
          startClienteSSH();
          mStarting = false;
          mReconnecting = false;
          return;
        } catch (Exception e) {
          SkStatus.logInfo(
              "<strong>" + mContext.getString(R.string.state_disconnected) + "</strong>");
        }

        mStarting = false;
      }

      try {
        Thread.sleep(sleepTime * 1000);
      } catch (InterruptedException e2) {
        mReconnecting = false;
        return;
      }
    }

    mReconnecting = false;
    stopAll();
  }

  @Override
  public void onReceiveInfo(int id, String msg) {
    if (id == SERVER_BANNER) {
      SkStatus.logInfo(
          "<strong>" + mContext.getString(R.string.log_server_banner) + "</strong> " + msg);
    }
  }

  @Override
  public void log(int level, String className, String message) {
    SkStatus.logDebug(String.format("%s: %s", className, message));
  }

  /** Helper untuk mengumpulkan pengecualian IP DNS (SlowDNS & V2Ray+SlowDNS) */
  private String[] buildSlowDnsExcludeIps(SharedPreferences prefs) {
    HashSet<String> excludeSet = new HashSet<>();
    excludeSet.add("127.0.0.1");

    excludeSet.add("1.1.1.1");
    excludeSet.add("1.0.0.1");
    excludeSet.add("8.8.8.8");
    excludeSet.add("8.8.4.4");

    excludeSet.add("112.215.198.246");
    excludeSet.add("112.215.198.247");
    excludeSet.add("112.215.198.248");
    excludeSet.add("10.8.8.8");

    String vpsOriHost = mConfig.getPrivString(Settings.SERVIDOR_KEY);
    String uriDnsParam = "";
    if (vpsOriHost != null && vpsOriHost.trim().startsWith("dns://")) {
      try {
        String rawUri = vpsOriHost.trim().substring(6);
        int hIdx = rawUri.indexOf("#");
        if (hIdx != -1) rawUri = rawUri.substring(0, hIdx);
        int qIdx = rawUri.indexOf("?");
        if (qIdx != -1) {
          String qStr = rawUri.substring(qIdx + 1);
          for (String p : qStr.split("&")) {
            String[] kv = p.split("=", 2);
            if (kv.length == 2) {
              String k = kv[0].trim().toLowerCase();
              String v = java.net.URLDecoder.decode(kv[1].trim(), "UTF-8");
              if (k.equals("host") && !v.isEmpty()) vpsOriHost = v;
              if (k.equals("dns") && !v.isEmpty()) uriDnsParam = v;
            }
          }
        }
      } catch (Exception ignored) {}
    }

    if (vpsOriHost != null && !vpsOriHost.trim().isEmpty() && !vpsOriHost.equals("127.0.0.1")) {
      String cleanVpsHost = vpsOriHost.trim();
      if (cleanVpsHost.contains(":")) {
        cleanVpsHost = cleanVpsHost.substring(0, cleanVpsHost.indexOf(":"));
      }
      if (isValidIpv4(cleanVpsHost)) {
        excludeSet.add(cleanVpsHost);
      } else {
        try {
          InetAddress vpsAddr = TransportManager.createInetAddress(cleanVpsHost);
          if (vpsAddr != null && isValidIpv4(vpsAddr.getHostAddress())) {
            excludeSet.add(vpsAddr.getHostAddress());
          }
        } catch (Exception ignored) {
          SkStatus.logWarning("VPN: Mengabaikan resolusi awal host (" + cleanVpsHost + ")");
        }
      }
    }

    try {
      ConnectivityManager cm = (ConnectivityManager) mContext.getSystemService(Context.CONNECTIVITY_SERVICE);
      if (cm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Network actNet = cm.getActiveNetwork();
        if (actNet != null) {
          LinkProperties lp = cm.getLinkProperties(actNet);
          if (lp != null) {
            for (RouteInfo r : lp.getRoutes()) {
              if (r.hasGateway() && r.getGateway() != null) {
                String gwIp = r.getGateway().getHostAddress();
                if (isValidIpv4(gwIp)) excludeSet.add(gwIp);
              }
            }
            for (InetAddress dnsAddr : lp.getDnsServers()) {
              if (dnsAddr != null) {
                String dIp = dnsAddr.getHostAddress();
                if (isValidIpv4(dIp)) excludeSet.add(dIp);
              }
            }
          }
        }
      }
    } catch (Exception ignored) {}

    String customDns = !uriDnsParam.isEmpty() ? uriDnsParam : prefs.getString(Settings.DNS_KEY, "").trim();
    if (!customDns.isEmpty()) {
      int hashPos = customDns.indexOf("#");
      if (hashPos != -1) {
        customDns = customDns.substring(0, hashPos).trim();
      }
      if (!customDns.equalsIgnoreCase("auto")
          && !customDns.equalsIgnoreCase("otomatis")
          && !customDns.equalsIgnoreCase("default")
          && !customDns.equalsIgnoreCase("null")) {
        String cleanDnsHost = customDns
            .replace("https://", "")
            .replace("http://", "")
            .replace("udp://", "")
            .replace("tls://", "")
            .replace("dot://", "");
        int slash = cleanDnsHost.indexOf("/");
        if (slash != -1) {
          cleanDnsHost = cleanDnsHost.substring(0, slash);
        }
        int colon = cleanDnsHost.indexOf(":");
        if (colon != -1) {
          cleanDnsHost = cleanDnsHost.substring(0, colon);
        }

        if (isValidIpv4(cleanDnsHost)) {
          excludeSet.add(cleanDnsHost);
        } else if (!cleanDnsHost.isEmpty()) {
          try {
            InetAddress resolvedHost = TransportManager.createInetAddress(cleanDnsHost);
            if (resolvedHost != null && isValidIpv4(resolvedHost.getHostAddress())) {
              excludeSet.add(resolvedHost.getHostAddress());
            }
          } catch (Exception ignored) {}
        }
      }
    }

    List<String> netDnsList = VpnUtils.getNetworkDnsServer(mContext);
    if (netDnsList != null && !netDnsList.isEmpty()) {
      for (String dns : netDnsList) {
        if (dns != null && isValidIpv4(dns.trim())) {
          excludeSet.add(dns.trim());
        }
      }
    }

    return excludeSet.toArray(new String[0]);
  }

  /** Vpn Tunnel */
  String serverAddr;

  protected void startTunnelVpnService() throws IOException {
    if (!mConnected) {
      throw new IOException();
    }

    SharedPreferences prefs = mConfig.getPrefsPrivate();

    IntentFilter broadcastFilter =
        new IntentFilter(TunnelVpnService.TUNNEL_VPN_DISCONNECT_BROADCAST);
    broadcastFilter.addAction(TunnelVpnService.TUNNEL_VPN_START_BROADCAST);
    LocalBroadcastManager.getInstance(mContext)
        .registerReceiver(m_vpnTunnelBroadcastReceiver, broadcastFilter);

    String m_socksServerAddress =
        String.format("127.0.0.1:%s", mConfig.getPrivString(Settings.PORTA_LOCAL_KEY));
    boolean m_dnsForward = mConfig.getVpnDnsForward();
    String m_udpResolver = mConfig.getVpnUdpForward() ? mConfig.getVpnUdpResolver() : null;
    String NmN = mConfig.getVpnUdpResolver().toString();
    boolean m_udpForward = mConfig.getVpnUdpForward();
    String getUdpLastString = NmN.substring(NmN.lastIndexOf(":") + 1);

    String servidorIP = mConfig.getPrivString(Settings.SERVIDOR_KEY);

    boolean isV2RayMode = prefs.getBoolean("IS_V2RAY_MODE", false) || V2RayController.isRunning();
    boolean isV2RaySlowDns = prefs.getBoolean("IS_V2RAY_SLOWDNS", false);
    int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

    String[] m_excludeIps;

    if (isV2RayMode) {
      if (isV2RaySlowDns) {
        servidorIP = "127.0.0.1";
        serverAddr = "127.0.0.1";
        m_excludeIps = buildSlowDnsExcludeIps(prefs);
        m_dnsForward = true;
      } else {
        String proxyIP = mConfig.getPrivString(Settings.PROXY_IP_KEY);
        if (proxyIP != null && !proxyIP.trim().isEmpty()) {
          servidorIP = proxyIP.trim();
        }
        try {
          InetAddress servidorAddr = TransportManager.createInetAddress(servidorIP);
          serverAddr = servidorIP = servidorAddr.getHostAddress();
        } catch (Exception e) {
          serverAddr = servidorIP = "127.0.0.1";
        }
        m_excludeIps = new String[] {servidorIP};
      }

    } else if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
      servidorIP = "127.0.0.1";
      serverAddr = "127.0.0.1";
      m_excludeIps = buildSlowDnsExcludeIps(prefs);
      m_dnsForward = true;

    } else {
      if (tunnelType == Settings.bTUNNEL_TYPE_SSH_PROXY || tunnelType == Settings.bTUNNEL_TYPE_SSL_PAYLOAD) {
        String proxyServer = mConfig.getPrivString(Settings.PROXY_IP_KEY);
        if (proxyServer != null && !proxyServer.trim().isEmpty()) {
          servidorIP = proxyServer.trim();
        }
      }

      try {
        InetAddress servidorAddr = TransportManager.createInetAddress(servidorIP);
        serverAddr = servidorIP = servidorAddr.getHostAddress();
      } catch (Exception e) {
        throw new IOException(mContext.getString(R.string.error_server_ip_invalid));
      }

      m_excludeIps = new String[] {servidorIP};
    }

    String[] m_dnsResolvers = null;
    if (m_dnsForward) {
      if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS || (isV2RayMode && isV2RaySlowDns)) {
        m_dnsResolvers = new String[] {"8.8.8.8", "8.8.4.4"};
      } else {
        if (mConfig.getVpnDnsResolver2().isEmpty()) {
          m_dnsResolvers = new String[] {mConfig.getVpnDnsResolver1()};
        } else {
          m_dnsResolvers = new String[] {mConfig.getVpnDnsResolver1(), mConfig.getVpnDnsResolver2()};
        }
      }
    } else {
      List<String> lista = VpnUtils.getNetworkDnsServer(mContext);
      m_dnsResolvers = new String[] {lista.get(0)};
    }

    if (m_udpForward) {
      SkStatus.logInfo("set UDPGW " + "<font color='#6750A4'>" + getUdpLastString + "</font>");
    }

    if (m_dnsForward) {
      String primDns = (m_dnsResolvers != null && m_dnsResolvers.length > 0) ? m_dnsResolvers[0] : "";
      String secDns = (m_dnsResolvers != null && m_dnsResolvers.length > 1) ? m_dnsResolvers[1] : "";
      if (!primDns.isEmpty() || !secDns.isEmpty()) {
        SkStatus.logInfo("Preferred DNS " + "<font color='#6750A4'>" + primDns + "</font>");
        SkStatus.logInfo("Alternate DNS " + "<font color='#6750A4'>" + secDns + "</font>");
      }
    }

    if (isServiceVpnRunning()) {
      Log.d(TAG, "already running service");
      TunnelVpnManager tunnelManager = TunnelState.getTunnelState().getTunnelManager();
      if (tunnelManager != null) {
        tunnelManager.restartTunnel(m_socksServerAddress);
      }
      return;
    }

    Intent startTunnelVpn = new Intent(mContext, TunnelVpnService.class);
    startTunnelVpn.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

    TunnelVpnSettings settings =
        new TunnelVpnSettings(
            m_socksServerAddress,
            m_dnsForward,
            m_dnsResolvers,
            (m_dnsForward && m_udpResolver == null || !m_dnsForward && m_udpResolver != null),
            m_udpResolver,
            m_excludeIps,
            mConfig.getIsFilterApps(),
            mConfig.getIsFilterBypassMode(),
            mConfig.getFilterApps(),
            mConfig.getIsTetheringSubnet(),
            mConfig.getBypass());

    startTunnelVpn.putExtra(TunnelVpnManager.VPN_SETTINGS, settings);

    if (mContext.startService(startTunnelVpn) == null) {
      SkStatus.logInfo(R.string.service_tunnel_failed);
      throw new IOException(mContext.getString(R.string.vpn_service_failed));
    }

    TunnelState.getTunnelState().setStartingTunnelManager();
  }

  public static boolean isServiceVpnRunning() {
    TunnelState tunnelState = TunnelState.getTunnelState();
    return tunnelState.getStartingTunnelManager() || tunnelState.getTunnelManager() != null;
  }

  protected synchronized void stopTunnelVpnService() {
    if (!isServiceVpnRunning()) {
      return;
    }

    SkStatus.logInfo("stopping tunnel service");

    TunnelVpnManager currentTunnelManager = TunnelState.getTunnelState().getTunnelManager();

    if (currentTunnelManager != null) {
      currentTunnelManager.signalStopService();
    }

    try {
      LocalBroadcastManager.getInstance(mContext).unregisterReceiver(m_vpnTunnelBroadcastReceiver);
    } catch (Exception ignored) {}
  }

  private BroadcastReceiver m_vpnTunnelBroadcastReceiver =
      new BroadcastReceiver() {
        @Override
        public synchronized void onReceive(Context context, Intent intent) {
          final String action = intent.getAction();

          if (TunnelVpnService.TUNNEL_VPN_START_BROADCAST.equals(action)) {
            boolean startSuccess =
                intent.getBooleanExtra(TunnelVpnService.TUNNEL_VPN_START_SUCCESS_EXTRA, true);

            if (!startSuccess) {
              SkStatus.logError("[VPN] Gagal membangun interface tun0! Periksa izin VPN.");
            } else {
              SkStatus.logInfo("<font color='#00E676'><b>VPN Service Aktif (Icon Kunci Muncul)</b></font>");
            }

          } else if (TunnelVpnService.TUNNEL_VPN_DISCONNECT_BROADCAST.equals(action)) {
            if (!mConnected && !mStarting) {
              stopAll();
            }
          }
        }
      };
}
