package com.idlvpn.premium.v2ray;

import android.content.Context;
import com.idlvpn.tunnel.logger.SkStatus;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStreamReader;

public class Hysteria2Manager {
    private static Process hy2Process;
    private static volatile boolean running = false;

    public static String buildConfigJson(V2RayAccount acc, JSONObject spinnerConfig, int localSocksPort) {
        try {
            JSONObject root = new JSONObject();

            boolean isCustom = spinnerConfig != null && spinnerConfig.optBoolean("isCustomUser", false);
            String targetHost = "";
            if (isCustom) {
                targetHost = spinnerConfig.optString("ProxyIP", "").trim();
                if (targetHost.isEmpty()) {
                    targetHost = spinnerConfig.optString("ServerIP", "").trim();
                }
            }
            if (targetHost.isEmpty()) {
                targetHost = acc.host;
            }

            int targetPort = acc.port > 0 ? acc.port : 443;
            if (spinnerConfig != null) {
                String sslPort = spinnerConfig.optString("SSLPort", "").trim();
                if (!sslPort.isEmpty()) {
                    try {
                        int p = Integer.parseInt(sslPort);
                        if (p > 0) targetPort = p;
                    } catch (NumberFormatException ignored) {}
                }
            }

            root.put("server", targetHost + ":" + targetPort);
            root.put("auth", acc.uuid);

            String effectiveSni = acc.sni != null && !acc.sni.isEmpty() ? acc.sni : acc.host;
            if (spinnerConfig != null) {
                String customSni = spinnerConfig.optString("SNI", "").trim();
                if (!customSni.isEmpty() && !"[host]".equalsIgnoreCase(customSni)) {
                    effectiveSni = customSni;
                }
            }

            JSONObject tls = new JSONObject();
            tls.put("sni", effectiveSni);
            tls.put("insecure", true);
            root.put("tls", tls);

            if (acc.obfs != null && !acc.obfs.isEmpty()) {
                JSONObject obfs = new JSONObject();
                obfs.put("type", acc.obfs);
                if ("salamander".equalsIgnoreCase(acc.obfs)) {
                    JSONObject salamander = new JSONObject();
                    salamander.put("password", acc.obfsPassword != null ? acc.obfsPassword : "");
                    obfs.put("salamander", salamander);
                }
                root.put("obfs", obfs);
            }

            JSONObject socks5 = new JSONObject();
            socks5.put("listen", "127.0.0.1:" + localSocksPort);
            root.put("socks5", socks5);

            return root.toString(2);
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized boolean start(Context context, String configJson) {
        stop();
        try {
            File binFile = new File(context.getApplicationInfo().nativeLibraryDir, "libhysteria2.so");
            if (!binFile.exists()) {
                SkStatus.logInfo("<font color='#FF5252'>[Hysteria2] Binary libhysteria2.so tidak ditemukan!</font>");
                return false;
            }

            File cfgFile = new File(context.getFilesDir(), "hysteria2_client.json");
            try (FileWriter writer = new FileWriter(cfgFile)) {
                writer.write(configJson);
            }

            ProcessBuilder pb = new ProcessBuilder(
                    binFile.getAbsolutePath(),
                    "client",
                    "-c",
                    cfgFile.getAbsolutePath()
            );
            pb.redirectErrorStream(true);
            hy2Process = pb.start();
            running = true;

            new Thread(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(hy2Process.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        SkStatus.logInfo("[Hysteria2] " + line);
                    }
                } catch (Exception ignored) {
                } finally {
                    running = false;
                }
            }).start();

            SkStatus.logInfo("<b><font color='#00E5FF'>[Hysteria2] Core aktif di 127.0.0.1:" + V2RayController.LOCAL_SOCKS_PORT + "</font></b>");
            return true;
        } catch (Exception e) {
            SkStatus.logInfo("<font color='#FF5252'>[Hysteria2] Gagal start: " + e.getMessage() + "</font>");
            running = false;
            return false;
        }
    }

    public static synchronized void stop() {
        running = false;
        if (hy2Process != null) {
            try {
                hy2Process.destroy();
            } catch (Exception ignored) {}
            hy2Process = null;
        }
    }

    public static boolean isRunning() {
        if (hy2Process == null) return false;
        try {
            hy2Process.exitValue();
            running = false;
            return false;
        } catch (IllegalThreadStateException e) {
            return running;
        }
    }
}
