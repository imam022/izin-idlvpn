package com.idlvpn.premium.util;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class CustomConfigDialog {

    public interface OnCustomConfigSavedListener {
        void onCustomConfigSaved(String importedAccount);
        void onRequestImportIdlFile();
    }

    private static final String[] MODE_LABELS = new String[]{
            "SSH Direct (Tanpa Proxy)",
            "SSH + Proxy (HTTP Inject / Payload)",
            "SSH + SSL / TLS (SNI)",
            "SSL + Payload (Enhanced / WebSocket)",
            "SlowDNS (DNS Tunneling)",
            "V2Ray / Xray Custom (CDN / SNI / SlowDNS)"
    };

    private static final String[] MODE_KEYS = new String[]{
            CustomConfigManager.MODE_DIRECT,
            CustomConfigManager.MODE_INJECT,
            CustomConfigManager.MODE_SSL,
            CustomConfigManager.MODE_ENHANCED,
            CustomConfigManager.MODE_SLOWDNS,
            CustomConfigManager.MODE_V2RAY
    };

    public static void show(final Activity activity, final OnCustomConfigSavedListener listener) {
        final CustomConfigManager mgr = new CustomConfigManager(activity);
        SharedPreferences defaultPrefs = PreferenceManager.getDefaultSharedPreferences(activity);
        final boolean isTransparent = defaultPrefs.getBoolean("pref_transparent_theme", true);

        final int bgColor = isTransparent ? Color.parseColor("#E6061326") : Color.WHITE;
        final int cardColor = isTransparent ? Color.parseColor("#CC000E1F") : Color.parseColor("#F8FAFC");
        final int strokeColor = isTransparent ? Color.parseColor("#00E5FF") : Color.parseColor("#CBD5E1");
        final int textColor = isTransparent ? Color.WHITE : Color.parseColor("#1E293B");
        final int hintColor = isTransparent ? Color.parseColor("#80B0FF") : Color.parseColor("#64748B");
        final int accentColor = Color.parseColor("#00E5FF");

        ScrollView scrollView = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 16);
        root.setPadding(pad, pad, pad, pad);
        root.setBackground(makeBox(bgColor, strokeColor, dp(activity, 16), dp(activity, 2)));
        scrollView.addView(root);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("⚙ Custom Config & Racik (.idl)");
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(isTransparent ? accentColor : textColor);
        root.addView(tvTitle);

        if (mgr.hasCustomConfig() && (!mgr.getAuthor().isEmpty() || !mgr.getNote().isEmpty() || mgr.getExpireTimestamp() > 0)) {
            TextView tvMeta = new TextView(activity);
            StringBuilder metaSb = new StringBuilder();
            if (!mgr.getAuthor().isEmpty()) metaSb.append("Author: ").append(mgr.getAuthor()).append("\n");
            if (mgr.getExpireTimestamp() > 0) {
                String expDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(mgr.getExpireTimestamp()));
                metaSb.append("Expired: ").append(expDate).append("\n");
            }
            if (!mgr.getNote().isEmpty()) metaSb.append("Catatan: ").append(mgr.getNote());
            tvMeta.setText(metaSb.toString().trim());
            tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvMeta.setTextColor(hintColor);
            tvMeta.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
            tvMeta.setBackground(makeBox(cardColor, strokeColor, dp(activity, 10), dp(activity, 1)));
            LinearLayout.LayoutParams lpMeta = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpMeta.topMargin = dp(activity, 8);
            root.addView(tvMeta, lpMeta);
        }

        // Nama Config
        addLabel(activity, root, "Nama Profil Config", textColor);
        final EditText etName = makeInput(activity, "Contoh: XL Opok / V2Ray CDN", cardColor, strokeColor, textColor, hintColor);
        etName.setText(mgr.hasCustomConfig() ? mgr.getConfigName() : "Custom Config");
        root.addView(etName);

        // Pilihan Mode Tunnel
        addLabel(activity, root, "Metode Koneksi (Tunnel Mode)", textColor);
        final Spinner spMode = new Spinner(activity);
        spMode.setBackground(makeBox(cardColor, strokeColor, dp(activity, 10), dp(activity, 1)));
        spMode.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
        ArrayAdapter<String> modeAdapter = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, MODE_LABELS) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convertView, parent);
                v.setTextColor(textColor);
                v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                return v;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getDropDownView(position, convertView, parent);
                v.setTextColor(Color.WHITE);
                v.setBackgroundColor(Color.parseColor("#0B192E"));
                v.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                return v;
            }
        };
        spMode.setAdapter(modeAdapter);
        int initialModeIdx = 1;
        for (int i = 0; i < MODE_KEYS.length; i++) {
            if (MODE_KEYS[i].equals(mgr.getMode())) {
                initialModeIdx = i;
                break;
            }
        }
        spMode.setSelection(initialModeIdx);
        if (mgr.isAnyFieldLocked()) {
            spMode.setEnabled(false);
        }
        root.addView(spMode);

        // Bagian Proxy / Bug CDN IP & Port (Tersensor jika isLockProxy() aktif)
        final LinearLayout boxSshProxy = new LinearLayout(activity);
        boxSshProxy.setOrientation(LinearLayout.VERTICAL);
        root.addView(boxSshProxy);

        addLabel(activity, boxSshProxy, "Proxy IP / Bug CDN & Port (Kosongkan jika langsung ke Server)", textColor);
        LinearLayout rowProxy = new LinearLayout(activity);
        rowProxy.setOrientation(LinearLayout.HORIZONTAL);
        final EditText etProxyIp = makeInput(activity, "Contoh: 104.18.x.x / bug.com", cardColor, strokeColor, textColor, hintColor);
        LinearLayout.LayoutParams lpP1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2.2f);
        lpP1.rightMargin = dp(activity, 6);
        rowProxy.addView(etProxyIp, lpP1);

        final EditText etProxyPort = makeInput(activity, "443 / 80", cardColor, strokeColor, textColor, hintColor);
        LinearLayout.LayoutParams lpP2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rowProxy.addView(etProxyPort, lpP2);

        if (mgr.isLockProxy()) {
            etProxyIp.setText("******** [PROXY TERKUNCI] ********");
            etProxyIp.setEnabled(false);
            etProxyPort.setText("***");
            etProxyPort.setEnabled(false);
        } else {
            etProxyIp.setText(mgr.getProxyIp());
            etProxyPort.setInputType(InputType.TYPE_CLASS_NUMBER);
            etProxyPort.setText(mgr.getProxyPort());
        }
        boxSshProxy.addView(rowProxy);

        // Bagian Payload + Tag Generator
        final LinearLayout boxPayload = new LinearLayout(activity);
        boxPayload.setOrientation(LinearLayout.VERTICAL);
        root.addView(boxPayload);

        addLabel(activity, boxPayload, "Custom Payload", textColor);
        final EditText etPayload = makeInput(activity, "GET / HTTP/1.1[crlf]Host: bug.com[crlf]Upgrade: websocket[crlf][crlf]", cardColor, strokeColor, textColor, hintColor);
        etPayload.setMinLines(3);
        etPayload.setGravity(Gravity.TOP | Gravity.START);
        if (mgr.isLockPayload()) {
            etPayload.setText("******** [PAYLOAD TERKUNCI] ********");
            etPayload.setEnabled(false);
        } else {
            etPayload.setText(mgr.getPayload());
        }
        boxPayload.addView(etPayload);

        HorizontalScrollView tagScroll = new HorizontalScrollView(activity);
        LinearLayout tagRow = new LinearLayout(activity);
        tagRow.setOrientation(LinearLayout.HORIZONTAL);
        tagRow.setPadding(0, dp(activity, 6), 0, dp(activity, 2));
        String[] quickTags = new String[]{"[crlf]", "[host_port]", "[protocol]", "[split]", "[ua]", "WS Template"};
        for (final String tag : quickTags) {
            TextView chip = new TextView(activity);
            chip.setText(tag);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            chip.setTextColor(isTransparent ? accentColor : Color.WHITE);
            chip.setBackground(makeBox(isTransparent ? Color.parseColor("#1A00E5FF") : Color.parseColor("#2563EB"), strokeColor, dp(activity, 8), dp(activity, 1)));
            chip.setPadding(dp(activity, 10), dp(activity, 5), dp(activity, 10), dp(activity, 5));
            LinearLayout.LayoutParams lpChip = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpChip.rightMargin = dp(activity, 6);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!etPayload.isEnabled()) return;
                    if ("WS Template".equals(tag)) {
                        etPayload.setText("GET / HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]");
                    } else {
                        int start = Math.max(etPayload.getSelectionStart(), 0);
                        etPayload.getText().insert(start, tag);
                    }
                }
            });
            tagRow.addView(chip, lpChip);
        }
        tagScroll.addView(tagRow);
        if (!mgr.isLockPayload()) {
            boxPayload.addView(tagScroll);
        }

        // Bagian SNI / Bug Host
        final LinearLayout boxSni = new LinearLayout(activity);
        boxSni.setOrientation(LinearLayout.VERTICAL);
        root.addView(boxSni);

        addLabel(activity, boxSni, "SNI / Bug Host (SSL / TLS / V2Ray)", textColor);
        final EditText etSni = makeInput(activity, "Contoh: api.midtrans.com", cardColor, strokeColor, textColor, hintColor);
        if (mgr.isLockSni()) {
            etSni.setText("******** [SNI TERKUNCI] ********");
            etSni.setEnabled(false);
        } else {
            etSni.setText(mgr.getSni());
        }
        boxSni.addView(etSni);

        // Bagian SlowDNS
        final LinearLayout boxSlowDns = new LinearLayout(activity);
        boxSlowDns.setOrientation(LinearLayout.VERTICAL);
        root.addView(boxSlowDns);

        addLabel(activity, boxSlowDns, "Nameserver (NS) SlowDNS", textColor);
        final EditText etNs = makeInput(activity, "ns.domain-anda.my.id", cardColor, strokeColor, textColor, hintColor);
        addLabel(activity, boxSlowDns, "Public Key SlowDNS", textColor);
        final EditText etPubKey = makeInput(activity, "64 karakter hex public key", cardColor, strokeColor, textColor, hintColor);
        addLabel(activity, boxSlowDns, "DNS Resolver (contoh: auto#null / 1.1.1.1#null)", textColor);
        final EditText etDns = makeInput(activity, "auto#null", cardColor, strokeColor, textColor, hintColor);

        if (mgr.isLockSlowDns()) {
            etNs.setText("******** [NS TERKUNCI] ********");
            etPubKey.setText("******** [KEY TERKUNCI] ********");
            etDns.setText("********");
            etNs.setEnabled(false);
            etPubKey.setEnabled(false);
            etDns.setEnabled(false);
        } else {
            etNs.setText(mgr.getNameserver());
            etPubKey.setText(mgr.getPublicKey());
            etDns.setText(mgr.getDnsResolver());
        }
        boxSlowDns.addView(etNs);
        boxSlowDns.addView(etPubKey);
        boxSlowDns.addView(etDns);

        // Bagian Akun Preset Opsional
        addLabel(activity, root, "Akun Preset SSH / V2Ray (Opsional - Bisa Dikosongkan)", textColor);
        final EditText etAccount = makeInput(activity, "host:port@user:pass atau vless:// / vmess:// / trojan://", cardColor, strokeColor, textColor, hintColor);
        if (mgr.isLockAccount()) {
            etAccount.setText("******** [AKUN TERKUNCI DALAM CONFIG] ********");
            etAccount.setEnabled(false);
        } else {
            etAccount.setText(mgr.getPresetAccount());
        }
        root.addView(etAccount);

        // Atur visibilitas field sesuai mode yang dipilih
        spMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String m = MODE_KEYS[position];
                boxSshProxy.setVisibility(
                        (CustomConfigManager.MODE_INJECT.equals(m)
                                || CustomConfigManager.MODE_SSL.equals(m)
                                || CustomConfigManager.MODE_ENHANCED.equals(m)
                                || CustomConfigManager.MODE_V2RAY.equals(m))
                                ? View.VISIBLE : View.GONE);
                boxPayload.setVisibility(
                        (CustomConfigManager.MODE_INJECT.equals(m) || CustomConfigManager.MODE_ENHANCED.equals(m))
                                ? View.VISIBLE : View.GONE);
                boxSni.setVisibility(
                        (CustomConfigManager.MODE_SSL.equals(m)
                                || CustomConfigManager.MODE_ENHANCED.equals(m)
                                || CustomConfigManager.MODE_V2RAY.equals(m))
                                ? View.VISIBLE : View.GONE);
                boxSlowDns.setVisibility(
                        (CustomConfigManager.MODE_SLOWDNS.equals(m) || CustomConfigManager.MODE_V2RAY.equals(m))
                                ? View.VISIBLE : View.GONE);

                if (!mgr.isLockProxy()) {
                    String curPort = etProxyPort.getText().toString().trim();
                    if ((CustomConfigManager.MODE_SSL.equals(m) || CustomConfigManager.MODE_ENHANCED.equals(m))
                            && ("80".equals(curPort) || curPort.isEmpty())) {
                        etProxyPort.setText("443");
                    } else if (CustomConfigManager.MODE_INJECT.equals(m) && ("443".equals(curPort) || curPort.isEmpty())) {
                        etProxyPort.setText("80");
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Baris Tombol Import .idl & Export .idl
        LinearLayout rowFileActions = new LinearLayout(activity);
        rowFileActions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lpActions = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpActions.topMargin = dp(activity, 14);

        Button btnImport = new Button(activity);
        btnImport.setText("📂 Import .idl");
        btnImport.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnImport.setTextColor(Color.WHITE);
        btnImport.setBackground(makeBox(Color.parseColor("#0284C7"), strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpImp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpImp.rightMargin = dp(activity, 6);
        rowFileActions.addView(btnImport, lpImp);

        Button btnExport = new Button(activity);
        btnExport.setText("📤 Export .idl");
        btnExport.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnExport.setTextColor(Color.WHITE);
        btnExport.setBackground(makeBox(Color.parseColor("#0D9488"), strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpExp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rowFileActions.addView(btnExport, lpExp);
        root.addView(rowFileActions, lpActions);

        // Baris Tombol Bawah: Reset | Tutup | Simpan & Pakai
        LinearLayout rowBottom = new LinearLayout(activity);
        rowBottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lpBottom = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpBottom.topMargin = dp(activity, 10);

        Button btnReset = new Button(activity);
        btnReset.setText("🗑 Reset");
        btnReset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnReset.setTextColor(Color.WHITE);
        btnReset.setBackground(makeBox(Color.parseColor("#DC2626"), strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpRes = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f);
        lpRes.rightMargin = dp(activity, 6);
        rowBottom.addView(btnReset, lpRes);

        Button btnCancel = new Button(activity);
        btnCancel.setText("Tutup");
        btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnCancel.setTextColor(textColor);
        btnCancel.setBackground(makeBox(cardColor, strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpCan = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        lpCan.rightMargin = dp(activity, 6);
        rowBottom.addView(btnCancel, lpCan);

        Button btnSave = new Button(activity);
        btnSave.setText("✔ Simpan");
        btnSave.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnSave.setTextColor(Color.WHITE);
        btnSave.setBackground(makeBox(Color.parseColor("#16A34A"), strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpSav = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        rowBottom.addView(btnSave, lpSav);
        root.addView(rowBottom, lpBottom);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setView(scrollView);
        final AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(activity)
                        .setTitle("Reset Custom Config")
                        .setMessage("Hapus racikan custom & kunci config .idl saat ini agar bisa diisi ulang?")
                        .setPositiveButton("Reset", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                mgr.clearCustomConfig();
                                Toast.makeText(activity, "Custom Config telah di-reset!", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                                if (listener != null) {
                                    listener.onCustomConfigSaved("");
                                }
                            }
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        btnImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (listener != null) {
                    listener.onRequestImportIdlFile();
                }
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String selMode = MODE_KEYS[spMode.getSelectedItemPosition()];
                String pIp = mgr.isLockProxy() ? mgr.getProxyIp() : etProxyIp.getText().toString().trim();
                String pPort = mgr.isLockProxy() ? mgr.getProxyPort() : etProxyPort.getText().toString().trim();
                if (pPort.isEmpty()) {
                    pPort = (CustomConfigManager.MODE_SSL.equals(selMode) || CustomConfigManager.MODE_ENHANCED.equals(selMode))
                            ? "443" : "80";
                }
                String finalPayload = mgr.isLockPayload() ? mgr.getPayload() : etPayload.getText().toString();
                String finalSni = mgr.isLockSni() ? mgr.getSni() : etSni.getText().toString().trim();
                String finalNs = mgr.isLockSlowDns() ? mgr.getNameserver() : etNs.getText().toString().trim();
                String finalPubKey = mgr.isLockSlowDns() ? mgr.getPublicKey() : etPubKey.getText().toString().trim();
                String finalDns = mgr.isLockSlowDns() ? mgr.getDnsResolver() : etDns.getText().toString().trim();
                String finalAccount = mgr.isLockAccount() ? mgr.getPresetAccount() : etAccount.getText().toString().trim();

                mgr.saveCustomConfig(
                        etName.getText().toString().trim(),
                        selMode,
                        pIp,
                        pPort,
                        pPort,
                        pIp,
                        pPort,
                        finalPayload,
                        finalSni,
                        finalNs,
                        finalPubKey,
                        finalDns,
                        finalAccount,
                        mgr.getAuthor(),
                        mgr.getNote(),
                        mgr.getExpireTimestamp(),
                        mgr.isLockProxy(),
                        mgr.isLockPayload(),
                        mgr.isLockSni(),
                        mgr.isLockSlowDns(),
                        mgr.isLockAccount());

                Toast.makeText(activity, "Custom Config disimpan!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                if (listener != null) {
                    listener.onCustomConfigSaved(finalAccount);
                }
            }
        });

        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mgr.isAnyFieldLocked()) {
                    Toast.makeText(activity, "Config terkunci tidak dapat di-export ulang!", Toast.LENGTH_SHORT).show();
                    return;
                }
                String pIp = etProxyIp.getText().toString().trim();
                String pPort = etProxyPort.getText().toString().trim();
                showExportOptionsDialog(
                        activity,
                        mgr,
                        etName.getText().toString().trim(),
                        MODE_KEYS[spMode.getSelectedItemPosition()],
                        pIp,
                        pPort.isEmpty() ? "443" : pPort,
                        etPayload.getText().toString(),
                        etSni.getText().toString().trim(),
                        etNs.getText().toString().trim(),
                        etPubKey.getText().toString().trim(),
                        etDns.getText().toString().trim(),
                        etAccount.getText().toString().trim(),
                        isTransparent);
            }
        });

        dialog.show();
    }

    private static void showExportOptionsDialog(
            final Activity activity,
            final CustomConfigManager mgr,
            final String defaultName,
            final String mode,
            final String proxyIp,
            final String proxyPort,
            final String payload,
            final String sni,
            final String ns,
            final String pubKey,
            final String dns,
            final String account,
            final boolean isTransparent) {

        final int bgColor = isTransparent ? Color.parseColor("#E6061326") : Color.WHITE;
        final int cardColor = isTransparent ? Color.parseColor("#CC000E1F") : Color.parseColor("#F8FAFC");
        final int strokeColor = isTransparent ? Color.parseColor("#00E5FF") : Color.parseColor("#CBD5E1");
        final int textColor = isTransparent ? Color.WHITE : Color.parseColor("#1E293B");
        final int hintColor = isTransparent ? Color.parseColor("#80B0FF") : Color.parseColor("#64748B");

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 16);
        layout.setPadding(pad, pad, pad, pad);
        layout.setBackground(makeBox(bgColor, strokeColor, dp(activity, 16), dp(activity, 2)));

        TextView title = new TextView(activity);
        title.setText("📤 Export Config (.idl)");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(isTransparent ? Color.parseColor("#00E5FF") : textColor);
        layout.addView(title);

        addLabel(activity, layout, "Nama File (.idl)", textColor);
        final EditText etFileName = makeInput(activity, "IDLVPN_Racikan", cardColor, strokeColor, textColor, hintColor);
        etFileName.setText(defaultName.isEmpty() ? "IDLVPN_Custom" : defaultName);
        layout.addView(etFileName);

        addLabel(activity, layout, "Nama Pembuat / Author (Opsional)", textColor);
        final EditText etAuthor = makeInput(activity, "Contoh: Imam / IDLVPN", cardColor, strokeColor, textColor, hintColor);
        layout.addView(etAuthor);

        addLabel(activity, layout, "Catatan / Pesan Config (Opsional)", textColor);
        final EditText etNote = makeInput(activity, "Contoh: Support Kartu XL / Axis", cardColor, strokeColor, textColor, hintColor);
        layout.addView(etNote);

        final CheckBox cbLockProxy = new CheckBox(activity);
        cbLockProxy.setText("Kunci Proxy IP / Bug CDN & Port");
        cbLockProxy.setTextColor(textColor);
        cbLockProxy.setChecked(true);
        layout.addView(cbLockProxy);

        final CheckBox cbLockPayload = new CheckBox(activity);
        cbLockPayload.setText("Kunci Payload (Anti Intip)");
        cbLockPayload.setTextColor(textColor);
        cbLockPayload.setChecked(true);
        layout.addView(cbLockPayload);

        final CheckBox cbLockSni = new CheckBox(activity);
        cbLockSni.setText("Kunci SNI / Bug Host");
        cbLockSni.setTextColor(textColor);
        cbLockSni.setChecked(true);
        layout.addView(cbLockSni);

        final CheckBox cbLockSlowDns = new CheckBox(activity);
        cbLockSlowDns.setText("Kunci Nameserver & Public Key SlowDNS");
        cbLockSlowDns.setTextColor(textColor);
        cbLockSlowDns.setChecked(true);
        layout.addView(cbLockSlowDns);

        final CheckBox cbLockAccount = new CheckBox(activity);
        cbLockAccount.setText("Kunci Akun Preset di Dalam Config");
        cbLockAccount.setTextColor(textColor);
        cbLockAccount.setChecked(!account.isEmpty());
        layout.addView(cbLockAccount);

        final long[] selectedExpire = new long[]{0L};
        final Button btnExpire = new Button(activity);
        btnExpire.setText("📅 Atur Masa Berlaku (Tanpa Batas)");
        btnExpire.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnExpire.setTextColor(textColor);
        btnExpire.setBackground(makeBox(cardColor, strokeColor, dp(activity, 10), dp(activity, 1)));
        btnExpire.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = Calendar.getInstance();
                new DatePickerDialog(activity, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        Calendar expCal = Calendar.getInstance();
                        expCal.set(year, month, dayOfMonth, 23, 59, 59);
                        selectedExpire[0] = expCal.getTimeInMillis();
                        String formatted = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(expCal.getTime());
                        btnExpire.setText("📅 Expired: " + formatted);
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        LinearLayout.LayoutParams lpExpBtn = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpExpBtn.topMargin = dp(activity, 8);
        layout.addView(btnExpire, lpExpBtn);

        LinearLayout rowBtns = new LinearLayout(activity);
        rowBtns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lpRow = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpRow.topMargin = dp(activity, 12);

        Button btnSaveDownload = new Button(activity);
        btnSaveDownload.setText("💾 Simpan Download");
        btnSaveDownload.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnSaveDownload.setTextColor(Color.WHITE);
        btnSaveDownload.setBackground(makeBox(Color.parseColor("#2563EB"), strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpB1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpB1.rightMargin = dp(activity, 6);
        rowBtns.addView(btnSaveDownload, lpB1);

        Button btnShareIdl = new Button(activity);
        btnShareIdl.setText("📲 Bagikan .idl");
        btnShareIdl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnShareIdl.setTextColor(Color.WHITE);
        btnShareIdl.setBackground(makeBox(Color.parseColor("#16A34A"), strokeColor, dp(activity, 10), dp(activity, 1)));
        LinearLayout.LayoutParams lpB2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rowBtns.addView(btnShareIdl, lpB2);
        layout.addView(rowBtns, lpRow);

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setView(layout);
        final AlertDialog expDialog = b.create();
        if (expDialog.getWindow() != null) {
            expDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        View.OnClickListener exportAction = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    String fName = etFileName.getText().toString().trim();
                    if (fName.isEmpty()) fName = "IDLVPN_Config";
                    File cachedIdl = mgr.exportToIdlFile(
                            fName,
                            fName,
                            mode,
                            proxyIp,
                            proxyPort,
                            proxyPort,
                            proxyIp,
                            proxyPort,
                            payload,
                            sni,
                            ns,
                            pubKey,
                            dns,
                            account,
                            etAuthor.getText().toString().trim(),
                            etNote.getText().toString().trim(),
                            selectedExpire[0],
                            cbLockProxy.isChecked(),
                            cbLockPayload.isChecked(),
                            cbLockSni.isChecked(),
                            cbLockSlowDns.isChecked(),
                            cbLockAccount.isChecked());

                    if (v == btnSaveDownload) {
                        File dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                        if (!dlDir.exists()) dlDir.mkdirs();
                        File destFile = new File(dlDir, cachedIdl.getName());
                        FileInputStream fis = new FileInputStream(cachedIdl);
                        FileOutputStream fos = new FileOutputStream(destFile);
                        byte[] buf = new byte[1024];
                        int len;
                        while ((len = fis.read(buf)) > 0) {
                            fos.write(buf, 0, len);
                        }
                        fis.close();
                        fos.close();
                        Toast.makeText(activity, "Tersimpan di Download/" + destFile.getName(), Toast.LENGTH_LONG).show();
                        expDialog.dismiss();
                    } else {
                        Uri contentUri = FileProvider.getUriForFile(
                                activity,
                                activity.getPackageName() + ".provider",
                                cachedIdl);
                        Intent shareIntent = new Intent(Intent.ACTION_SEND);
                        shareIntent.setType("application/octet-stream");
                        shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        activity.startActivity(Intent.createChooser(shareIntent, "Bagikan Config .idl"));
                        expDialog.dismiss();
                    }
                } catch (Exception e) {
                    Toast.makeText(activity, "Gagal export .idl: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        };

        btnSaveDownload.setOnClickListener(exportAction);
        btnShareIdl.setOnClickListener(exportAction);
        expDialog.show();
    }

    private static void addLabel(Activity act, LinearLayout parent, String text, int color) {
        TextView tv = new TextView(act);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(act, 10);
        lp.bottomMargin = dp(act, 4);
        parent.addView(tv, lp);
    }

    private static EditText makeInput(Activity act, String hint, int bgColor, int strokeColor, int textColor, int hintColor) {
        EditText et = new EditText(act);
        et.setHint(hint);
        et.setTextColor(textColor);
        et.setHintTextColor(hintColor);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        et.setBackground(makeBox(bgColor, strokeColor, dp(act, 10), dp(act, 1)));
        et.setPadding(dp(act, 12), dp(act, 9), dp(act, 12), dp(act, 9));
        return et;
    }

    private static GradientDrawable makeBox(int fillColor, int strokeColor, float radius, int strokeWidth) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radius);
        gd.setStroke(strokeWidth, strokeColor);
        return gd;
    }

    private static int dp(Activity act, int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, act.getResources().getDisplayMetrics());
    }
}
