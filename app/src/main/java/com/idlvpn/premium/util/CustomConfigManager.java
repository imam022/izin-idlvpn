package com.idlvpn.premium.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONObject;

public class CustomConfigManager {
    private static final String PREF_CUSTOM = "idlvpn_user_custom_prefs";
    private static final String IDL_MAGIC_HEADER = "IDLVPN_CFG_V1:";
    private static final String IDL_CRYPTO_PASS = ConfigUtil.PASSWORD + "_IDL_CUSTOM_2026";

    public static final String MODE_DIRECT = "DIRECT";
    public static final String MODE_INJECT = "INJECT";
    public static final String MODE_SSL = "SSL";
    public static final String MODE_ENHANCED = "ENHANCED"; // SSL + Payload
    public static final String MODE_SLOWDNS = "SLOWDNS";
    public static final String MODE_V2RAY = "V2RAY";

    private final Context context;
    private final SharedPreferences prefs;

    public CustomConfigManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREF_CUSTOM, Context.MODE_PRIVATE);
    }

    public boolean hasCustomConfig() {
        return prefs.getBoolean("has_custom", false);
    }

    public String getConfigName() {
        return prefs.getString("cfg_name", "Custom Config (Racik Sendiri)");
    }

    public String getMode() {
        return prefs.getString("cfg_mode", MODE_INJECT);
    }

    public String getServerHost() {
        return prefs.getString("cfg_host", "");
    }

    public String getServerPort() {
        return prefs.getString("cfg_port", "80");
    }

    public String getSslPort() {
        return prefs.getString("cfg_ssl_port", "443");
    }

    public String getProxyIp() {
        return prefs.getString("cfg_proxy_ip", "");
    }

    public String getProxyPort() {
        return prefs.getString("cfg_proxy_port", "80");
    }

    public String getPayload() {
        return prefs.getString("cfg_payload", "");
    }

    public String getSni() {
        return prefs.getString("cfg_sni", "");
    }

    public String getNameserver() {
        return prefs.getString("cfg_ns", "");
    }

    public String getPublicKey() {
        return prefs.getString("cfg_pubkey", "");
    }

    public String getDnsResolver() {
        return prefs.getString("cfg_dns", "auto#null");
    }

    public String getPresetAccount() {
        return prefs.getString("cfg_account", "");
    }

    public String getAuthor() {
        return prefs.getString("cfg_author", "");
    }

    public String getNote() {
        return prefs.getString("cfg_note", "");
    }

    public long getExpireTimestamp() {
        return prefs.getLong("cfg_expire", 0L);
    }

    public boolean isLockProxy() {
        return prefs.getBoolean("lock_proxy", false);
    }

    public boolean isLockPayload() {
        return prefs.getBoolean("lock_payload", false);
    }

    public boolean isLockSni() {
        return prefs.getBoolean("lock_sni", false);
    }

    public boolean isLockSlowDns() {
        return prefs.getBoolean("lock_slowdns", false);
    }

    public boolean isLockAccount() {
        return prefs.getBoolean("lock_account", false);
    }

    public boolean isAnyFieldLocked() {
        return isLockProxy() || isLockPayload() || isLockSni() || isLockSlowDns() || isLockAccount();
    }

    public boolean isExpired() {
        long exp = getExpireTimestamp();
        return exp > 0 && System.currentTimeMillis() > exp;
    }

    public void saveCustomConfig(
            String name,
            String mode,
            String host,
            String port,
            String sslPort,
            String proxyIp,
            String proxyPort,
            String payload,
            String sni,
            String ns,
            String pubKey,
            String dnsResolver,
            String account,
            String author,
            String note,
            long expireTimestamp,
            boolean lockProxy,
            boolean lockPayload,
            boolean lockSni,
            boolean lockSlowDns,
            boolean lockAccount) {
        prefs.edit()
                .putBoolean("has_custom", true)
                .putString("cfg_name", name == null || name.trim().isEmpty() ? "Custom Config" : name.trim())
                .putString("cfg_mode", mode)
                .putString("cfg_host", host == null ? "" : host.trim())
                .putString("cfg_port", port == null || port.trim().isEmpty() ? "80" : port.trim())
                .putString("cfg_ssl_port", sslPort == null || sslPort.trim().isEmpty() ? "443" : sslPort.trim())
                .putString("cfg_proxy_ip", proxyIp == null ? "" : proxyIp.trim())
                .putString("cfg_proxy_port", proxyPort == null || proxyPort.trim().isEmpty() ? "80" : proxyPort.trim())
                .putString("cfg_payload", payload == null ? "" : payload)
                .putString("cfg_sni", sni == null ? "" : sni.trim())
                .putString("cfg_ns", ns == null ? "" : ns.trim())
                .putString("cfg_pubkey", pubKey == null ? "" : pubKey.trim())
                .putString("cfg_dns", dnsResolver == null || dnsResolver.trim().isEmpty() ? "auto#null" : dnsResolver.trim())
                .putString("cfg_account", account == null ? "" : account.trim())
                .putString("cfg_author", author == null ? "" : author.trim())
                .putString("cfg_note", note == null ? "" : note.trim())
                .putLong("cfg_expire", expireTimestamp)
                .putBoolean("lock_proxy", lockProxy)
                .putBoolean("lock_payload", lockPayload)
                .putBoolean("lock_sni", lockSni)
                .putBoolean("lock_slowdns", lockSlowDns)
                .putBoolean("lock_account", lockAccount)
                .apply();
    }

    public void clearCustomConfig() {
        prefs.edit().clear().apply();
    }

    public JSONObject buildServerJsonObject() {
        JSONObject obj = new JSONObject();
        try {
            String displayName = hasCustomConfig()
                    ? "⚙ " + getConfigName()
                    : "⚙ Custom Config (Racik Sendiri)";
            obj.put("Name", displayName);
            obj.put("FLAG", "custom");
            obj.put("ServerIP", getServerHost());
            obj.put("ServerPort", getServerPort());
            obj.put("SSLPort", getSslPort());
            obj.put("ProxyIP", getProxyIp());
            obj.put("ProxyPort", getProxyPort());
            obj.put("Payload", getPayload());
            obj.put("Slowchave", MODE_SLOWDNS.equals(getMode()) ? getPublicKey() : getSni());
            obj.put("Nameserver", getNameserver());
            obj.put("Slowdns", getDnsResolver());
            obj.put("SNI", getSni());
            obj.put("isCustomUser", true);

            String mode = getMode();
            obj.put("isDirect", MODE_DIRECT.equals(mode));
            obj.put("isInject", MODE_INJECT.equals(mode) || MODE_V2RAY.equals(mode));
            obj.put("isSSL", MODE_SSL.equals(mode));
            obj.put("isPayloadSSL", MODE_ENHANCED.equals(mode));
            obj.put("isSlow", MODE_SLOWDNS.equals(mode));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return obj;
    }

    public File exportToIdlFile(
            String fileName,
            String configName,
            String mode,
            String host,
            String port,
            String sslPort,
            String proxyIp,
            String proxyPort,
            String payload,
            String sni,
            String ns,
            String pubKey,
            String dnsResolver,
            String account,
            String author,
            String note,
            long expireTimestamp,
            boolean lockProxy,
            boolean lockPayload,
            boolean lockSni,
            boolean lockSlowDns,
            boolean lockAccount) throws Exception {

        JSONObject root = new JSONObject();
        root.put("version", 1);
        root.put("name", configName);
        root.put("mode", mode);
        root.put("host", host);
        root.put("port", port);
        root.put("sslPort", sslPort);
        root.put("proxyIp", proxyIp);
        root.put("proxyPort", proxyPort);
        root.put("payload", payload);
        root.put("sni", sni);
        root.put("ns", ns);
        root.put("pubKey", pubKey);
        root.put("dns", dnsResolver);
        root.put("account", account);
        root.put("author", author);
        root.put("note", note);
        root.put("expire", expireTimestamp);
        root.put("lockProxy", lockProxy);
        root.put("lockPayload", lockPayload);
        root.put("lockSni", lockSni);
        root.put("lockSlowDns", lockSlowDns);
        root.put("lockAccount", lockAccount);

        String encrypted = AESCrypt.encrypt(IDL_CRYPTO_PASS, root.toString());
        String finalContent = IDL_MAGIC_HEADER + encrypted;

        String safeName = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!safeName.toLowerCase(Locale.ROOT).endsWith(".idl")) {
            safeName = safeName + ".idl";
        }

        File exportDir = new File(context.getExternalCacheDir(), "idl_exports");
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }
        File outFile = new File(exportDir, safeName);
        OutputStream os = new FileOutputStream(outFile);
        os.write(finalContent.getBytes("UTF-8"));
        os.flush();
        os.close();
        return outFile;
    }

    public String importFromUri(Uri uri) throws Exception {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new Exception("Gagal membuka file .idl");
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line.trim());
        }
        reader.close();

        String raw = sb.toString().trim();
        if (!raw.startsWith(IDL_MAGIC_HEADER)) {
            throw new Exception("Format file .idl tidak valid atau rusak!");
        }

        String cipherText = raw.substring(IDL_MAGIC_HEADER.length());
        String decryptedJson = AESCrypt.decrypt(IDL_CRYPTO_PASS, cipherText);
        JSONObject root = new JSONObject(decryptedJson);

        long exp = root.optLong("expire", 0L);
        if (exp > 0 && System.currentTimeMillis() > exp) {
            String expStr = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date(exp));
            throw new Exception("Config .idl sudah kadaluarsa pada " + expStr);
        }

        boolean lPayload = root.optBoolean("lockPayload", false);
        boolean lSni = root.optBoolean("lockSni", false);
        // Jika file .idl lama belum punya key lockProxy, ikuti status kunci Payload/SNI agar tetap aman
        boolean lProxy = root.has("lockProxy") ? root.optBoolean("lockProxy", false) : (lPayload || lSni);

        saveCustomConfig(
                root.optString("name", "Imported Config"),
                root.optString("mode", MODE_INJECT),
                root.optString("host", ""),
                root.optString("port", "80"),
                root.optString("sslPort", "443"),
                root.optString("proxyIp", ""),
                root.optString("proxyPort", "80"),
                root.optString("payload", ""),
                root.optString("sni", ""),
                root.optString("ns", ""),
                root.optString("pubKey", ""),
                root.optString("dns", "auto#null"),
                root.optString("account", ""),
                root.optString("author", ""),
                root.optString("note", ""),
                exp,
                lProxy,
                lPayload,
                lSni,
                root.optBoolean("lockSlowDns", false),
                root.optBoolean("lockAccount", false));

        return getConfigName();
    }
}
