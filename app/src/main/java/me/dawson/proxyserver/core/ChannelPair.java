package me.dawson.proxyserver.core;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;

import org.json.JSONArray;
import org.json.JSONObject;

import me.dawson.proxyserver.core.Channel.Status;
import android.util.Log;

public class ChannelPair implements ChannelListener {
	public static final String TAG = "ChannelPair";

	private static final String CRLF = "\r\n";
	private static final String CONNECT_OK = "HTTP/1.0 200 Connection Established"
			+ CRLF + "Proxy-agent: KissProxy" + CRLF + CRLF;

	// Port SOCKS5 lokal milik tunnel SSH / SlowDNS / V2Ray IDLVPN
	private static final String LOCAL_VPN_SOCKS_HOST = "127.0.0.1";
	private static final int LOCAL_VPN_SOCKS_PORT = 10808;

	private Channel requestChannel;
	private Channel responseChannel;

	public ChannelPair() {
		//
	}

	public void handleKey(SelectionKey key) {
		if (key == null) {
			return;
		}

		if (!key.isValid()) {
			Log.d(TAG, "close invalid socket.");
			close();
			return;
		}

		try {
			if (key.isAcceptable()) {
				connRequest(key);
				return;
			}

			if (requestChannel != null
					&& key.equals(requestChannel.getSelectionKey())) {
				requestChannel.read();
			} else if (responseChannel != null
					&& key.equals(responseChannel.getSelectionKey())) {
				responseChannel.read();
				requestChannel.reset();
			}
		} catch (Exception e) {
			Log.e(TAG, "handleKey exception", e);
			close();
		}
	}

	private void connRequest(SelectionKey key) {
		try {
			if (key == null || !key.isAcceptable()) {
				Log.w(TAG, "invalid accept key");
				return;
			}

			ServerSocketChannel serverChannel = (ServerSocketChannel) key.channel();
			SocketChannel socketChannel = serverChannel.accept();
			if (socketChannel == null) {
				return;
			}
			Log.d(TAG, "connRequest " + socketChannel.socket().getInetAddress());

			requestChannel = new Channel(true);
			requestChannel.setListener(this);
			requestChannel.setSocket(socketChannel);
			socketChannel.configureBlocking(false);

			Selector selector = ProxyServer.getInstance().getSeletor();
			if (selector != null && selector.isOpen()) {
				SelectionKey sk = socketChannel.register(selector, SelectionKey.OP_READ, this);
				requestChannel.setSelectionKey(sk);
			} else {
				close();
			}
		} catch (Exception e) {
			Log.e(TAG, "connRequest exception", e);
			close();
		}
	}

	private boolean connResponse(Channel channel) {
		try {
			String host = channel.getHost();
			int port = channel.getPort();
			String method = channel.getMethod();

			if (responseChannel == null) {
				SocketChannel socketChannel = connect(host, port);

				if (socketChannel == null) {
					return false;
				}

				responseChannel = new Channel(false);
				responseChannel.setListener(this);
				responseChannel.setSocket(socketChannel);

				Selector selector = ProxyServer.getInstance().getSeletor();
				if (selector == null || !selector.isOpen()) {
					return false;
				}
				SelectionKey sk = socketChannel.register(selector, SelectionKey.OP_READ, this);
				responseChannel.setSelectionKey(sk);
			} else {
				Log.d(TAG, "reuse socket " + responseChannel.getName());
				responseChannel.reset();
			}

			StringBuffer stringBuffer = new StringBuffer();
			if ("CONNECT".equals(method)) {
				stringBuffer.append(CONNECT_OK);
				responseChannel.setStatus(Status.CONTENT);
				byte[] sendBytes = stringBuffer.toString().getBytes();
				ByteBuffer byteBuffer = ByteBuffer.wrap(sendBytes);
				requestChannel.write(byteBuffer);
			} else {
				stringBuffer.append(method).append(" ");
				String url = channel.getUrl();

				if (!url.startsWith("/")) {
					int idx = url.indexOf('/', 8);
					if (idx != -1) {
						url = url.substring(idx);
					}
				}
				Log.d(TAG, "connResponse " + url);
				stringBuffer.append(url).append(" ")
						.append(channel.getProtocol()).append(CRLF);
				Map<String, String> headers = channel.getHeaders();
				Iterator<String> iterator = headers.keySet().iterator();
				while (iterator.hasNext()) {
					String key = iterator.next();
					stringBuffer.append(key).append(": ")
							.append(headers.get(key)).append(CRLF);
				}
				stringBuffer.append(CRLF);
				String text = stringBuffer.toString();
				Log.d(TAG, text);
				byte[] sendBytes = text.getBytes();
				ByteBuffer byteBuffer = ByteBuffer.wrap(sendBytes);
				responseChannel.write(byteBuffer);
			}
		} catch (Exception e) {
			Log.e(TAG, "establish response exception", e);
			return false;
		}
		return true;
	}

	private SocketChannel connect(String host, int port) {
		Log.d(TAG, "connect " + host + ":" + port);

		// 1. Prioritaskan jalur terowongan VPN lokal (SOCKS5 127.0.0.1:10808)
		SocketChannel vpnChannel = connectViaLocalSocks5(host, port);
		if (vpnChannel != null) {
			return vpnChannel;
		}

		// 2. Fallback koneksi langsung jika tunnel VPN sedang mati
		SocketChannel channel = null;
		try {
			channel = SocketChannel.open();
			channel.configureBlocking(false);

			InetAddress inetAddress = null;
			if (host.matches("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$")) {
				inetAddress = InetAddress.getByName(host);
			} else {
				inetAddress = resolveDomainSafe(host);
				if (inetAddress == null) {
					inetAddress = InetAddress.getByName(host);
				}
			}

			SocketAddress address = new InetSocketAddress(inetAddress, port);

			if (channel.connect(address)) {
				return channel;
			}

			int waitTimes = 0;
			while (waitTimes < 150) {
				Thread.sleep(20);
				if (channel.finishConnect()) {
					return channel;
				}
				waitTimes++;
			}
			channel.close();
			return null;
		} catch (Exception e) {
			Log.e(TAG, "connect failed: " + e.getMessage());
			if (channel != null) {
				try {
					channel.close();
				} catch (Exception ignored) {}
			}
			return null;
		}
	}

	private SocketChannel connectViaLocalSocks5(String targetHost, int targetPort) {
		SocketChannel sc = null;
		try {
			sc = SocketChannel.open();
			sc.configureBlocking(true);
			sc.socket().setTcpNoDelay(true);
			sc.socket().setSoTimeout(5000);
			sc.socket().connect(new InetSocketAddress(LOCAL_VPN_SOCKS_HOST, LOCAL_VPN_SOCKS_PORT), 1500);

			java.io.OutputStream out = sc.socket().getOutputStream();
			java.io.InputStream in = sc.socket().getInputStream();

			// SOCKS5 Greeting: Version 5, 1 Auth Method, No Auth (0x00)
			out.write(new byte[]{0x05, 0x01, 0x00});
			out.flush();

			int ver = in.read();
			int method = in.read();
			if (ver != 0x05 || method != 0x00) {
				sc.close();
				return null;
			}

			// SOCKS5 CONNECT Request menggunakan Domain Name (ATYP = 0x03) agar DNS di-resolve di VPS
			byte[] hostBytes = targetHost.getBytes(StandardCharsets.UTF_8);
			if (hostBytes.length > 255) {
				sc.close();
				return null;
			}

			ByteBuffer req = ByteBuffer.allocate(7 + hostBytes.length);
			req.put((byte) 0x05); // VER
			req.put((byte) 0x01); // CMD: CONNECT
			req.put((byte) 0x00); // RSV
			req.put((byte) 0x03); // ATYP: DOMAINNAME
			req.put((byte) hostBytes.length);
			req.put(hostBytes);
			req.putShort((short) targetPort);

			out.write(req.array());
			out.flush();

			int repVer = in.read();
			int repStatus = in.read();
			int repRsv = in.read();
			int repAtyp = in.read();

			if (repVer != 0x05 || repStatus != 0x00) {
				sc.close();
				return null;
			}

			// Habiskan sisa byte alamat balasan SOCKS5
			if (repAtyp == 0x01) {
				skipFully(in, 6); // 4 byte IPv4 + 2 byte port
			} else if (repAtyp == 0x03) {
				int len = in.read();
				if (len > 0) skipFully(in, len + 2);
			} else if (repAtyp == 0x04) {
				skipFully(in, 18); // 16 byte IPv6 + 2 byte port
			}

			// Kembalikan ke mode non-blocking untuk Selector NIO ProxyServer
			sc.socket().setSoTimeout(0);
			sc.configureBlocking(false);
			Log.d(TAG, "Routed via VPN SOCKS5 -> " + targetHost + ":" + targetPort);
			return sc;
		} catch (Exception e) {
			if (sc != null) {
				try {
					sc.close();
				} catch (Exception ignored) {}
			}
			return null;
		}
	}

	private void skipFully(InputStream in, int bytesToSkip) throws Exception {
		int remaining = bytesToSkip;
		while (remaining > 0) {
			int b = in.read();
			if (b == -1) break;
			remaining--;
		}
	}

	private InetAddress resolveDomainSafe(String domain) {
		try {
			URL url = new URL("https://dns.google/resolve?name=" + domain + "&type=A");
			HttpURLConnection conn = (HttpURLConnection) url.openConnection();
			conn.setConnectTimeout(3000);
			conn.setReadTimeout(3000);
			conn.setRequestMethod("GET");
			conn.setRequestProperty("Accept", "application/json");

			if (conn.getResponseCode() == 200) {
				InputStream in = conn.getInputStream();
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buffer = new byte[1024];
				int len;
				while ((len = in.read(buffer)) != -1) {
					out.write(buffer, 0, len);
				}
				in.close();

				JSONObject json = new JSONObject(out.toString());
				if (json.has("Answer")) {
					JSONArray answers = json.getJSONArray("Answer");
					for (int i = 0; i < answers.length(); i++) {
						JSONObject ans = answers.getJSONObject(i);
						if (ans.optInt("type") == 1) {
							String ip = ans.getString("data");
							return InetAddress.getByName(ip);
						}
					}
				}
			}
		} catch (Exception e) {
			Log.w(TAG, "DoH lookup fallback for " + domain);
		}
		return null;
	}

	public void close() {
		Log.d(TAG, "close pair socket");

		if (requestChannel != null) {
			requestChannel.close();
			requestChannel = null;
		}

		if (responseChannel != null) {
			responseChannel.close();
			responseChannel = null;
		}
	}

	@Override
	public void onStatusLine(Channel channel) {
		Log.d(TAG, "onStatusLine " + channel.getStatusLine());
	}

	@Override
	public void onHeaders(Channel channel) {
		Log.d(TAG, "onHeaders");
		if (channel.isRequest()) {
			if (!connResponse(channel)) {
				close();
			}
		} else {
			StringBuffer stringBuffer = new StringBuffer();
			stringBuffer.append(channel.getStatusLine()).append(CRLF);
			for (Entry<String, String> h : channel.getHeaders().entrySet()) {
				stringBuffer.append(h.getKey()).append(": ")
						.append(h.getValue()).append(CRLF);
			}
			stringBuffer.append(CRLF);
			byte[] sendBytes = stringBuffer.toString().getBytes();
			ByteBuffer buffer = ByteBuffer.wrap(sendBytes);
			if (requestChannel != null) {
				requestChannel.write(buffer);
			}
		}
	}

	@Override
	public void onContent(Channel channel) {
		if (channel.isRequest() && responseChannel != null) {
			ByteBuffer buffer = channel.getSocketBuffer();
			responseChannel.write(buffer);
		} else if (!channel.isRequest() && requestChannel != null) {
			ByteBuffer buffer = channel.getSocketBuffer();
			requestChannel.write(buffer);
		}
	}

	@Override
	public void onClose(Channel channel) {
		Log.d(TAG, "onClose " + channel);
		close();
	}
}
