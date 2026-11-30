package com.idlvpn.tunnel.config;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import com.idlvpn.tunnel.util.securepreferences.SecurePreferences;
import com.idlvpn.tunnel.util.securepreferences.model.SecurityConfig;

/** Configurações */
public class Settings implements SettingsConstants {
  private Context mContext;
  private SharedPreferences mPrefs;
  private SecurePreferences mPrefsPrivate;
  public static String PINGER;
  private static SecurityConfig minimumConfig = new SecurityConfig.Builder("fubgf777gf6").build();

  public Settings(Context context) {
    mContext = context;

    mPrefs = PreferenceManager.getDefaultSharedPreferences(mContext);
    mPrefsPrivate = SecurePreferences.getInstance(mContext, "SecureData", minimumConfig);
  }

  public String getPrivString(String key) {
    String defaultStr = "";

    switch (key) {
      case PORTA_LOCAL_KEY:
        defaultStr = "1080";
        break;
    }

    return mPrefsPrivate.getString(key, defaultStr);
  }

  public SecurePreferences getPrefsPrivate() {
    return mPrefsPrivate;
  }

  public boolean setAutoPing() {
    return mPrefs.getBoolean(AUTO_PINGER, true);
  }

  public String setPinger() {
    return mPrefs.getString(PINGER, "");
  }

  /** Config File */
  public String getMensagemConfigExportar() {
    return mPrefs.getString(CONFIG_MENSAGEM_EXPORTAR_KEY, "");
  }

  public void setMensagemConfigExportar(String str) {
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putString(CONFIG_MENSAGEM_EXPORTAR_KEY, str);
    editor.commit();
  }

  /** Geral */
  public boolean getModoDebug() {
    return mPrefs.getBoolean(MODO_DEBUG_KEY, false);
  }

  public void setModoDebug(boolean is) {
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putBoolean(MODO_DEBUG_KEY, is);
    editor.commit();
  }

  public int getMaximoThreadsSocks() {
    String n = mPrefs.getString(MAXIMO_THREADS_KEY, "8th");
    if (n == null || n.isEmpty()) {
      n = "8th";
    }
    return Integer.parseInt(n.replace("th", ""));
  }

  public boolean getHideLog() {
    return mPrefs.getBoolean(HIDE_LOG_KEY, false);
  }

  public boolean getAutoClearLog() {
    return mPrefs.getBoolean(AUTO_CLEAR_LOGS_KEY, false);
  }

  public boolean getIsFilterApps() {
    return mPrefs.getBoolean(FILTER_APPS, false);
  }

  public boolean getIsFilterBypassMode() {
    return mPrefs.getBoolean(FILTER_BYPASS_MODE, false);
  }

  public String[] getFilterApps() {
    String txt = mPrefs.getString(FILTER_APPS_LIST, "");
    if (txt.isEmpty()) {
      return new String[] {};
    } else {
      return txt.split("\n");
    }
  }

  public boolean getIsTetheringSubnet() {
    return mPrefs.getBoolean(TETHERING_SUBNET, false);
  }

  public boolean getIsDisabledDelaySSH() {
    return mPrefs.getBoolean(DISABLE_DELAY_KEY, false);
  }

  public boolean sshCompression() {
    return mPrefs.getBoolean(SSH_COMPRESSION, true);
  }

  public boolean getWakelock() {
    return mPrefs.getBoolean(WAKELOCK_KEY, false);
  }

  public boolean speedmeter() {
    return mPrefs.getBoolean(SPEED_METER, false);
  }

  /** Vpn Settings */
  public boolean getVpnDnsForward() {
    return mPrefs.getBoolean(DNSFORWARD_KEY, true);
  }

  public void setVpnDnsForward(boolean use) {
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putBoolean(DNSFORWARD_KEY, use);
    editor.apply();
  }

  public String getVpnDnsResolver2() {
    return mPrefs.getString(DNSRESOLVER_KEY2, "8.8.4.4");
  }

  public String getVpnDnsResolver1() {
    return mPrefs.getString(DNSRESOLVER_KEY1, "8.8.8.8");
  }

  public void setVpnDnsResolver2(String str) {
    if (str == null || str.isEmpty()) {
      str = "8.8.4.4";
    }
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putString(DNSRESOLVER_KEY2, str);
    editor.apply();
  }

  public void setVpnDnsResolver1(String str) {
    if (str == null || str.isEmpty()) {
      str = "8.8.8.8";
    }
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putString(DNSRESOLVER_KEY1, str);
    editor.apply();
  }

  public boolean getVpnUdpForward() {
    return mPrefs.getBoolean(UDPFORWARD_KEY, false);
  }

  public void setVpnUdpForward(boolean use) {
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putBoolean(UDPFORWARD_KEY, use);
    editor.commit();
  }

  public String getVpnUdpResolver() {
    return mPrefs.getString(UDPRESOLVER_KEY, "127.0.0.1:7100");
  }

  public void setVpnUdpResolver(String str) {
    if (str == null || str.isEmpty()) {
      str = "127.0.0.1:7100";
    }
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putString(UDPRESOLVER_KEY, str);
    editor.commit();
  }

  public boolean getBypass() {
    return mPrefs.getBoolean(BYPASS_KEY, false);
  }

  public void setBypass(boolean use) {
    SharedPreferences.Editor editor = mPrefs.edit();
    editor.putBoolean(BYPASS_KEY, use);
    editor.commit();
  }

  /** SSH Settings */
  public String getSSHKeypath() {
    return mPrefs.getString(KEYPATH_KEY, "");
  }

  public int getSSHPinger() {
    String ping = mPrefs.getString(PINGER_KEY, "3");
    if (ping == null || ping.isEmpty()) {
      ping = "3";
    }
    return Integer.parseInt(ping);
  }

  /** Utils */
  public static void setDefaultConfig(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    SharedPreferences.Editor editor = prefs.edit();

    editor.putBoolean(DNSFORWARD_KEY, false);
    editor.putString(DNSRESOLVER_KEY1, "8.8.8.8");
    editor.putString(DNSRESOLVER_KEY2, "8.8.4.4");
    editor.putBoolean(UDPFORWARD_KEY, false);
    editor.putString(UDPRESOLVER_KEY, "127.0.0.1:7100");
    editor.putString(MAXIMO_THREADS_KEY, "8th");
    editor.remove(MODO_DEBUG_KEY);
    editor.putBoolean(AUTO_PINGER, false);
    editor.putString(PINGER, "clients3.google.com");
    editor.putString(PINGER_KEY, "3");
    editor.remove(AUTO_CLEAR_LOGS_KEY);
    editor.remove(FILTER_APPS);
    editor.remove(FILTER_BYPASS_MODE);
    editor.remove(FILTER_APPS_LIST);
    editor.remove(TETHERING_SUBNET);
    editor.remove(DISABLE_DELAY_KEY);
    editor.putBoolean(WAKELOCK_KEY, false);
    editor.putBoolean(SSH_COMPRESSION, false);
    editor.putBoolean(SPEED_METER, false);
    editor.remove(HIDE_LOG_KEY);
    editor.commit();
  }

  public static void clearSettings(Context context) {
    SharedPreferences priv = SecurePreferences.getInstance(context, "SecureData", minimumConfig);
    SharedPreferences.Editor edit = priv.edit();
    edit.clear();
    edit.commit();
  }
}
