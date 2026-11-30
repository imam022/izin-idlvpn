package com.idlvpn.tunnel.tunnel;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import androidx.collection.ArrayMap;
import com.idlvpn.tunnel.logger.SkStatus;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TunnelUtils {
  public static Map<String, CharSequence> BBCODES_LIST;

  public static String formatCustomPayload(String hostname, int port, String payload) {
    BBCODES_LIST = new ArrayMap<>();

    BBCODES_LIST.put("[method]", "CONNECT");
    BBCODES_LIST.put("[host]", hostname);
    BBCODES_LIST.put("[port]", Integer.toString(port));
    BBCODES_LIST.put("[host_port]", String.format("%s:%d", hostname, port));
    BBCODES_LIST.put("[protocol]", "HTTP/1.0");
    BBCODES_LIST.put("[ssh]", String.format("%s:%d", hostname, port));

    BBCODES_LIST.put("[crlf]", "\r\n");
    BBCODES_LIST.put("[cr]", "\r");
    BBCODES_LIST.put("[lf]", "\n");
    BBCODES_LIST.put("[lfcr]", "\n\r");

    BBCODES_LIST.put("\\n", "\n");
    BBCODES_LIST.put("\\r", "\r");

    String ua = System.getProperty("http.agent");
    BBCODES_LIST.put(
        "[ua]",
        ua == null
            ? "Mozilla/5.0 (Windows NT 6.3; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/44.0.2403.130 Safari/537.36"
            : ua);

    if (payload != null && !payload.isEmpty()) {
      for (String key : BBCODES_LIST.keySet()) {
        key = key.toLowerCase();
        payload = payload.replace(key, BBCODES_LIST.get(key));
      }

      payload = parseRandom(parseRotate(payload));
      SkStatus.logDebug("Payload: " + payload.replace("\n", "\\n").replace("\r", "\\r"));
    }

    return payload;
  }

  public static boolean injectSplitPayload(String requestPayload, OutputStream out)
      throws IOException {
    if (requestPayload.contains("[delay_split]")) {
      String[] split = requestPayload.split(Pattern.quote("[delay_split]"));

      for (int n = 0; n < split.length; n++) {
        String str = split[n];

        if (!injectSimpleSplit(str, out)) {
          try {
            out.write(str.getBytes("ISO-8859-1"));
          } catch (UnsupportedEncodingException e2) {
            out.write(str.getBytes());
          }
          out.flush();
        }

        try {
          if (n != (split.length - 1)) Thread.sleep(1000);
        } catch (InterruptedException ignored) {
        }
      }

      return true;
    } else if (injectSimpleSplit(requestPayload, out)) {
      return true;
    }

    return false;
  }

  private static boolean injectSimpleSplit(String requestPayload, OutputStream out)
      throws IOException {
    if (requestPayload.contains("[split]")) {
      String[] split2 = requestPayload.split(Pattern.quote("[split]"));

      for (int i = 0; i < split2.length; i++) {
        try {
          out.write(split2[i].getBytes("ISO-8859-1"));
        } catch (UnsupportedEncodingException e2) {
          out.write(split2[i].getBytes());
        }
        out.flush();
      }

      return true;
    }

    return false;
  }

  /** Rotate */
  private static Map<Integer, Integer> lastRotateList = new ArrayMap<>();

  private static String lastPayload = "";

  public static String parseRotate(String payload) {
    Matcher match = Pattern.compile("\\[rotate=(.*?)\\]").matcher(payload);

    if (!lastPayload.equals(payload)) {
      restartRotateAndRandom();
      lastPayload = payload;
    }

    int i = 0;
    while (match.find()) {
      String group = match.group(1);
      String[] split = group.split(";");
      if (split.length <= 0) continue;

      int split_key;
      if (lastRotateList.containsKey(i)) {
        split_key = lastRotateList.get(i) + 1;
        if (split_key >= split.length) {
          split_key = 0;
        }
      } else {
        split_key = 0;
      }

      String host = split[split_key];
      payload = payload.replace(match.group(0), host);
      lastRotateList.put(i, split_key);
      i++;
    }

    return payload;
  }

  /** Random */
  public static String parseRandom(String payload) {
    Matcher match = Pattern.compile("\\[random=(.*?)\\]").matcher(payload);

    int i = 0;
    while (match.find()) {
      String group = match.group(1);
      String[] split = group.split(";");
      if (split.length <= 0) continue;

      Random r = new Random();
      int split_key = r.nextInt(split.length);

      if (split_key >= split.length || split_key < 0) {
        split_key = 0;
      }

      String host = split[split_key];
      payload = payload.replace(match.group(0), host);
      i++;
    }

    return payload;
  }

  public static void restartRotateAndRandom() {
    lastRotateList.clear();
  }

  /**
   * Pengecekan Jaringan Ramah OPOK / 0 Kuota:
   * Memeriksa keberadaan interface fisik seluler / Wi-Fi tanpa menuntut validasi internet publik,
   * sehingga kondisi 0 kuota tidak dideteksi sebagai "No Network".
   */
  public static boolean isNetworkOnline(Context context) {
    if (context == null) return true;

    try {
      ConnectivityManager manager =
          (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
      if (manager == null) return true;

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Network activeNetwork = manager.getActiveNetwork();
        if (activeNetwork != null) {
          NetworkCapabilities caps = manager.getNetworkCapabilities(activeNetwork);
          if (caps != null) {
            // Cukup periksa adanya media fisik Wi-Fi, Seluler, atau Ethernet
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
              return true;
            }
          }
        }
      }

      // Fallback untuk perangkat lama atau saat getActiveNetwork bernilai null karena captive portal
      NetworkInfo networkInfo = manager.getActiveNetworkInfo();
      if (networkInfo != null && networkInfo.isConnectedOrConnecting()) {
        return true;
      }

      // Pemeriksaan sekunder pada antarmuka seluler jika ConnectivityManager membatasi status OPOK
      NetworkInfo mobileInfo = manager.getNetworkInfo(ConnectivityManager.TYPE_MOBILE);
      if (mobileInfo != null && (mobileInfo.isConnectedOrConnecting() || mobileInfo.isAvailable())) {
        return true;
      }

      NetworkInfo wifiInfo = manager.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
      if (wifiInfo != null && wifiInfo.isConnectedOrConnecting()) {
        return true;
      }

    } catch (Exception ignored) {
      // Jika terjadi security exception, kembalikan true agar proses tunnel tidak langsung dibatalkan
      return true;
    }

    return false;
  }

  /**
   * Mengambil IP Lokal Asli dari Antarmuka Fisik Aktif
   */
  public static String getLocalIpAddress() {
    try {
      String fallbackIp = null;

      for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
          en.hasMoreElements(); ) {
        NetworkInterface intf = en.nextElement();
        String ifaceName = intf.getName().toLowerCase();

        // Abaikan loopback dan antarmuka VPN tun yang sudah ada
        if (intf.isLoopback() || ifaceName.contains("tun") || ifaceName.contains("p2p")) {
          continue;
        }

        for (Enumeration<InetAddress> enumIpAddr = intf.getInetAddresses();
            enumIpAddr.hasMoreElements(); ) {
          InetAddress inetAddress = enumIpAddr.nextElement();
          if (!inetAddress.isLoopbackAddress() && inetAddress instanceof Inet4Address) {
            String ip = inetAddress.getHostAddress();

            // Prioritaskan antarmuka seluler (rmnet, ccmni, pdp) atau Wi-Fi (wlan)
            if (ifaceName.startsWith("rmnet")
                || ifaceName.startsWith("ccmni")
                || ifaceName.startsWith("wlan")
                || ifaceName.startsWith("eth")) {
              return ip;
            }

            if (fallbackIp == null) {
              fallbackIp = ip;
            }
          }
        }
      }

      if (fallbackIp != null) {
        return fallbackIp;
      }

    } catch (SocketException ex) {
      return "ERROR Obtaining IP";
    }

    return "No IP Available";
  }

  public static boolean isActiveVpn(Context mContext) {
    if (mContext == null) return false;

    ConnectivityManager cm =
        (ConnectivityManager) mContext.getSystemService(Context.CONNECTIVITY_SERVICE);
    if (cm == null) return false;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Network network = cm.getActiveNetwork();
      NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
      return (capabilities != null
          && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN));
    } else {
      NetworkInfo info = cm.getNetworkInfo(ConnectivityManager.TYPE_VPN);
      return (info != null && info.isConnectedOrConnecting());
    }
  }
}
