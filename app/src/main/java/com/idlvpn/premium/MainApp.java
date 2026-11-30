package com.idlvpn.premium;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;

import com.idlvpn.tunnel.MainCore;
import com.idlvpn.premium.util.Utils;
import com.idlvpn.tunnel.config.ExceptionHandler;
import com.idlvpn.tunnel.util.Ae;

public class MainApp extends Application {
  private static final String TAG = MainApp.class.getSimpleName();
  public static final String PREFS_GERAL = "SocksHttpGERAL";
  public static final String APP_FLURRY_KEY = "RQQ8J9Q2N4RH827G32X9";
  private static MainApp mApp;

  @Override
  public void onCreate() {
    Ae.init(this);
    super.onCreate();
    mApp = this;
    MainCore.init(this);

    Thread.setDefaultUncaughtExceptionHandler(new ExceptionHandler(this));
    //Utils.overrideFont(getApplicationContext(), "SERIF");
  }

  public static MainApp getApp() {
    return mApp;
  }
}
