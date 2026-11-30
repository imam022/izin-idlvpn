package com.idlvpn.tunnel.tunnel.vpn;

import android.annotation.TargetApi;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import com.idlvpn.premium.R;
import com.idlvpn.tunnel.config.Settings;
import com.idlvpn.tunnel.logger.SkStatus;

public class TunnelVpnManager implements Tunnel.HostService
{
	private static final String TAG = "TunnelManager";
	public static final String VPN_SETTINGS = "vpnSettings";
	
	private TunnelVpnService m_parentService = null;
	private CountDownLatch m_tunnelThreadStopSignal;
	private Thread m_tunnelThread;
	private AtomicBoolean m_isStopping;
	private Tunnel m_tunnel = null;
	private AtomicBoolean m_isReconnecting;
	private TunnelVpnSettings mSettings;
	
	public interface ManagerListener {
		public void onLog(String msg);
	}

	public TunnelVpnManager(TunnelVpnService parentService)
	{
		m_parentService = parentService;
		m_isStopping = new AtomicBoolean(false);
		m_isReconnecting = new AtomicBoolean(false);
		m_tunnel = Tunnel.newTunnel(this);
	}

	private boolean isValidIpv4(String ip) {
		if (ip == null || ip.isEmpty()) return false;
		return ip.matches("^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$");
	}

	public int onStartCommand(Intent intent, int flags, int startId)
	{
		Log.i(TAG, "onStartCommand");
		
		if (intent == null) {
			Log.e(TAG, "Failed to receive intent");
			m_parentService.broadcastVpnStart(false);
			return Service.START_NOT_STICKY;
		}
		
		mSettings = intent.getParcelableExtra(VPN_SETTINGS);
		if (mSettings == null) {
			Log.e(TAG, "Failed to receive the Vpn Settings.");
			m_parentService.broadcastVpnStart(false);
			return Service.START_NOT_STICKY;
		}

		SharedPreferences prefs = new Settings(getContext()).getPrefsPrivate();
		boolean isV2Ray = prefs.getBoolean("IS_V2RAY_MODE", false);
		int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

		if (isV2Ray) {
			mSettings.mSocksServer = "127.0.0.1:10808";
			Log.i(TAG, "V2Ray mode active. Routing tun2socks to: " + mSettings.mSocksServer);
		}
		
		if (mSettings.mSocksServer == null)
		{
			Log.e(TAG, "Failed to receive the socks server address.");
			m_parentService.broadcastVpnStart(false);
			return Service.START_NOT_STICKY;
		}
		
		if (mSettings.mDnsResolver == null || mSettings.mDnsResolver.length == 0)
		{
			if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
				mSettings.mDnsResolver = new String[] { "8.8.8.8", "8.8.4.4" };
			} else {
				mSettings.mDnsResolver = new String[] { "1.1.1.1", "8.8.8.8" };
			}
		}

		// Sanitasi mExcludeIps agar hanya IPv4 valid yang masuk ke kalkulator subnet Psiphon
		if (mSettings.mExcludeIps != null && mSettings.mExcludeIps.length > 0) {
			List<String> cleanIps = new ArrayList<>();
			for (String ip : mSettings.mExcludeIps) {
				if (isValidIpv4(ip)) {
					cleanIps.add(ip);
				}
			}
			mSettings.mExcludeIps = cleanIps.toArray(new String[0]);
		}
		
		try
		{
			if (!m_tunnel.startRouting(mSettings))
			{
				Log.e(TAG, "Failed to establish VPN");
				SkStatus.logError("[VPN] startRouting mengembalikan false");
				m_parentService.broadcastVpnStart(false);
			}
		}
		catch (Exception e)
		{
			Log.e(TAG, String.format("Failed to establish VPN: %s", e.getMessage()));
			SkStatus.logError("[VPN] Error establish tun0: " + e.getMessage());
			m_parentService.broadcastVpnStart(false);
		}
		
		return Service.START_NOT_STICKY;
	}

	public void onDestroy()
	{
		if (m_tunnelThread == null)
		{
			return;
		}
		signalStopService();

		try
		{
			m_tunnelThread.join();
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
		}
		m_tunnelThreadStopSignal = null;
		m_tunnelThread = null;
	}

	public void signalStopService()
	{
		if (m_tunnelThreadStopSignal != null)
		{
			m_tunnelThreadStopSignal.countDown();
		}
	}

	public void restartTunnel(final String socksServerAddress)
	{
		Log.i(TAG, "Restarting tunnel.");
		if (socksServerAddress == null ||
			socksServerAddress.equals(mSettings.mSocksServer))
		{
			m_parentService.broadcastVpnStart(true);
			return;
		}
		mSettings.mSocksServer = socksServerAddress;
		m_isReconnecting.set(true);

		signalStopService();
	}

	private void startTunnel()
	{
		m_tunnelThreadStopSignal = new CountDownLatch(1);
		m_tunnelThread =
			new Thread(
            new Runnable() {
				@Override
				public void run()
				{
					runTunnel(mSettings.mSocksServer, mSettings.mDnsResolver, mSettings.mDnsForward, mSettings.mUdpResolver, mSettings.mUdpDnsRelay);
				}
            });
		m_tunnelThread.start();
	}

	private void runTunnel(String socksServerAddress, String[] dnsResolver, boolean forwardDns, String udpResolver, boolean udpDnsRelay)
	{
		m_isStopping.set(false);

		try
		{
			if (!m_tunnel.startTunneling(socksServerAddress, dnsResolver, forwardDns, udpResolver, udpDnsRelay))
			{
				throw new Exception("application is not prepared or revoked");
			}
			Log.i(TAG, "VPN service running");
			m_parentService.broadcastVpnStart(true);

			try
			{
				m_tunnelThreadStopSignal.await();
			}
			catch (InterruptedException e)
			{
				Thread.currentThread().interrupt();
			}

			m_isStopping.set(true);

		}
		catch (Exception e)
		{
			Log.e(TAG, String.format("Start tunnel failed: %s", e.getMessage()));
			SkStatus.logError("[VPN] Tunnel thread error: " + e.getMessage());
			m_parentService.broadcastVpnStart(false);
		}
		finally
		{
			if (m_isReconnecting.get())
			{
				Log.i(TAG, "Stopping tunnel.");
				m_tunnel.stopTunneling();
			}
			else
			{
				Log.i(TAG, "Stopping VPN and tunnel.");
				m_tunnel.stop();
				m_parentService.stopForeground(true);
				m_parentService.stopSelf();
			}
			m_isReconnecting.set(false);
		}
	}

	//----------------------------------------------------------------------------
	// Tunnel.HostService
	//----------------------------------------------------------------------------

	@Override
	public String getAppName()
	{
		return getContext().getString(R.string.app_name);
	}

	@Override
	public Context getContext()
	{
		return m_parentService;
	}

	@Override
	public VpnService getVpnService()
	{
		return m_parentService;
	}

	@Override
	public VpnService.Builder newVpnServiceBuilder()
	{
		VpnService.Builder builder = m_parentService.newBuilder();

		try {
			SharedPreferences prefs = new Settings(getContext()).getPrefsPrivate();
			int tunnelType = prefs.getInt(Settings.TUNNELTYPE_KEY, Settings.bTUNNEL_TYPE_SSH_DIRECT);

			if (tunnelType == Settings.bTUNNEL_TYPE_SLOWDNS) {
				builder.setMtu(1280);
			} else {
				builder.setMtu(1400);
			}
		} catch (Exception ignored) {
			try {
				builder.setMtu(1400);
			} catch (Exception ignored2) {}
		}

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			try {
				builder.addDisallowedApplication(getContext().getPackageName());
			} catch (PackageManager.NameNotFoundException ignored) {
			} catch (Exception ignored) {
			}
		}

		return builder;
	}

	@Override
	public void onDiagnosticMessage(String message)
	{
		SharedPreferences prefs = new Settings(getContext()).getPrefsPrivate();
		
		if (prefs.getBoolean(Settings.CONFIG_PROTEGER_KEY, false) && mSettings != null && mSettings.mExcludeIps != null) {
			for (String ip : mSettings.mExcludeIps) {
				if (ip != null && !ip.isEmpty()) {
					message = message.replace(ip, "********");
				}
			}
		}
		
		SkStatus.logInfo(message);
	}

	@Override
	public void onTunnelConnected()
	{
		SkStatus.logInfo("VPNService Connected");
	}

	@Override
	@TargetApi(Build.VERSION_CODES.M)
	public void onVpnEstablished()
	{
		SkStatus.logInfo("<font color='#00E676'><b>VPN Interface Established (Icon Kunci Aktif)</b></font>");
		startTunnel();
	}
}
