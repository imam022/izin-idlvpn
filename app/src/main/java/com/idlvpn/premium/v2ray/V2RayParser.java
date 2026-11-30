package com.idlvpn.premium.v2ray;

import android.net.Uri;
import android.util.Base64;
import org.json.JSONObject;

public class V2RayParser {

    public static boolean isV2RayLink(String raw) {
        if (raw == null) return false;
        String trimmed = raw.trim();
        return trimmed.startsWith("vless://") 
            || trimmed.startsWith("vmess://") 
            || trimmed.startsWith("trojan://");
    }

    public static V2RayAccount parse(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();

        boolean isSlowDns = false;
        int dnsTagIndex = trimmed.indexOf("#dns://");
        if (dnsTagIndex != -1) {
            isSlowDns = true;
            trimmed = trimmed.substring(0, dnsTagIndex).trim();
        }

        V2RayAccount acc = null;
        try {
            if (trimmed.startsWith("vless://")) {
                acc = parseVless(trimmed);
            } else if (trimmed.startsWith("vmess://")) {
                acc = parseVmess(trimmed);
            } else if (trimmed.startsWith("trojan://")) {
                acc = parseTrojan(trimmed);
            }

            if (acc != null && isSlowDns) {
                if (acc.sni == null || acc.sni.isEmpty()) {
                    acc.sni = acc.host;
                }
                acc.host = "127.0.0.1";
                acc.port = 2222;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return acc;
    }

    private static V2RayAccount parseVless(String link) {
        try {
            Uri uri = Uri.parse(link);
            V2RayAccount acc = new V2RayAccount();
            acc.protocol = "vless";
            acc.uuid = uri.getUserInfo();
            acc.host = uri.getHost();
            acc.port = uri.getPort() != -1 ? uri.getPort() : 443;

            String path = uri.getQueryParameter("path");
            acc.path = (path != null && !path.isEmpty()) ? path : "/";

            String sni = uri.getQueryParameter("sni");
            String wsHost = uri.getQueryParameter("host");

            if (wsHost != null && !wsHost.trim().isEmpty() && sni != null && !sni.trim().isEmpty()
                    && !wsHost.trim().equalsIgnoreCase(sni.trim())) {
                acc.sni = wsHost.trim() + "|" + sni.trim();
            } else if (sni != null && !sni.trim().isEmpty()) {
                acc.sni = sni.trim();
            } else if (wsHost != null && !wsHost.trim().isEmpty()) {
                acc.sni = wsHost.trim();
            } else {
                acc.sni = acc.host;
            }

            String security = uri.getQueryParameter("security");
            if ((security == null || security.isEmpty()) && acc.sni != null && acc.sni.contains("onering:")) {
                security = "tls";
            }
            acc.security = (security != null && !security.isEmpty()) ? security : "none";

            return acc;
        } catch (Exception e) {
            return null;
        }
    }

    private static V2RayAccount parseVmess(String link) {
        try {
            String rawPayload = link.substring(8).trim();

            // Jika mengandung '@' dan '?', parsing sebagai format URI standar (vmess://uuid@host:port?...)
            if (rawPayload.contains("@")) {
                Uri uri = Uri.parse("vmess://" + rawPayload);
                V2RayAccount acc = new V2RayAccount();
                acc.protocol = "vmess";
                acc.uuid = uri.getUserInfo();
                acc.host = uri.getHost();
                acc.port = uri.getPort() != -1 ? uri.getPort() : 443;

                String path = uri.getQueryParameter("path");
                acc.path = (path != null && !path.isEmpty()) ? path : "/";

                String sni = uri.getQueryParameter("sni");
                String wsHost = uri.getQueryParameter("host");

                if (wsHost != null && !wsHost.trim().isEmpty() && sni != null && !sni.trim().isEmpty()
                        && !wsHost.trim().equalsIgnoreCase(sni.trim())) {
                    acc.sni = wsHost.trim() + "|" + sni.trim();
                } else if (sni != null && !sni.trim().isEmpty()) {
                    acc.sni = sni.trim();
                } else if (wsHost != null && !wsHost.trim().isEmpty()) {
                    acc.sni = wsHost.trim();
                } else {
                    acc.sni = acc.host;
                }

                String security = uri.getQueryParameter("security");
                if ((security == null || security.isEmpty()) && acc.sni != null && acc.sni.contains("onering:")) {
                    security = "tls";
                }
                acc.security = "tls".equalsIgnoreCase(security) ? "tls" : "none";
                return acc;
            }

            // Format standar Base64 JSON
            int hashIdx = rawPayload.indexOf("#");
            if (hashIdx != -1) {
                rawPayload = rawPayload.substring(0, hashIdx).trim();
            }
            byte[] data = Base64.decode(rawPayload, Base64.DEFAULT);
            JSONObject json = new JSONObject(new String(data, "UTF-8"));

            V2RayAccount acc = new V2RayAccount();
            acc.protocol = "vmess";
            acc.uuid = json.optString("id");
            acc.host = json.optString("add");
            acc.port = json.optInt("port", 443);

            String path = json.optString("path", "/");
            acc.path = path.isEmpty() ? "/" : path;

            String sni = json.optString("sni", "").trim();
            String hostHeader = json.optString("host", "").trim();

            if (!hostHeader.isEmpty() && !sni.isEmpty() && !hostHeader.equalsIgnoreCase(sni)) {
                acc.sni = hostHeader + "|" + sni;
            } else if (!sni.isEmpty()) {
                acc.sni = sni;
            } else if (!hostHeader.isEmpty()) {
                acc.sni = hostHeader;
            } else {
                acc.sni = acc.host;
            }

            String tls = json.optString("tls", "").trim();
            if (tls.isEmpty() && acc.sni != null && acc.sni.contains("onering:")) {
                tls = "tls";
            }
            acc.security = "tls".equalsIgnoreCase(tls) ? "tls" : "none";

            return acc;
        } catch (Exception e) {
            return null;
        }
    }

    private static V2RayAccount parseTrojan(String link) {
        try {
            Uri uri = Uri.parse(link);
            V2RayAccount acc = new V2RayAccount();
            acc.protocol = "trojan";
            acc.uuid = uri.getUserInfo();
            acc.host = uri.getHost();
            acc.port = uri.getPort() != -1 ? uri.getPort() : 443;

            String path = uri.getQueryParameter("path");
            acc.path = (path != null && !path.isEmpty()) ? path : "/";

            String sni = uri.getQueryParameter("sni");
            if (sni == null || sni.isEmpty()) {
                sni = uri.getQueryParameter("peer");
            }
            String wsHost = uri.getQueryParameter("host");

            if (wsHost != null && !wsHost.trim().isEmpty() && sni != null && !sni.trim().isEmpty()
                    && !wsHost.trim().equalsIgnoreCase(sni.trim())) {
                acc.sni = wsHost.trim() + "|" + sni.trim();
            } else if (sni != null && !sni.trim().isEmpty()) {
                acc.sni = sni.trim();
            } else if (wsHost != null && !wsHost.trim().isEmpty()) {
                acc.sni = wsHost.trim();
            } else {
                acc.sni = acc.host;
            }

            String security = uri.getQueryParameter("security");
            acc.security = (security != null && !security.isEmpty()) ? security : "tls";

            return acc;
        } catch (Exception e) {
            return null;
        }
    }
}
