package com.idlvpn.premium.v2ray;

import org.json.JSONArray;
import org.json.JSONObject;

public class V2RayConfigBuilder {

    public static String build(V2RayAccount acc, JSONObject spinnerConfig, int localSocksPort) {
        try {
            JSONObject root = new JSONObject();

            // 1. Inbound SOCKS Lokal (127.0.0.1:10808)
            JSONArray inbounds = new JSONArray();
            JSONObject inSocks = new JSONObject();
            inSocks.put("listen", "127.0.0.1");
            inSocks.put("port", localSocksPort);
            inSocks.put("protocol", "socks");

            JSONObject inSettings = new JSONObject();
            inSettings.put("auth", "noauth");
            inSettings.put("udp", true);
            inSocks.put("settings", inSettings);
            inSocks.put("tag", "socks-in");
            inbounds.put(inSocks);
            root.put("inbounds", inbounds);

            // Deteksi mode V2Ray + SlowDNS
            boolean isV2RaySlowDns = "127.0.0.1".equals(acc.host) && acc.port == 2222;
            boolean isCustomUser = spinnerConfig != null && spinnerConfig.optBoolean("isCustomUser", false);

            // Pisahkan "wsHost|sni" bawaan akun V2Ray jika ada
            String parsedWsHost = "";
            String parsedSni = "";
            if (acc.sni != null && !acc.sni.isEmpty()) {
                if (acc.sni.contains("|")) {
                    String[] pair = acc.sni.split("\\|", 2);
                    parsedWsHost = pair[0].trim();
                    parsedSni = pair.length > 1 ? pair[1].trim() : "";
                } else {
                    parsedWsHost = acc.sni.trim();
                    parsedSni = acc.sni.trim();
                }
            }

            String accountHostDomain = getBestAccountHost(acc, parsedWsHost, parsedSni);
            String accountSniDefault = !parsedSni.isEmpty() ? parsedSni : accountHostDomain;

            String sniRaw = spinnerConfig != null ? spinnerConfig.optString("SNI", "").trim() : "";
            String chaveRaw = spinnerConfig != null ? spinnerConfig.optString("Slowchave", "").trim() : "";

            String spinnerSni = isCustomUser
                    ? (!sniRaw.isEmpty() ? sniRaw : chaveRaw)
                    : (!chaveRaw.isEmpty() ? chaveRaw : sniRaw);

            // Pemilahan Mode:
            // 1. Onering: diawali "onering:" (dari spinnerSni maupun dari akun)
            // 2. SSL Standar ([host] / kosong): pakai accountSniDefault bawaan akun
            // 3. SSL Custom Bug (tanpa "onering:"): pakai spinnerSni sebagai SNI TLS, tapi Host WS tetap accountHostDomain
            String effectiveSni;
            if (spinnerSni != null && spinnerSni.startsWith("onering:")) {
                effectiveSni = spinnerSni;
            } else if (accountSniDefault != null && accountSniDefault.startsWith("onering:")) {
                effectiveSni = accountSniDefault;
            } else if (spinnerSni == null || spinnerSni.isEmpty() || "[host]".equalsIgnoreCase(spinnerSni)) {
                effectiveSni = accountSniDefault;
            } else {
                effectiveSni = spinnerSni;
            }

            boolean isOnering = effectiveSni != null && effectiveSni.startsWith("onering:");

            boolean isConfigSSL;
            String targetAddress;
            int targetPort;

            if (isV2RaySlowDns) {
                isConfigSSL = acc.isTLS();
                targetAddress = "127.0.0.1";
                targetPort = 2222;
            } else {
                isConfigSSL = isOnering
                        || (spinnerConfig != null && (spinnerConfig.optBoolean("isSSL", false)
                        || "true".equalsIgnoreCase(spinnerConfig.optString("isSSL", ""))
                        || spinnerConfig.optBoolean("isPayloadSSL", false)
                        || "true".equalsIgnoreCase(spinnerConfig.optString("isPayloadSSL", ""))))
                        || acc.isTLS();

                targetAddress = spinnerConfig != null ? spinnerConfig.optString("ProxyIP", "").trim() : "";
                if (targetAddress.isEmpty() && spinnerConfig != null) {
                    targetAddress = spinnerConfig.optString("ServerIP", "").trim();
                }
                if (targetAddress.isEmpty()) {
                    targetAddress = acc.host;
                }

                if (isConfigSSL) {
                    String sslPortStr = spinnerConfig != null ? spinnerConfig.optString("SSLPort", "").trim() : "";
                    targetPort = parsePortSafe(sslPortStr, acc.port > 0 ? acc.port : 443);
                } else {
                    String portStr = spinnerConfig != null ? spinnerConfig.optString("ProxyPort", "").trim() : "";
                    if (portStr.isEmpty() && spinnerConfig != null) {
                        portStr = spinnerConfig.optString("ServerPort", "").trim();
                    }
                    targetPort = parsePortSafe(portStr, acc.port);
                }
            }

            // 3. Outbounds (Trojan vs VMess / VLESS)
            JSONArray outbounds = new JSONArray();
            JSONObject out = new JSONObject();
            out.put("protocol", acc.protocol);

            JSONObject outSettings = new JSONObject();

            if ("shadowsocks".equalsIgnoreCase(acc.protocol)) {
                JSONArray servers = new JSONArray();
                JSONObject serverNode = new JSONObject();
                serverNode.put("address", targetAddress);
                serverNode.put("port", targetPort);
                serverNode.put("method", acc.method != null && !acc.method.isEmpty() ? acc.method : "aes-256-gcm");
                serverNode.put("password", acc.uuid);
                serverNode.put("level", 8);
                servers.put(serverNode);
                outSettings.put("servers", servers);
            } else if ("trojan".equalsIgnoreCase(acc.protocol)) {
                JSONArray servers = new JSONArray();
                JSONObject serverNode = new JSONObject();
                serverNode.put("address", targetAddress);
                serverNode.put("port", targetPort);
                serverNode.put("password", acc.uuid);
                serverNode.put("level", 8);
                servers.put(serverNode);
                outSettings.put("servers", servers);
            } else {
                JSONArray vnext = new JSONArray();
                JSONObject serverNode = new JSONObject();
                serverNode.put("address", targetAddress);
                serverNode.put("port", targetPort);

                JSONArray users = new JSONArray();
                JSONObject user = new JSONObject();
                user.put("id", acc.uuid);
                user.put("alterId", 0);
                user.put("level", 8);

                if ("vmess".equalsIgnoreCase(acc.protocol)) {
                    user.put("security", "auto");
                } else {
                    user.put("encryption", "none");
                }
                users.put(user);

                serverNode.put("users", users);
                vnext.put(serverNode);
                outSettings.put("vnext", vnext);
            }
            out.put("settings", outSettings);

            // 4. Stream Settings
            JSONObject stream = new JSONObject();
            if ("shadowsocks".equalsIgnoreCase(acc.protocol)) {
                stream.put("network", "tcp");
                stream.put("security", "none");
                out.put("streamSettings", stream);
                out.put("tag", "proxy");
                outbounds.put(out);
                root.put("outbounds", outbounds);
                return root.toString(2);
            }
            stream.put("network", "ws");

            if (isConfigSSL) {
                stream.put("security", "tls");

                JSONObject tlsSettings = new JSONObject();
                tlsSettings.put("allowInsecure", true);
                String tlsServerName = effectiveSni;
                if (isOnering) {
                    String[] sniParts = effectiveSni.split(":");
                    if (sniParts.length >= 3 && !sniParts[2].trim().isEmpty()) {
                        tlsServerName = sniParts[2].trim();
                    } else if (sniParts.length >= 2 && !sniParts[1].trim().isEmpty()) {
                        tlsServerName = sniParts[1].trim();
                    }
                }
                tlsSettings.put("serverName", tlsServerName);
                stream.put("tlsSettings", tlsSettings);
            } else {
                stream.put("security", "none");
            }

            JSONObject wsSettings = new JSONObject();
            wsSettings.put("path", acc.path != null && !acc.path.isEmpty() ? acc.path : "/");

            // Header Host WebSocket:
            // - Mode Onering ("onering:domain-vps:bug") -> ambil segmen ke-2 ("domain-vps")
            // - Mode SSL Standar -> pakai domain Host asli bawaan akun (accountHostDomain)
            String wsHostHeader;
            if (isOnering) {
                String[] parts = effectiveSni.split(":");
                wsHostHeader = (parts.length >= 2 && !parts[1].trim().isEmpty())
                        ? parts[1].trim()
                        : accountHostDomain;
            } else {
                wsHostHeader = accountHostDomain;
            }

            JSONObject headers = new JSONObject();
            headers.put("Host", wsHostHeader);
            wsSettings.put("headers", headers);
            stream.put("wsSettings", wsSettings);

            out.put("streamSettings", stream);

            // Aktifkan Mux khusus V2Ray + SlowDNS
            JSONObject mux = new JSONObject();
            if (isV2RaySlowDns) {
                mux.put("enabled", true);
                mux.put("concurrency", 8);
            } else {
                mux.put("enabled", false);
            }
            out.put("mux", mux);
            out.put("tag", "proxy");

            outbounds.put(out);
            root.put("outbounds", outbounds);

            // 5. Policy
            JSONObject policy = new JSONObject();
            JSONObject levels = new JSONObject();
            JSONObject lvl8 = new JSONObject();
            lvl8.put("connIdle", 300);
            lvl8.put("downlinkOnly", 1);
            lvl8.put("handshake", 4);
            lvl8.put("uplinkOnly", 1);
            levels.put("8", lvl8);
            policy.put("levels", levels);
            root.put("policy", policy);

            return root.toString(2);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String getBestAccountHost(V2RayAccount acc, String parsedWsHost, String parsedSni) {
        if (parsedWsHost != null && !parsedWsHost.isEmpty()
                && !parsedWsHost.startsWith("onering:") && !isIpAddress(parsedWsHost)) {
            return parsedWsHost;
        }
        if (parsedSni != null && !parsedSni.isEmpty()
                && !parsedSni.startsWith("onering:") && !isIpAddress(parsedSni)) {
            return parsedSni;
        }
        if (acc.host != null && !acc.host.isEmpty()) {
            return acc.host.trim();
        }
        return parsedWsHost != null ? parsedWsHost : "";
    }

    private static boolean isIpAddress(String value) {
        return value != null && value.matches("^\\d{1,3}(\\.\\d{1,3}){3}$");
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
}
