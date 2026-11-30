package com.idlvpn.premium;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.idlvpn.premium.adapter.LogsAdapter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class DrawerLog extends DialogFragment implements View.OnClickListener {

  private Button clearlogggg;
  private LogsAdapter mLogAdapter;
  private TextView tvStickyIp;

  @Override
  public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
  }

  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
    Objects.requireNonNull(getDialog()).setCanceledOnTouchOutside(false);
    return super.onCreateView(inflater, container, savedInstanceState);
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(Bundle savedInstanceState) {
    LayoutInflater li = LayoutInflater.from(getContext());
    View view = li.inflate(R.layout.activity_logs, null);

    // 1. Tampilkan IP Lokal langsung saat dialog dibuka
    tvStickyIp = view.findViewById(R.id.tvStickyIp);
    if (tvStickyIp != null) {
      tvStickyIp.setText("IP Local: " + getLocalMobileIP());
    }

    LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
    mLogAdapter = new LogsAdapter(layoutManager, getContext());

    RecyclerView logList = view.findViewById(R.id.recyclerLog);
    logList.setAdapter(mLogAdapter);
    logList.setLayoutManager(layoutManager);
    mLogAdapter.scrollToLastPosition();

    Button cancelButton = view.findViewById(R.id.exitlog);
    Button saveButton = view.findViewById(R.id.clearLog);

    cancelButton.setOnClickListener(this);
    saveButton.setOnClickListener(this);

    SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(requireContext());
    boolean isTransparent = mPref.getBoolean("pref_transparent_theme", true);

    if (isTransparent) {
      GradientDrawable dialogBg = new GradientDrawable();
      dialogBg.setColor(Color.parseColor("#B30F172A"));
      dialogBg.setCornerRadius(
          TypedValue.applyDimension(
              TypedValue.COMPLEX_UNIT_DIP, 14, getResources().getDisplayMetrics()));
      dialogBg.setStroke(2, Color.parseColor("#33FFFFFF"));
      view.setBackground(dialogBg);

      if (view instanceof ViewGroup) {
        makeAllTextWhite((ViewGroup) view);
      }
    }

    AlertDialog.Builder builder =
        new AlertDialog.Builder(getActivity(), R.style.RoundedDialogStyle);
    builder.setView(view);
    return builder.create();
  }

  // 2. Fungsi pembaca IP Lokal seluler
  private String getLocalMobileIP() {
    try {
      List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
      for (NetworkInterface intf : interfaces) {
        String name = intf.getName().toLowerCase();
        if (name.startsWith("rmnet")
            || name.startsWith("ccmni")
            || name.startsWith("pdp")
            || name.startsWith("tun")) {
          List<InetAddress> addrs = Collections.list(intf.getInetAddresses());
          for (InetAddress addr : addrs) {
            if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) {
              return addr.getHostAddress();
            }
          }
        }
      }
    } catch (Exception ignored) {
    }
    return "Tidak Terdeteksi";
  }

  // 3. Pengecualian agar teks IP lokal tetap hijau
  private void makeAllTextWhite(ViewGroup parent) {
    for (int i = 0; i < parent.getChildCount(); i++) {
      View child = parent.getChildAt(i);
      if (child instanceof TextView) {
        if (child.getId() != R.id.tvStickyIp) {
          ((TextView) child).setTextColor(Color.WHITE);
        }
      } else if (child instanceof ViewGroup) {
        makeAllTextWhite((ViewGroup) child);
      }
    }
  }

  @Override
  public void onStart() {
    super.onStart();
    if (getDialog() != null && getDialog().getWindow() != null) {
      SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(requireContext());
      boolean isTransparent = mPref.getBoolean("pref_transparent_theme", true);

      if (isTransparent) {
        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      }
    }
  }

  @SuppressLint("NonConstantResourceId")
  @Override
  public void onClick(View view) {
    switch (view.getId()) {
      case R.id.clearLog:
        mLogAdapter.clearLog();
        MainActivity.updateMainViews(getContext());
        // 4. Perbarui kembali teks IP saat log dihapus
        if (tvStickyIp != null) {
          tvStickyIp.setText("IP Local: " + getLocalMobileIP());
        }
        break;

      case R.id.exitlog:
        dismiss();
        break;
    }
  }
}
