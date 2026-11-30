package com.idlvpn.premium;


import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import com.idlvpn.premium.preference.SettingsPreference;
import com.idlvpn.tunnel.logger.SkStatus;
import android.content.Context;
import android.content.pm.PackageInfo;
import com.idlvpn.premium.util.Utils;
import android.os.Build;
import android.content.pm.PackageManager;
import android.util.Log;

import android.content.res.Configuration;
import android.text.style.UpdateAppearance;
import com.idlvpn.tunnel.config.Settings;

public class MyApplication extends Application
{
	public static final String PREFS_GERAL = "PREFS_GERAL";
	public static final String ADS_UNITID_INTERSTITIAL_MAIN = "ca-app-pub-2245398304049642/9025125587idl";
	public static final String ADS_UNITID_BANNER_MAIN = "ca-app-pub-2245398304049642/3185447877idl";
    public static final String ADS_UNITID_BANNER_ABOUT = "ca-app-pub-2245398304049642/3185447877idl";
    public static final String ADS_UNITID_BANNER_TEST = "ca-app-pub-2245398304049642/3185447877idl";
	
	public static final boolean DEBUG = true;
	public static final String UPDATE_LINK = "http://sshbrasil.com.br/sbrinjector.jsonidl";
	private static Context app;

	private Settings mConfig;


	/*static {
	 AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
	 }*/

	@Override
	public void onCreate() {
		super.onCreate();
		
		app = getApplicationContext();
		mConfig = new Settings(this);
	}

	@Override
	protected void attachBaseContext(Context base) {

	}

	@Override
	public void onConfigurationChanged(Configuration newConfig) {
		super.onConfigurationChanged(newConfig);

	}

	public static Context getApp() {
		return app;
	}

}
