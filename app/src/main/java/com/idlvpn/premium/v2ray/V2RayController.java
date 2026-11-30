package com.idlvpn.premium.v2ray;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONObject;

public class V2RayController {

    public static final int LOCAL_SOCKS_PORT = 10808;

    public static boolean start(Context context, String accountUrl, JSONObject spinnerServerConfig) {
        if (!V2RayParser.isV2RayLink(accountUrl)) {
            return false;
        }

        V2RayAccount acc = V2RayParser.parse(accountUrl);
        if (acc == null) {
            return false;
        }

        boolean isCustomUser = spinnerServerConfig != null && spinnerServerConfig.optBoolean("isCustomUser", false);
        String customNs = spinnerServerConfig != null ? spinnerServerConfig.optString("Nameserver", "").trim() : "";
        String customPubKey = spinnerServerConfig != null ? spinnerServerConfig.optString("Slowchave", "").trim() : "";

        // Aktifkan V2Ray + SlowDNS baik dari akhiran #dns:// maupun dari Custom Config
        boolean isV2RaySlowDns = accountUrl.contains("#dns://")
                || (isCustomUser && !customNs.isEmpty() && !customPubKey.isEmpty());

        // JANGAN menimpa acc.sni dengan "[host]" agar host/sni asli bawaan akun V2Ray tetap terjaga!
        if (spinnerServerConfig != null) {
            String customSni = spinnerServerConfig.optString("SNI", "").trim();
            if (!customSni.isEmpty() && !"[host]".equalsIgnoreCase(customSni)) {
                if (customSni.startsWith("onering:")) {
                    acc.sni = customSni;
                    acc.security = "tls";
                }
            }
        }

        JSONObject effectiveServerConfig = spinnerServerConfig;

        // Jika mode V2Ray + SlowDNS aktif, pastikan V2RayConfigBuilder tidak menimpa 127.0.0.1:2222
        if (isV2RaySlowDns) {
            acc.host = "127.0.0.1";
            acc.port = 2222;
            try {
                effectiveServerConfig = spinnerServerConfig != null
                        ? new JSONObject(spinnerServerConfig.toString())
                        : new JSONObject();
                effectiveServerConfig.remove("ProxyIP");
                effectiveServerConfig.remove("ServerIP");
                effectiveServerConfig.remove("ProxyPort");
                effectiveServerConfig.remove("ServerPort");
                effectiveServerConfig.remove("SSLPort");
            } catch (Exception ignored) {}
        }

        boolean isHysteria2 = "hysteria2".equalsIgnoreCase(acc.protocol);
        String jsonConfig = isHysteria2
                ? Hysteria2Manager.buildConfigJson(acc, effectiveServerConfig, LOCAL_SOCKS_PORT)
                : V2RayConfigBuilder.build(acc, effectiveServerConfig, LOCAL_SOCKS_PORT);
        if (jsonConfig == null) {
            return false;
        }

        String targetAddress;
        int targetPort;

        if (isV2RaySlowDns) {
            targetAddress = "127.0.0.1";
            targetPort = 2222;
        } else {
            targetAddress = spinnerServerConfig != null ? spinnerServerConfig.optString("ProxyIP", "").trim() : "";
            if (targetAddress.isEmpty() && spinnerServerConfig != null) {
                targetAddress = spinnerServerConfig.optString("ServerIP", "").trim();
            }
            if (targetAddress.isEmpty()) {
                targetAddress = acc.host;
            }

            boolean isSslMode = (acc.sni != null && acc.sni.contains("onering:"))
                    || (spinnerServerConfig != null && (spinnerServerConfig.optBoolean("isSSL", false)
                    || "true".equalsIgnoreCase(spinnerServerConfig.optString("isSSL", ""))
                    || spinnerServerConfig.optBoolean("isPayloadSSL", false)
                    || "true".equalsIgnoreCase(spinnerServerConfig.optString("isPayloadSSL", ""))))
                    || acc.isTLS();

            String rawPortStr = "";
            if (spinnerServerConfig != null) {
                rawPortStr = isSslMode
                        ? spinnerServerConfig.optString("SSLPort", "").trim()
                        : spinnerServerConfig.optString("ProxyPort", spinnerServerConfig.optString("ServerPort", "")).trim();
            }
            targetPort = parsePortSafe(rawPortStr, isSslMode ? 443 : acc.port);
        }

        Intent intent = new Intent(context, V2RayProxyService.class);
        intent.setAction(V2RayProxyService.ACTION_START);
        intent.putExtra(V2RayProxyService.EXTRA_CONFIG_JSON, jsonConfig);
        intent.putExtra(V2RayProxyService.EXTRA_TARGET_ADDR, targetAddress);
        intent.putExtra(V2RayProxyService.EXTRA_TARGET_PORT, targetPort);
        intent.putExtra("EXTRA_IS_HYSTERIA2", isHysteria2);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }

        return true;
    }

    private static int parsePortSafe(String portStr, int fallback) {
        if (portStr == null || portStr.isEmpty()) return fallback;
        try {
            int p = Integer.parseInt(portStr);
            return p > 0 ? p : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void stop(Context context) {
        Intent intent = new Intent(context, V2RayProxyService.class);
        intent.setAction(V2RayProxyService.ACTION_STOP);
        context.startService(intent);
        V2CoreManager.getInstance().stopCore();
        Hysteria2Manager.stop();
    }

    public static boolean isRunning() {
        return V2CoreManager.getInstance().isCoreRunning() || Hysteria2Manager.isRunning();
    }
}
