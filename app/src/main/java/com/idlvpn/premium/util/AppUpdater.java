package com.idlvpn.premium.util;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import com.idlvpn.premium.BuildConfig;
import com.idlvpn.premium.R;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;
import smartdevelop.ir.eram.showcaseviewlib.config.Gravity;

public class AppUpdater {

  // URL RAW JSON DI GITHUB
  public static final String VERSION_JSON_URL =
      "https://raw.githubusercontent.com/imam022/Confiq/main/version.json";

  public static void checkUpdate(final Context context, final boolean isManualCheck) {
    new Thread(
            new Runnable() {
              @Override
              public void run() {
                HttpURLConnection conn = null;
                BufferedReader reader = null;
                try {
                  URL url = new URL(VERSION_JSON_URL);
                  conn = (HttpURLConnection) url.openConnection();
                  conn.setConnectTimeout(6000);
                  conn.setReadTimeout(6000);
                  conn.setRequestMethod("GET");

                  if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                      sb.append(line).append("\n");
                    }

                    JSONObject json = new JSONObject(sb.toString().trim());
                    final int serverVersionCode = json.optInt("versionCode", 0);
                    final String serverVersionName = json.optString("versionName", "");
                    final String changelog = json.optString("changelog", "Perbaikan bug dan stabilitas.");
                    final String apkUrl = json.optString("apkUrl", "");

                    int localVersionCode = 0;
                    try {
                      PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        localVersionCode = (int) pInfo.getLongVersionCode();
                      } else {
                        localVersionCode = pInfo.versionCode;
                      }
                    } catch (Exception ignored) {
                    }


                    if (serverVersionCode > localVersionCode) {
                      new Handler(Looper.getMainLooper())
                          .post(
                              new Runnable() {
                                @Override
                                public void run() {
                                  showUpdateDialog(context, serverVersionName, changelog, apkUrl);
                                }
                              });
                    } else if (isManualCheck) {
                      new Handler(Looper.getMainLooper())
                          .post(
                              new Runnable() {
                                @Override
                                public void run() {
                                  Toast.makeText(
                                          context,
                                          "Aplikasi sudah versi terbaru!",
                                          Toast.LENGTH_SHORT)
                                      .show();
                                }
                              });
                    }
                  }
                } catch (Exception e) {
                  if (isManualCheck) {
                    new Handler(Looper.getMainLooper())
                        .post(
                            new Runnable() {
                              @Override
                              public void run() {
                                Toast.makeText(
                                        context,
                                        "Gagal memeriksa pembaruan.",
                                        Toast.LENGTH_SHORT)
                                    .show();
                              }
                            });
                  }
                } finally {
                  if (reader != null) {
                    try {
                      reader.close();
                    } catch (Exception ignored) {
                    }
                  }
                  if (conn != null) conn.disconnect();
                }
              }
            })
        .start();
  }

  private static void showUpdateDialog(
      final Context context,
      String versionName,
      String changelog,
      final String apkUrl) {

    LayoutInflater inflater = LayoutInflater.from(context);
    View view = inflater.inflate(R.layout.help, (ViewGroup) null);
    AlertDialog.Builder builder = new AlertDialog.Builder(context);
    builder.setView(view);

    ImageView iv = view.findViewById(R.id.icon);
    TextView title = view.findViewById(R.id.title);
    TextView ms = view.findViewById(R.id.message);
    TextView bubu = view.findViewById(R.id.positiveTxt);

    if (iv != null) iv.setImageResource(R.drawable.ic_bell_ring);
    if (title != null) title.setText("PEMBARUAN BARU v" + versionName);
    if (ms != null) ms.setText(changelog);
    if (bubu != null) bubu.setText("Update Sekarang");

    final AlertDialog alert = builder.create();
    alert.setCanceledOnTouchOutside(false);
    if (alert.getWindow() != null) {
      alert.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      alert.getWindow().setGravity(Gravity.CENTER);
      alert.getWindow().getAttributes().windowAnimations = R.style.dialog;
    }
    alert.show();

    if (bubu != null) {
      bubu.setOnClickListener(
          new View.OnClickListener() {
            @Override
            public void onClick(View v) {
              alert.dismiss();
              startDownloadApk(context, apkUrl);
            }
          });
    }
  }

  private static void startDownloadApk(final Context context, String apkUrl) {
    Toast.makeText(context, "Mulai mengunduh update aplikasi...", Toast.LENGTH_SHORT).show();

    // Simpan file sementara di folder Download
    String fileName = "IDLVPN_Update.apk";
    File file = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName);
    if (file.exists()) {
      file.delete();
    }

    Uri downloadUri = Uri.parse(apkUrl);
    DownloadManager.Request request = new DownloadManager.Request(downloadUri);
    request.setTitle("Mengunduh IDL VPN Update");
    request.setDescription("Harap tunggu hingga proses unduh selesai...");
    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
    request.setDestinationUri(Uri.fromFile(file));

    final DownloadManager manager =
        (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
    if (manager != null) {
      final long downloadId = manager.enqueue(request);

      BroadcastReceiver onComplete =
          new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
              long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
              if (downloadId == id) {
                try {
                  context.unregisterReceiver(this);
                } catch (Exception ignored) {
                }
                installApk(context, file);
              }
            }
          };

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.registerReceiver(
            onComplete,
            new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            Context.RECEIVER_EXPORTED);
      } else {
        context.registerReceiver(
            onComplete, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
      }
    }
  }

  private static void installApk(Context context, File apkFile) {
    if (!apkFile.exists()) {
      Toast.makeText(context, "File instalasi tidak ditemukan!", Toast.LENGTH_SHORT).show();
      return;
    }

    // Android 8.0+ cek izin install unknown apps
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (!context.getPackageManager().canRequestPackageInstalls()) {
        Intent settingsIntent =
            new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData(Uri.parse(String.format("package:%s", context.getPackageName())))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(settingsIntent);
        Toast.makeText(
                context,
                "Izinkan penginstalan aplikasi untuk melanjutkan update.",
                Toast.LENGTH_LONG)
            .show();
        return;
      }
    }

    Uri apkUri =
        FileProvider.getUriForFile(
            context, context.getPackageName() + ".provider", apkFile);

    Intent installIntent = new Intent(Intent.ACTION_VIEW);
    installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
    installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    context.startActivity(installIntent);
  }
}
