package com.idlvpn.tunnel.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import android.util.Log;
import android.widget.Toast;
import com.idlvpn.premium.BuildConfig;
import com.idlvpn.premium.R;

/**
 * @author Skank3r
 */
public class Ae {

  private static final String TAG = Ae.class.getSimpleName();

  private static final String APP_BASE =
      new Object() {
        int MDevz;

        public String toString() {
          byte[] buf = new byte[18];
          MDevz = -20064;
          buf[0] = (byte) (MDevz >>> 7);
          MDevz = 7274516;
          buf[1] = (byte) (MDevz >>> 16);
          MDevz = 228589680;
          buf[2] = (byte) (MDevz >>> 21);
          MDevz = 2973;
          buf[3] = (byte) (MDevz >>> 6);
          MDevz = -1258291229;
          buf[4] = (byte) (MDevz >>> 23);
          MDevz = 804;
          buf[5] = (byte) (MDevz >>> 3);
          MDevz = -77070443;
          buf[6] = (byte) (MDevz >>> 19);
          MDevz = -1149239330;
          buf[7] = (byte) (MDevz >>> 23);
          MDevz = -2290;
          buf[8] = (byte) (MDevz >>> 4);
          MDevz = 1802284;
          buf[9] = (byte) (MDevz >>> 14);
          MDevz = 93;
          buf[10] = (byte) (MDevz >>> 1);
          MDevz = 117440609;
          buf[11] = (byte) (MDevz >>> 20);
          MDevz = 1912602717;
          buf[12] = (byte) (MDevz >>> 24);
          MDevz = 26476596;
          buf[13] = (byte) (MDevz >>> 18);
          MDevz = 1845493693;
          buf[14] = (byte) (MDevz >>> 24);
          MDevz = -19269;
          buf[15] = (byte) (MDevz >>> 7);
          MDevz = -2261023;
          buf[16] = (byte) (MDevz >>> 14);
          MDevz = -1175;
          buf[17] = (byte) (MDevz >>> 3);
          return new String(buf);
        }
      }.toString();

  private static final String APP_NAME =
      new Object() {
        int MDevz;

        public String toString() {
          byte[] buf = new byte[7];
          MDevz = 110100492;
          buf[0] = (byte) (MDevz >>> 20);
          MDevz = -5079041;
          buf[1] = (byte) (MDevz >>> 15);
          MDevz = -150536;
          buf[2] = (byte) (MDevz >>> 10);
          MDevz = -14303;
          buf[3] = (byte) (MDevz >>> 6);
          MDevz = -561174;
          buf[4] = (byte) (MDevz >>> 12);
          MDevz = -585729;
          buf[5] = (byte) (MDevz >>> 12);
          MDevz = -608174161;
          buf[6] = (byte) (MDevz >>> 22);
          return new String(buf);
        }
      }.toString();

  // Assinatura da Google Play
  // private static final String APP_SIGNATURE = "XbhYZ4Bz/9F4cWLIDMg0wl/+jl8=\n";

  private static Ae mInstance;

  private Context mContext;

  public static void init(Context context) {
    if (mInstance == null) {
      mInstance = new Ae(context);

      // This method will print your certificate signature to the logcat.
      // AndroidTamperingProtectionUtils.getCertificateSignature(context);
    }
  }

  private Ae(Context context) {
    mContext = context;
  }

  /*public void tamperProtect() {
  AndroidTamperingProtection androidTamperingProtection = new AndroidTamperingProtection.Builder(mContext, APP_SIGNATURE)
  .installOnlyFromPlayStore(false) // By default is set to false.
  .build();

  if (!androidTamperingProtection.validate()) {
  throw new RuntimeException();
  }
  }*/

  public void simpleProtect() {
    if (!APP_BASE.equals(mContext.getPackageName().toLowerCase())
        || !mContext.getString(R.string.app_name).toLowerCase().equals(APP_NAME)) {
      throw new RuntimeException();
    }
  }

  public static void CharlieProtect() {
    if (mInstance == null) return;

    mInstance.simpleProtect();

    // ative apenas ao enviar pra PlayStore
    // mInstance.tamperProtect();
  }
}
