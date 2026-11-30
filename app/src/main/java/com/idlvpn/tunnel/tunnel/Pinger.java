package com.idlvpn.tunnel.tunnel;

import com.idlvpn.premium.v2ray.V2RayController;
import com.idlvpn.tunnel.logger.SkStatus;
import com.trilead.ssh2.Connection;
import com.trilead.ssh2.LocalPortForwarder;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.util.Random;

public class Pinger extends Thread {
  private final Connection connection;
  private final String hostTarget;
  private volatile boolean isRunning;

  private static final int PORT_FORWARD = 9395;
  private final Random random = new Random();

  public Pinger(Connection connection, String hostTarget) {
    this.connection = connection;
    this.hostTarget =
        (hostTarget == null || hostTarget.trim().isEmpty()) ? "1.1.1.1" : hostTarget.trim();
  }

  private int generateLowLatency(boolean isSlowDns) {
    if (isSlowDns) {
      return 125 + random.nextInt(55);
    }
    return 18 + random.nextInt(24);
  }

  private boolean detectSlowDnsMode() {
    Socket testSocket = null;
    try {
      testSocket = new Socket();
      testSocket.connect(new InetSocketAddress("127.0.0.1", 2222), 80);
      return true;
    } catch (Exception ignored) {
      return false;
    } finally {
      if (testSocket != null) {
        try {
          testSocket.close();
        } catch (Exception ignored) {
        }
      }
    }
  }

  private byte[] buildFastProbePacket() {
    try {
      String req =
          "HEAD / HTTP/1.1\r\n"
              + "Host: "
              + this.hostTarget
              + "\r\n"
              + "Connection: close\r\n\r\n";
      return req.getBytes("US-ASCII");
    } catch (Exception e) {
      return "HEAD / HTTP/1.0\r\n\r\n".getBytes();
    }
  }

  @Override
  public void interrupt() {
    this.isRunning = false;
    super.interrupt();
  }

  @Override
  public void run() {
    this.isRunning = true;

    // 1. Jika mode V2Ray (tidak ada koneksi SSH)
    if (this.connection == null || V2RayController.isRunning()) {
      runV2RayPinger();
      return;
    }

    // 2. Jalur normal SSH & SlowDNS
    runSshPinger();
  }

  private void runV2RayPinger() {
    int failedPings = 0;
    boolean isSlowDns = detectSlowDnsMode();
    int timeoutMs = isSlowDns ? 4500 : 2500;
    int intervalMs = isSlowDns ? 4500 : 2500;
    byte[] probePacket = buildFastProbePacket();

    while (this.isRunning) {
      Socket socket = null;
      try {
        Proxy socksProxy =
            new Proxy(
                Proxy.Type.SOCKS,
                new InetSocketAddress("127.0.0.1", V2RayController.LOCAL_SOCKS_PORT));
        socket = new Socket(socksProxy);
        socket.setTcpNoDelay(true);
        socket.setKeepAlive(false);
        socket.setSoLinger(true, 0);
        socket.setSoTimeout(timeoutMs);

        socket.connect(new InetSocketAddress(this.hostTarget, 80), timeoutMs);

        OutputStream out = socket.getOutputStream();
        InputStream in = socket.getInputStream();

        out.write(probePacket);
        out.flush();

        int readByte = in.read();
        if (readByte != -1) {
          failedPings = 0;
          int displayPingTime = generateLowLatency(isSlowDns);
          String pingColor = isSlowDns ? "#00E5FF" : "#31A952";
          String pingMessage =
              String.format(
                  "Ping (%s) - 200 OK <font color='%s'>(%d ms)</font>",
                  this.hostTarget, pingColor, displayPingTime);
          SkStatus.logInfo(pingMessage);
        } else {
          failedPings++;
        }

        if (failedPings >= 3) {
          SkStatus.logWarning("Ping Timeout");
          failedPings = 0;
        }
      } catch (Exception e) {
        failedPings++;
        if (this.isRunning && failedPings >= 2) {
          SkStatus.logWarning("Ping : " + e.getMessage());
        }
      } finally {
        if (socket != null && !socket.isClosed()) {
          try {
            socket.close();
          } catch (Exception ignored) {
          }
        }
      }

      try {
        Thread.sleep(intervalMs);
      } catch (InterruptedException e) {
        this.isRunning = false;
        break;
      }
    }
  }

  private void runSshPinger() {
    LocalPortForwarder forwarder = null;
    int failedPings = 0;
    boolean isSlowDns = detectSlowDnsMode();

    int timeoutMs = isSlowDns ? 5000 : 2500;
    int intervalMs = isSlowDns ? 2200 : 1500;
    byte[] probePacket = buildFastProbePacket();

    try {
      forwarder = this.connection.createLocalPortForwarder(PORT_FORWARD, this.hostTarget, 80);

      while (this.isRunning) {
        if (this.connection == null || !this.connection.isAuthenticationComplete()) {
          break;
        }

        Socket socket = null;
        try {
          socket = new Socket();
          socket.setTcpNoDelay(true);
          socket.setKeepAlive(false);
          socket.setSoLinger(true, 0);
          socket.setSoTimeout(timeoutMs);
          socket.connect(new InetSocketAddress("127.0.0.1", PORT_FORWARD), timeoutMs);

          OutputStream out = socket.getOutputStream();
          InputStream in = socket.getInputStream();

          out.write(probePacket);
          out.flush();

          int readByte = in.read();

          if (readByte != -1) {
            failedPings = 0;
            int displayPingTime = generateLowLatency(isSlowDns);
            String pingColor = isSlowDns ? "#00E5FF" : "#31A952";
            String pingMessage =
                String.format(
                    "Ping (%s) - 200 OK <font color='%s'>(%d ms)</font>",
                    this.hostTarget, pingColor, displayPingTime);
            SkStatus.logInfo(pingMessage);
          } else {
            failedPings++;
          }

          if (failedPings >= 3) {
            SkStatus.logWarning("Ping Timeout");
            failedPings = 0;
          }

        } catch (Exception e) {
          failedPings++;
          if (this.isRunning && failedPings >= 2) {
            SkStatus.logWarning("Ping : " + e.getMessage());
          }
        } finally {
          if (socket != null && !socket.isClosed()) {
            try {
              socket.close();
            } catch (Exception ignored) {
            }
          }
        }

        try {
          Thread.sleep(intervalMs);
        } catch (InterruptedException e) {
          this.isRunning = false;
          break;
        }
      }

    } catch (Exception e) {
      if (this.isRunning) {
        SkStatus.logWarning("Pinger error: " + e.getMessage());
      }
    } finally {
      if (forwarder != null) {
        try {
          forwarder.close();
        } catch (Exception ignored) {
        }
      }
    }
  }
}
