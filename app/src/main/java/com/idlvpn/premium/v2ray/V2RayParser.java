package com.idlvpn.premium.v2ray;

import android.net.Uri;
import android.util.Base64;
import org.json.JSONObject;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class V2RayParser {

    public static boolean isV2RayLink(String raw) {
        if (raw == null) return false;
        String trimmed = raw.trim().toLowerCase();
        return trimmed.startsWith("vless://")
            || trimmed.startsWith("vmess://")
            || trimmed.startsWith("trojan://")
            || trimmed.startsWith("ss://")
            || trimmed.startsWith("hysteria2://")
            || trimmed.startsWith("hy2://");
    }

    public static V2RayAccount parse(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();

        boolean isSlowDns = false;
        int dnsTagIndex = trimmed.toLowerCase().indexOf("#dns://");
        if (dnsTagIndex != -1) {
            isSlowDns = true;
            trimmed = trimmed.substring(0, dnsTagIndex).trim();
        }

        V2RayAccount acc = null;
        try {
            String lower = trimmed.toLowerCase();
            if (lower.startsWith("vless://")) {
                acc = parseVless(trimmed);
            } else if (lower.startsWith("vmess://")) {
                acc = parseVmess(trimmed);
            } else if (lower.startsWith("trojan://")) {
                acc = parseTrojan(trimmed);
            } else if (lower.startsWith("ss://")) {
                acc = parseShadowsocks(trimmed);
            } else if (lower.startsWith("hysteria2://") || lower.startsWith("hy2://")) {
                acc = parseHysteria2(trimmed);
            }

            if (acc != null && isSlowDns && !"hysteria2".equalsIgnoreCase(acc.protocol)) {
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

    private static V2RayAccount parseHysteria2(String link) {
        try {
            String normalized = link.replaceFirst("(?i)^hy2://", "hysteria2://");
            Uri uri = Uri.parse(normalized);

            V2RayAccount acc = new V2RayAccount();
            acc.protocol = "hysteria2";
            acc.host = uri.getHost();
            acc.port = uri.getPort() != -1 ? uri.getPort() : 443;

            String uInfo = uri.getUserInfo() != null ? uri.getUserInfo() : "";
            // Jika format username:password (mis. RexyHY:66b49709-...), ambil password setelah ':'
            if (uInfo.contains(":")) {
                acc.uuid = uInfo.substring(uInfo.indexOf(':') + 1).trim();
            } else {
                acc.uuid = uInfo.trim();
            }

            String sni = uri.getQueryParameter("sni");
            if (sni == null || sni.trim().isEmpty()) {
                sni = uri.getQueryParameter("peer");
            }
            acc.sni = (sni != null && !sni.trim().isEmpty()) ? sni.trim() : acc.host;
            acc.security = "tls";

            String obfs = uri.getQueryParameter("obfs");
            if (obfs != null && !obfs.trim().isEmpty()) {
                acc.obfs = obfs.trim();
            }
            String obfsPwd = uri.getQueryParameter("obfs-password");
            if (obfsPwd != null && !obfsPwd.trim().isEmpty()) {
                acc.obfsPassword = obfsPwd.trim();
            }

            return (acc.host != null && !acc.host.isEmpty()) ? acc : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static V2RayAccount parseShadowsocks(String link) {
        try {
            String body = link.substring(5).trim();
            int hashIdx = body.indexOf('#');
            if (hashIdx != -1) {
                body = body.substring(0, hashIdx).trim();
            }
            int qIdx = body.indexOf('?');
            if (qIdx != -1) {
                body = body.substring(0, qIdx).trim();
            }

            String userPart;
            String hostPortPart;

            if (body.contains("@")) {
                int atIdx = body.lastIndexOf('@');
                userPart = body.substring(0, atIdx);
                hostPortPart = body.substring(atIdx + 1);
                if (!userPart.contains(":")) {
                    byte[] decoded = Base64.decode(padBase64(userPart), Base64.URL_SAFE | Base64.NO_WRAP);
                    userPart = new String(decoded, StandardCharsets.UTF_8);
                } else {
                    userPart = URLDecoder.decode(userPart, "UTF-8");
                }
            } else {
                byte[] decoded = Base64.decode(padBase64(body), Base64.URL_SAFE | Base64.NO_WRAP);
                String full = new String(decoded, StandardCharsets.UTF_8);
                int atIdx = full.lastIndexOf('@');
                if (atIdx == -1) return null;
                userPart = full.substring(0, atIdx);
                hostPortPart = full.substring(atIdx + 1);
            }

            int colonUser = userPart.indexOf(':');
            int colonHost = hostPortPart.lastIndexOf(':');
            if (colonUser == -1 || colonHost == -1) return null;

            V2RayAccount acc = new V2RayAccount();
            acc.protocol = "shadowsocks";
            acc.method = userPart.substring(0, colonUser).trim();
            acc.uuid = userPart.substring(colonUser + 1).trim();
            acc.host = hostPortPart.substring(0, colonHost).replace("[", "").replace("]", "").trim();
            acc.port = Integer.parseInt(hostPortPart.substring(colonHost + 1).trim());
            acc.security = "none";
            acc.sni = acc.host;
            return acc;
        } catch (Exception e) {
            return null;
        }
    }

    private static String padBase64(String input) {
        String s = input.replace('-', '+').replace('_', '/');
        int mod = s.length() % 4;
        if (mod > 0) {
            s += "====".substring(mod);
        }
        return s;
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
