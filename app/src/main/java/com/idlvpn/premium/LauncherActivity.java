package com.idlvpn.premium;

import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.os.Handler;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.widget.TextView;
import com.idlvpn.premium.R;
import com.idlvpn.premium.activities.BaseActivity;

public class LauncherActivity extends BaseActivity {

  private Handler handler;
  private TextView versionTextView;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_splash_screen);
    displayAppVersion(this);
    handler = new Handler();
    handler.postDelayed(
        new Runnable() {
          @Override
          public void run() {
            Intent intent = new Intent(LauncherActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
          }
        },
        1500);
  }

  public void displayAppVersion(Context context) {
    try {
      PackageManager packageManager = context.getPackageManager();
      PackageInfo packageInfo = packageManager.getPackageInfo(context.getPackageName(), 0);

      // Mengambil versi aplikasi dan versi build
      String versionName = packageInfo.versionName; // Versi aplikasi
      int versionCode = packageInfo.versionCode; // Versi build aplikasi

      // Dapatkan referensi ke TextView dari layout
      versionTextView = findViewById(R.id.versiooon);

      // Tampilkan versi aplikasi dan versi build
      versionTextView.setText("App Version: " + versionName + " (" + versionCode + ")");
    } catch (PackageManager.NameNotFoundException e) {
      e.printStackTrace();
    }
  }
}
