package com.idlvpn.premium.util;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;
import com.idlvpn.tunnel.MainService;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;

public class Utils {
  public static String CurrentSMSVersion = "00";

  public static PackageInfo getAppInfo(Object p0) {
    return null;
  }

  @SuppressLint("NewApi")
  @SuppressWarnings("deprecation")
  public static void copyToClipboard(Context context, String text) throws Exception {
    int sdk = android.os.Build.VERSION.SDK_INT;

    if (sdk < android.os.Build.VERSION_CODES.HONEYCOMB) {
      android.text.ClipboardManager clipboard =
          (android.text.ClipboardManager) context.getSystemService(context.CLIPBOARD_SERVICE);
      clipboard.setText(text);
    } else {
      android.content.ClipboardManager clipboard =
          (android.content.ClipboardManager) context.getSystemService(context.CLIPBOARD_SERVICE);
      android.content.ClipData clip = android.content.ClipData.newPlainText("Message", text);
      clipboard.setPrimaryClip(clip);
    }
  }

  public static void overrideFont(
      Context context, String defaultFontNameToOverride, String customFontFileNameInAssets) {
    try {
      final Typeface customFontTypeface =
          Typeface.createFromAsset(context.getAssets(), customFontFileNameInAssets);

      final Field defaultFontTypefaceField =
          Typeface.class.getDeclaredField(defaultFontNameToOverride);
      defaultFontTypefaceField.setAccessible(true);
      defaultFontTypefaceField.set(null, customFontTypeface);
    } catch (Exception e) {
      Toast.makeText(context, e.getMessage(), 0).show();
    }
  }

  public static String byteCountToDisplaySize(long bytes, boolean si) {
    // http://stackoverflow.com/questions/3758606/how-to-convert-byte-size-into-human-readable-format-in-java/3758880#3758880
    int unit = si ? 1000 : 1024;
    if (bytes < unit) return bytes + " B";
    int exp = (int) (Math.log(bytes) / Math.log(unit));
    String pre = (si ? "kMGTPE" : "KMGTPE").charAt(exp - 1) + (si ? "" : "i");
    return String.format("%.1f %sB", bytes / Math.pow(unit, exp), pre);
  }

  public static PackageInfo getAppInfo(Context context) {
    try {
      return context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
    } catch (PackageManager.NameNotFoundException e) {
      throw new RuntimeException(e);
    }
  }

  public static String readFromAssets(Context context, String filename) throws IOException {
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(context.getAssets().open(filename)));

    // do reading, usually loop until end of file reading
    StringBuilder sb = new StringBuilder();
    String mLine = reader.readLine();
    while (mLine != null) {
      sb.append(mLine + '\n'); // process line
      mLine = reader.readLine();
    }
    reader.close();
    return sb.toString();
  }

  public static void hideKeyboard(Activity activity) {
    InputMethodManager inputManager =
        (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);

    if (activity.getWindow().getAttributes().softInputMode
        != WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN) {
      if (activity.getCurrentFocus() != null)
        inputManager.hideSoftInputFromWindow(activity.getCurrentFocus().getWindowToken(), 0);
    }
  }

  public static void exitAll(Activity activity) {
    Intent stopTunnel = new Intent(MainService.TUNNEL_SSH_STOP_SERVICE);
    LocalBroadcastManager.getInstance(activity).sendBroadcast(stopTunnel);

    if (Build.VERSION.SDK_INT >= 16) {
      activity.finishAffinity();
    }

    System.exit(0);
  }
}
