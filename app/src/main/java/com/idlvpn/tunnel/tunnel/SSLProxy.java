package com.idlvpn.tunnel.tunnel;

import android.content.Context;
import com.idlvpn.tunnel.logger.SkStatus;
import com.trilead.ssh2.HTTPProxyException;
import com.trilead.ssh2.ProxyData;
import com.trilead.ssh2.crypto.Base64;
import com.trilead.ssh2.sftp.Packet;
import com.trilead.ssh2.transport.ClientServerHello;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import javax.net.ssl.HandshakeCompletedEvent;
import javax.net.ssl.HandshakeCompletedListener;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public class SSLProxy implements ProxyData {
    private Context mContext;

    private String stunnelServer; // Diisi IP/Domain Remote Proxy (Bug) dari TunnelManagerThread
    private int stunnelPort = 443;
    private String stunnelHostSNI; // Diisi input SNI dari aplikasi
    private String requestPayload;
    private Socket mSocket;

    public SSLProxy(String server, int port, String hostSni, String requestPayload) {
        this.stunnelServer = server;
        this.stunnelPort = (port > 0) ? port : 443;
        this.stunnelHostSNI = hostSni;
        this.requestPayload = requestPayload;
    }

    @Override
    public void close() {
        if (mSocket == null) return;
        try {
            mSocket.close();
        } catch (IOException ignored) {}
    }

    class HandshakeTunnelCompletedListener implements HandshakeCompletedListener {
        private final String val$host;
        private final int val$port;
        private final SSLSocket val$sslSocket;

        HandshakeTunnelCompletedListener(String str, int i, SSLSocket sSLSocket) {
            this.val$host = str;
            this.val$port = i;
            this.val$sslSocket = sSLSocket;
        }

        @Override
        public void handshakeCompleted(HandshakeCompletedEvent handshakeCompletedEvent) {
            SkStatus.logInfo("SSL: Using cipher " + handshakeCompletedEvent.getSession().getCipherSuite());
            SkStatus.logInfo("SSL: Using protocol " + handshakeCompletedEvent.getSession().getProtocol());
            SkStatus.logInfo("SSL: Handshake finished");
        }
    }

    @Override
    public Socket openConnection(String hostname, int port, int connectTimeout, int readTimeout) throws IOException {
        // Tentukan host tujuan koneksi TCP murni (Remote Proxy / Bug)
        String remoteProxyHost = (stunnelServer != null && !stunnelServer.trim().isEmpty()) 
                ? stunnelServer.trim() 
                : hostname;

        // Tentukan Host SNI dan proses makro [host] jika ada
        String targetSNI = (stunnelHostSNI != null && !stunnelHostSNI.trim().isEmpty()) 
                ? stunnelHostSNI.trim() 
                : hostname;

        if (targetSNI.equalsIgnoreCase("[host]")) {
            targetSNI = hostname;
        }

        // 1. Hubungkan koneksi fisik TCP ke Remote Proxy / Bug Operator
        Socket plainSocket = new Socket();
        plainSocket.setTcpNoDelay(true);
        plainSocket.setKeepAlive(true);
        plainSocket.setSoTimeout(10000);
        plainSocket.connect(new InetSocketAddress(remoteProxyHost, stunnelPort), connectTimeout);

        // 2. Bungkus socket TCP tadi ke SSL dengan target SNI
        mSocket = doSSLHandshake(plainSocket, targetSNI, stunnelPort);

        // 3. Susun dan injeksikan Payload WebSocket
        String payloadToSend = getRequestPayload(hostname, port);
        OutputStream out = mSocket.getOutputStream();

        if (!TunnelUtils.injectSplitPayload(payloadToSend, out)) {
            try {
                out.write(payloadToSend.getBytes("ISO-8859-1"));
            } catch (UnsupportedEncodingException e2) {
                out.write(payloadToSend.getBytes());
            }
            out.flush();
        }

        // 4. Baca respon balik dari server/CDN
        byte[] buffer = new byte[1024];
        InputStream in = mSocket.getInputStream();

        int len = ClientServerHello.readLineRN(in, buffer);
        if (len <= 0) {
            throw new IOException("Server closed connection without HTTP response.");
        }

        String httpReponseFirstLine;
        try {
            httpReponseFirstLine = new String(buffer, 0, len, "ISO-8859-1");
        } catch (UnsupportedEncodingException e3) {
            httpReponseFirstLine = new String(buffer, 0, len);
        }

        SkStatus.logInfo("<strong>" + httpReponseFirstLine + "</strong>");

        if (httpReponseFirstLine.length() >= 12 && httpReponseFirstLine.startsWith("HTTP/")) {
            int statusCode = 0;
            try {
                statusCode = Integer.parseInt(httpReponseFirstLine.substring(9, 12).trim());
            } catch (Exception ignored) {}

            // Respon standar WebSocket CDN Cloudflare / Direct
            if (statusCode == 101 || statusCode == 200) {
                return this.mSocket;
            }
        }

        throw new IOException("Proxy error response: " + httpReponseFirstLine);
    }

    private String getRequestPayload(String hostname, int port) {
        String payload = this.requestPayload;

        if (payload != null && !payload.trim().isEmpty()) {
            // Parsing seluruh makro HTTP Custom
            payload = payload.replace("[host]", hostname);
            payload = payload.replace("[port]", String.valueOf(port));
            payload = payload.replace("[host_port]", hostname + ":" + port);
            payload = payload.replace("[crlf]", "\r\n");
            payload = payload.replace("[cr]", "\r");
            payload = payload.replace("[lf]", "\n");
            payload = payload.replace("[ua]", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            return payload;
        }

        // Default Payload WebSocket jika field kosong
        return "GET / HTTP/1.1\r\n"
                + "Host: " + hostname + "\r\n"
                + "Connection: Upgrade\r\n"
                + "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64)\r\n"
                + "Upgrade: websocket\r\n\r\n";
    }

    private Socket doSSLHandshake(Socket socket, String hostSni, int port) throws IOException {
        TrustManager[] trustAllCerts = new TrustManager[] {
            new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }
                public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                public void checkServerTrusted(X509Certificate[] certs, String authType) {}
            }
        };

        try {
            SkStatus.logInfo("Setting up SNI: " + hostSni);

            SSLContext context = SSLContext.getInstance("TLSv1.2");
            context.init(null, trustAllCerts, new SecureRandom());

            SSLSocket sslSocket = (SSLSocket) context.getSocketFactory().createSocket(socket, hostSni, port, true);

            // Pasang ekstensi SNI ke handshake Client Hello
            try {
                sslSocket.getClass().getMethod("setHostname", String.class).invoke(sslSocket, hostSni);
            } catch (Throwable ignored) {}

            try {
                sslSocket.setEnabledProtocols(new String[] {"TLSv1.2"});
            } catch (Exception ignored) {}

            sslSocket.addHandshakeCompletedListener(new HandshakeTunnelCompletedListener(hostSni, port, sslSocket));

            SkStatus.logInfo("Starting SSL Handshake...");
            sslSocket.startHandshake();

            return sslSocket;

        } catch (Exception e) {
            throw new IOException("Could not do SSL handshake: " + e.getMessage(), e);
        }
    }
}
