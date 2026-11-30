package com.idlvpn.premium.v2ray;

import android.content.Context;
import android.util.Log;
import com.idlvpn.tunnel.logger.SkStatus;
import java.io.File;
import libv2ray.CoreCallbackHandler;
import libv2ray.CoreController;
import libv2ray.Libv2ray;
import org.json.JSONObject;

public class V2CoreManager {

    private static final String TAG = "V2CoreManager";
    private static volatile V2CoreManager instance;
    private final CoreController coreController;
    private boolean isInitialized = false;

    private V2CoreManager() {
        coreController = Libv2ray.newCoreController(new CoreCallbackHandler() {
            @Override
            public long onEmitStatus(long status, String msg) {
                if (msg != null && !msg.isEmpty()) {
                    Log.d(TAG, "Core status [" + status + "]: " + msg);
                    SkStatus.logInfo("[Xray] " + msg);
                }
                return 0;
            }

            @Override
            public long shutdown() {
                SkStatus.logWarning("[Xray] Core shutdown");
                return 0;
            }

            @Override
            public long startup() {
                SkStatus.logInfo("[Xray] Core startup OK");
                return 0;
            }
        });
    }

    public static V2CoreManager getInstance() {
        if (instance == null) {
            synchronized (V2CoreManager.class) {
                if (instance == null) {
                    instance = new V2CoreManager();
                }
            }
        }
        return instance;
    }

    public synchronized void initEnvironment(Context context) {
        if (!isInitialized) {
            try {
                File assetsDir = context.getExternalFilesDir("assets");
                String path = (assetsDir != null && assetsDir.exists())
                        ? assetsDir.getAbsolutePath()
                        : context.getFilesDir().getAbsolutePath();

                Libv2ray.initCoreEnv(path, "");
                isInitialized = true;
            } catch (Exception e) {
                Log.e(TAG, "Init CoreEnv error: ", e);
                SkStatus.logWarning("[Xray] InitEnv Error: " + e.getMessage());
            }
        }
    }

    public synchronized boolean startCore(Context context, String jsonConfig, String targetAddress, int targetPort) {
        try {
            initEnvironment(context);

            if (isCoreRunning()) {
                stopCore();
            }

            SkStatus.logInfo("[Xray] Target: " + targetAddress + ":" + targetPort);
            try {
                JSONObject out0 = new JSONObject(jsonConfig)
                        .getJSONArray("outbounds").getJSONObject(0);
                JSONObject stream = out0.optJSONObject("streamSettings");
                String sni = (stream != null && stream.optJSONObject("tlsSettings") != null)
                        ? stream.optJSONObject("tlsSettings").optString("serverName", "-")
                        : "none";
                String wsHost = (stream != null && stream.optJSONObject("wsSettings") != null
                        && stream.optJSONObject("wsSettings").optJSONObject("headers") != null)
                        ? stream.optJSONObject("wsSettings").optJSONObject("headers").optString("Host", "-")
                        : "-";
                String wsPath = (stream != null && stream.optJSONObject("wsSettings") != null)
                        ? stream.optJSONObject("wsSettings").optString("path", "/")
                        : "/";
                SkStatus.logInfo("[Xray Outbound] SNI=" + sni + " | Host=" + wsHost + " | Path=" + wsPath);
            } catch (Exception ignored) {}

            coreController.startLoop(jsonConfig);

            boolean running = isCoreRunning();
            SkStatus.logInfo("[Xray] Running state: " + running);
            return running;
        } catch (Exception e) {
            Log.e(TAG, "Gagal menjalankan core V2Ray Onering: ", e);
            SkStatus.logWarning("[Xray Error] " + e.getMessage());
            return false;
        }
    }

    public synchronized void stopCore() {
        try {
            if (isCoreRunning()) {
                coreController.stopLoop();
            }
        } catch (Exception e) {
            Log.e(TAG, "Gagal menghentikan core V2Ray: ", e);
        }
    }

    public boolean isCoreRunning() {
        return coreController != null && coreController.getIsRunning();
    }
}
