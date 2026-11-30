package com.idlvpn.tunnel.tunnel;

import android.content.Context;
import android.content.SharedPreferences;
import com.idlvpn.tunnel.config.Settings;
import com.idlvpn.tunnel.logger.SkStatus;
import com.idlvpn.tunnel.tunnel.vpn.VpnUtils;
import com.idlvpn.tunnel.util.CustomNativeLoader;
import com.idlvpn.tunnel.util.StreamGobbler;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class DNSTunnelThread extends Thread {

    private Context mContext;
    private static final String DNS_BIN = "libdns";
    private Process dnsProcess;
    private File filedns;
    private Settings mConfig;
    private StreamGobbler stdoutGobbler;
    private StreamGobbler stderrGobbler;
    private volatile boolean isStopped = false;

    private static final AtomicBoolean sSessionActive = new AtomicBoolean(false);

    public DNSTunnelThread(Context context) {
        mContext = context;
        mConfig = new Settings(context);
    }

    public static void resetSessionState() {
        sSessionActive.set(false);
    }

    public static boolean isSessionReady(int timeoutMs) {
        long startTime = System.currentTimeMillis();
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            if (sSessionActive.get()) {
                return true;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }
        }
        return sSessionActive.get();
    }

    public static boolean isPortReady(int port, int timeoutMs) {
        return isSessionReady(timeoutMs);
    }

    private boolean isValidIpv4(String ip) {
        if (ip == null || ip.isEmpty()) return false;
        return ip.matches("^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$");
    }

    private String resolveHostToIp(String host) {
        if (host == null || host.trim().isEmpty()) return host;
        String clean = host.trim();
        if (isValidIpv4(clean)) return clean;
        try {
            InetAddress addr = InetAddress.getByName(clean);
            if (addr != null && isValidIpv4(addr.getHostAddress())) {
                return addr.getHostAddress();
            }
        } catch (Exception ignored) {}
        return clean;
    }

    @Override
    public void run() {
        isStopped = false;
        sSessionActive.set(false);
        try {
            SharedPreferences slowprefs = mConfig.getPrefsPrivate();

            String chave = slowprefs.getString(Settings.CHAVE_KEY, "").trim();
            String nameserver = slowprefs.getString(Settings.NAMESERVER_KEY, "").trim();
            String rawDns = slowprefs.getString(Settings.DNS_KEY, "").trim();
            String vpsHost = slowprefs.getString(Settings.SERVIDOR_KEY, "").trim();

            if (vpsHost.toLowerCase().startsWith("dns://")) {
                try {
                    String withoutScheme = vpsHost.substring(6).trim();
                    int hashIdx = withoutScheme.indexOf("#");
                    if (hashIdx != -1) withoutScheme = withoutScheme.substring(0, hashIdx);

                    String queryPart = "";
                    int qIdx = withoutScheme.indexOf("?");
                    if (qIdx != -1) {
                        queryPart = withoutScheme.substring(qIdx + 1);
                        withoutScheme = withoutScheme.substring(0, qIdx);
                    }

                    // Format standar: dns://ns:53@user:pass?pubkey=... -> NS ada SEBELUM '@'
                    int atIdx = withoutScheme.lastIndexOf("@");
                    String nsHostPort = (atIdx != -1) ? withoutScheme.substring(0, atIdx) : withoutScheme;
                    if (nsHostPort.contains(":")) {
                        nameserver = nsHostPort.substring(0, nsHostPort.indexOf(":")).trim();
                    } else if (!nsHostPort.isEmpty()) {
                        nameserver = nsHostPort.trim();
                    }

                    if (!queryPart.isEmpty()) {
                        for (String param : queryPart.split("&")) {
                            String[] kv = param.split("=", 2);
                            if (kv.length == 2) {
                                String k = kv[0].trim().toLowerCase();
                                String v = java.net.URLDecoder.decode(kv[1].trim(), "UTF-8");
                                if ((k.equals("pubkey") || k.equals("key")) && !v.isEmpty()) {
                                    chave = v;
                                } else if (k.equals("dns") && !v.isEmpty()) {
                                    rawDns = v;
                                } else if (k.equals("type") && !v.isEmpty()) {
                                    rawDns = (rawDns.contains("#") ? rawDns.substring(0, rawDns.indexOf("#")) : rawDns) + "#" + v;
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }

            String selectedType = "null";
            String dns = rawDns;
            if (dns.contains("#")) {
                int hashIndex = dns.indexOf("#");
                String parsedTag = dns.substring(hashIndex + 1).toLowerCase().trim();
                if (!parsedTag.isEmpty()) {
                    selectedType = parsedTag;
                }
                dns = dns.substring(0, hashIndex).trim();
            }

            if (selectedType.equals("otomatis") || selectedType.equals("auto")) {
                selectedType = "null";
            }

            boolean isAutoResolver = dns.isEmpty()
                    || dns.equalsIgnoreCase("default")
                    || dns.equalsIgnoreCase("auto")
                    || dns.equalsIgnoreCase("otomatis")
                    || dns.equalsIgnoreCase("null");

            List<String> candidateResolvers = new ArrayList<>();

            if (!isAutoResolver) {
                if (!dns.contains(":") && !dns.startsWith("http") && !dns.startsWith("tls") && !dns.startsWith("dot")) {
                    dns = dns + ":53";
                }
                candidateResolvers.add(dns);
            } else {
                if (!vpsHost.isEmpty() && !vpsHost.equals("127.0.0.1") && !vpsHost.toLowerCase().startsWith("dns://")) {
                    candidateResolvers.add(vpsHost + ":53");
                }
                List<String> netDns = VpnUtils.getNetworkDnsServer(mContext);
                if (netDns != null) {
                    for (String d : netDns) {
                        if (d != null && !d.trim().isEmpty()) {
                            String cleanD = d.trim();
                            if (!cleanD.equals("1.1.1.1") && !cleanD.equals("1.0.0.1")
                                    && !cleanD.equals("8.8.8.8") && !cleanD.equals("8.8.4.4")
                                    && !cleanD.equals("9.9.9.9")) {
                                candidateResolvers.add(cleanD + ":53");
                                break;
                            }
                        }
                    }
                }
                candidateResolvers.add("112.215.198.246:53");
                candidateResolvers.add("1.1.1.1:53");
            }

            filedns = CustomNativeLoader.loadNativeBinary(mContext, DNS_BIN, new File(mContext.getFilesDir(), DNS_BIN));
            if (filedns == null || !filedns.exists()) {
                throw new IOException("DNS binary libdns tidak ditemukan di sistem");
            }

            try {
                filedns.setExecutable(true, false);
                filedns.setReadable(true, false);
            } catch (Exception ignored) {}

            // Prioritaskan mode yang diminta (default NULL agar langsung membuka sesi tanpa delay 15 detik)
            List<String> candidateTypes = new ArrayList<>();
            if (selectedType.equals("rx")
                    || selectedType.equals("st")
                    || selectedType.equals("ft")
                    || selectedType.equals("vx")) {
                candidateTypes.add("null");
                candidateTypes.add("txt");
                candidateTypes.add("auto");
            } else {
                candidateTypes.add(selectedType);
                if (!selectedType.equals("null")) candidateTypes.add("null");
                if (!selectedType.equals("txt")) candidateTypes.add("txt");
            }

            boolean connectedSession = false;

            outerLoop:
            for (String targetDns : candidateResolvers) {
                if (isStopped) break;

                for (String qTypeToApply : candidateTypes) {
                    if (isStopped) break;

                    sSessionActive.set(false);

                    try {
                        VpnUtils.killProcess(filedns);
                        Thread.sleep(100);
                    } catch (Exception ignored) {}

                    List<String> cmd = new ArrayList<>();
                    cmd.add(filedns.getCanonicalPath());

                    if (!qTypeToApply.equals("default_bin")) {
                        cmd.add("-type");
                        cmd.add(qTypeToApply);
                        SkStatus.logInfo("<font color='#00E5FF'><b>[SlowDNS] Mode Engine: " + qTypeToApply.toUpperCase() + "</b></font>");
                    } else {
                        SkStatus.logInfo("<font color='#00E5FF'><b>[SlowDNS] Mode Engine: AUTO (Native Default)</b></font>");
                    }

                    String displayTarget = targetDns;

                    if (targetDns.startsWith("https://") || targetDns.startsWith("http://")) {
                        cmd.add("-doh");
                        cmd.add(targetDns);
                    } else if (targetDns.startsWith("tls://") || targetDns.startsWith("dot://") || targetDns.endsWith(":853")) {
                        cmd.add("-dot");
                        String cleanDot = targetDns.replace("tls://", "").replace("dot://", "");
                        if (cleanDot.contains(":")) {
                            String host = cleanDot.substring(0, cleanDot.lastIndexOf(":"));
                            String port = cleanDot.substring(cleanDot.lastIndexOf(":") + 1);
                            cleanDot = resolveHostToIp(host) + ":" + port;
                        } else {
                            cleanDot = resolveHostToIp(cleanDot) + ":853";
                        }
                        cmd.add(cleanDot);
                        displayTarget = cleanDot;
                    } else {
                        cmd.add("-udp");
                        String cleanUdp = targetDns.replace("udp://", "");
                        String hostPart = cleanUdp;
                        String portPart = "53";
                        if (cleanUdp.contains(":")) {
                            hostPart = cleanUdp.substring(0, cleanUdp.lastIndexOf(":"));
                            portPart = cleanUdp.substring(cleanUdp.lastIndexOf(":") + 1);
                        }
                        String resolvedIp = resolveHostToIp(hostPart);
                        String finalUdp = resolvedIp + ":" + portPart;
                        cmd.add(finalUdp);
                        displayTarget = hostPart.equals(resolvedIp) ? finalUdp : (hostPart + " -> " + finalUdp);
                    }

                    if (chave != null && !chave.isEmpty()) {
                        cmd.add("-pubkey");
                        cmd.add(chave);
                    }

                    cmd.add(nameserver);
                    cmd.add("127.0.0.1:2222");

                    SkStatus.logInfo("<b>[SlowDNS] Menjalankan core ke " + nameserver + " via (" + displayTarget + ")</b>");

                    ProcessBuilder processBuilder = new ProcessBuilder(cmd);
                    processBuilder.directory(mContext.getFilesDir());
                    processBuilder.environment().put("HOME", mContext.getFilesDir().getAbsolutePath());
                    processBuilder.environment().put("TMPDIR", mContext.getCacheDir().getAbsolutePath());

                    dnsProcess = processBuilder.start();

                    final AtomicBoolean cliFlagRejected = new AtomicBoolean(false);

                    StreamGobbler.OnLineListener onLineListener = new StreamGobbler.OnLineListener() {
                        @Override
                        public void onLine(String log) {
                            if (log != null && !log.trim().isEmpty()) {
                                if (log.contains("begin stream") || log.contains("end stream")) {
                                    return;
                                }
                                if (log.contains("flag provided but not defined")
                                        || log.contains("unknown type")
                                        || log.contains("invalid type")
                                        || log.contains("unsupported DNS record type")) {
                                    cliFlagRejected.set(true);
                                }
                                if (log.contains("begin session")) {
                                    sSessionActive.set(true);
                                }
                                SkStatus.logInfo("<font color='#00E5FF'>[DNS Core] " + log + "</font>");
                            }
                        }
                    };

                    stdoutGobbler = new StreamGobbler(dnsProcess.getInputStream(), onLineListener);
                    stderrGobbler = new StreamGobbler(dnsProcess.getErrorStream(), onLineListener);
                    stdoutGobbler.start();
                    stderrGobbler.start();

                    int probeWaitMs = (candidateResolvers.size() > 1 || candidateTypes.size() > 1) ? 2500 : 6000;
                    long startWait = System.currentTimeMillis();
                    boolean sessionOpened = false;
                    while (System.currentTimeMillis() - startWait < probeWaitMs) {
                        if (isStopped || cliFlagRejected.get()) break;
                        try {
                            if (dnsProcess.exitValue() != 0) break;
                        } catch (IllegalThreadStateException stillRunning) {
                            // Proses masih berjalan normal
                        }
                        if (sSessionActive.get()) {
                            sessionOpened = true;
                            break;
                        }
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException ie) {
                            break;
                        }
                    }

                    if (sessionOpened) {
                        try {
                            Thread.sleep(250);
                        } catch (InterruptedException ignored) {}
                        SkStatus.logInfo("<font color='#00E676'><b>[SlowDNS] Sesi terowongan aktif di 127.0.0.1:2222</b></font>");
                        connectedSession = true;
                        break outerLoop;
                    } else if (!isStopped) {
                        SkStatus.logWarning("[SlowDNS] Jalur (" + displayTarget + " | " + qTypeToApply.toUpperCase() + ") belum aktif, beralih...");
                    }
                }
            }

            if (!connectedSession && !isStopped) {
                SkStatus.logWarning("[SlowDNS] Timeout menunggu sesi DNS Core...");
            }

            if (dnsProcess != null) {
                int exitCode = dnsProcess.waitFor();
                if (!isStopped && exitCode != 0) {
                    SkStatus.logWarning("[DNS Core] Binary berhenti dengan kode keluar: " + exitCode);
                }
            }

        } catch (IOException e) {
            if (!isStopped) {
                SkStatus.logWarning("[SlowDNS] Gagal: " + e.getMessage());
            }
        } catch (InterruptedException e) {
            // Selesai saat koneksi diputus oleh service
        } finally {
            sSessionActive.set(false);
            killDnsProcess();
        }
    }

    private synchronized void killDnsProcess() {
        isStopped = true;
        sSessionActive.set(false);
        try {
            if (dnsProcess != null) {
                if (dnsProcess.getInputStream() != null) try { dnsProcess.getInputStream().close(); } catch (Exception ignored) {}
                if (dnsProcess.getErrorStream() != null) try { dnsProcess.getErrorStream().close(); } catch (Exception ignored) {}
                if (dnsProcess.getOutputStream() != null) try { dnsProcess.getOutputStream().close(); } catch (Exception ignored) {}

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    dnsProcess.destroyForcibly();
                } else {
                    dnsProcess.destroy();
                }
            }
        } catch (Exception ignored) {}

        try {
            if (filedns != null) {
                VpnUtils.killProcess(filedns);
            }
        } catch (Exception ignored) {}

        dnsProcess = null;
        filedns = null;
    }

    @Override
    public void interrupt() {
        isStopped = true;
        sSessionActive.set(false);
        killDnsProcess();
        super.interrupt();
    }
}
