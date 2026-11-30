package com.idlvpn.premium;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import com.idlvpn.tunnel.config.Settings;
import com.idlvpn.tunnel.logger.ConnectionStatus;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.TunnelManagerHelper;
import com.idlvpn.tunnel.tunnel.TunnelUtils;
import com.idlvpn.premium.util.ConfigUtil;
import com.idlvpn.premium.v2ray.V2RayController;
import com.idlvpn.premium.v2ray.V2RayParser;

import org.json.JSONObject;

@TargetApi(Build.VERSION_CODES.N)
public class QuickTileService extends TileService implements SkStatus.StateListener {

    private Settings mConfig;
    private ConfigUtil mConfigUtil;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onCreate() {
        super.onCreate();
        mConfig = new Settings(this);
        mConfigUtil = new ConfigUtil(this);
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        SkStatus.addStateListener(this);
        updateTileState();
    }

    @Override
    public void onStopListening() {
        super.onStopListening();
        SkStatus.removeStateListener(this);
    }

    @Override
    public void onClick() {
        super.onClick();

        if (SkStatus.isTunnelActive()) {
            // Hentikan koneksi VPN dan core V2Ray jika aktif
            mConfig.getPrefsPrivate().edit().putBoolean("IS_V2RAY_MODE", false).apply();
            TunnelManagerHelper.stopSocksHttp(this);
            V2RayController.stop(this);
            return;
        }

        // Cek izin VPN Android terlebih dahulu
        Intent prepareIntent = VpnService.prepare(this);
        if (prepareIntent != null) {
            Toast.makeText(this, "Buka aplikasi IDL VPN untuk memberikan izin VPN terlebih dahulu!", Toast.LENGTH_LONG).show();
            Intent appIntent = new Intent(this, MainActivity.class);
            appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(appIntent);
            return;
        }

        if (!TunnelUtils.isNetworkOnline(this)) {
            Toast.makeText(this, "Tidak Ada Koneksi Internet!", Toast.LENGTH_SHORT).show();
            return;
        }

        startTunnelWithModeCheck();
    }

    private void startTunnelWithModeCheck() {
        SharedPreferences prefs = mConfig.getPrefsPrivate();
        String rawInput = prefs.getString("etServer", "").trim();

        if (V2RayParser.isV2RayLink(rawInput)) {
            // === MODE V2RAY ===
            try {
                int selectedPos = prefs.getInt("LastSelectedServer", 0);
                JSONObject selectedServer = mConfigUtil.getServersArray().getJSONObject(selectedPos);

                prefs.edit().putBoolean("IS_V2RAY_MODE", true).apply();
                prefs.edit().putString(Settings.PORTA_LOCAL_KEY, String.valueOf(V2RayController.LOCAL_SOCKS_PORT)).apply();

                boolean v2Started = V2RayController.start(this, rawInput, selectedServer);
                if (v2Started) {
                    mHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            TunnelManagerHelper.startSocksHttp(QuickTileService.this);
                        }
                    }, 800);
                } else {
                    prefs.edit().putBoolean("IS_V2RAY_MODE", false).apply();
                    Toast.makeText(this, "Gagal memulai V2Ray Core", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                prefs.edit().putBoolean("IS_V2RAY_MODE", false).apply();
                Toast.makeText(this, "Error V2Ray Config: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else {
            // === MODE SSH BIASA ===
            prefs.edit().putBoolean("IS_V2RAY_MODE", false).apply();
            TunnelManagerHelper.startSocksHttp(this);
        }
    }

    private void updateTileState() {
        Tile tile = getQsTile();
        if (tile == null) return;

        boolean isRunning = SkStatus.isTunnelActive();

        if (isRunning) {
            tile.setState(Tile.STATE_ACTIVE);
            tile.setLabel("Terhubung");
            tile.setIcon(Icon.createWithResource(this, R.drawable.ic_shield_connected));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle("IDL VPN Aktif");
            }
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setLabel(getString(R.string.app_name));
            // Ikon perisai dengan tanda silang saat kondisi terputus
            tile.setIcon(Icon.createWithResource(this, R.drawable.ic_shield_disconnected));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle("Terputus");
            }
        }

        tile.updateTile();
    }


    @Override
    public void updateState(String state, String msg, int localizedResId, ConnectionStatus level, Intent intent) {
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                updateTileState();
            }
        });
    }
}
