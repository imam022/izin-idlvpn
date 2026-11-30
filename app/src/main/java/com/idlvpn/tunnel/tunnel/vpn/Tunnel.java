/*
 * Copyright (c) 2015, Psiphon Inc.
 * All rights reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.idlvpn.tunnel.tunnel.vpn;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import com.idlvpn.tunnel.MainService;
import com.idlvpn.tunnel.logger.SkStatus;
import java.io.IOException;
import java.util.Collection;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Baseado no Cordova Plugin Tun2Socks
 * @author dFiR30n
 */
public class Tunnel
{

	public interface HostService
	{
		public String getAppName();

		public Context getContext();

		public Object getVpnService();

		public Object newVpnServiceBuilder();

		public void onDiagnosticMessage(String message);

		public void onTunnelConnected();

		public void onVpnEstablished();
	}

	enum Signal
    {
        STOP_TUNNEL,
        UNEXPECTED_DISCONNECT
	}

	private final HostService mHostService;
	private VpnUtils.PrivateAddress mPrivateAddress;
	private AtomicReference<ParcelFileDescriptor> mTunFd;
	private AtomicBoolean mRoutingThroughTunnel;
	private Tun2Socks mTun2Socks;
	private Pdnsd mPdnsd;
	private NetworkSpace mRoutes;
	private BlockingQueue<Signal> m_signalQueue;
	private static Tunnel mTunnel;

	public static synchronized Tunnel newTunnel(HostService hostService)
	{
		if (mTunnel != null)
		{
			mTunnel.stop();
		}
		mTunnel = new Tunnel(hostService);
		return mTunnel;
	}

	private Tunnel(HostService hostService)
	{
		mHostService = hostService;
		mTunFd = new AtomicReference<ParcelFileDescriptor>();
		mRoutingThroughTunnel = new AtomicBoolean(false);
		mRoutes = new NetworkSpace();
	}

	public Object clone() throws CloneNotSupportedException
	{
		throw new CloneNotSupportedException();
	}

	//----------------------------------------------------------------------------------------------
	// Public API
	//----------------------------------------------------------------------------------------------

	public synchronized boolean startRouting(TunnelVpnSettings settings) throws java.lang.Exception
	{
		return startVpn(settings.mDnsForward, settings.mDnsResolver, settings.mExcludeIps,
						settings.mEnableFilterApps, settings.mFilterBypassMode, settings.mFilterApps, settings.mTetheringSubnet, settings.bypass);
	}

	public synchronized boolean startTunneling(String socksServerAddress, String[] dnsResolver, boolean forwardDns, String udpResolver, boolean udpDnsRelay)
	throws Exception
	{
		return routeThroughTunnel(socksServerAddress, dnsResolver, forwardDns, udpResolver, udpDnsRelay);
	}

	public synchronized void stopTunneling()
	{
		stopRoutingThroughTunnel();
	}

	public synchronized void stop()
	{
		stopVpn();
	}

	//----------------------------------------------------------------------------
	// VPN Routing
	//----------------------------------------------------------------------------

	private static final String VPN_INTERFACE_NETMASK = "255.255.255.0";
	private static final String DNS_RESOLVER_IP = "8.8.8.8";
	private static final int DNS_RESOLVER_PORT = 53;

	// Kalibrasi MTU default ke 1300 agar paket SlowDNS tidak drop/terfragmentasi
	private int mMtu = 1300;

	private boolean startVpn(boolean forwardDns, String[] dnsResolver, String[] excludeIps,
							 boolean enabledFilter, boolean filterBypassMode, String[] filterApps, boolean enableTethering, boolean useBypass) throws java.lang.Exception
	{
		StringBuilder routeMessage = new StringBuilder("Routes: ");

		mPrivateAddress = VpnUtils.selectPrivateAddress();

		// Exclude IPs dari tun0 agar socket biner/SSH tidak memutar kembali ke VPN (routing loop)
		if (excludeIps != null) {
			for (String ip : excludeIps) {
				if (ip != null && !ip.trim().isEmpty()) {
					mRoutes.addIP(new CIDRIP(ip.trim(), 32), false);
				}
			}
		}

		Locale previousLocale = Locale.getDefault();

		final String errorMessage = "startVpn failed";
		try
		{
			Locale.setDefault(new Locale("en"));

			ParcelFileDescriptor tunFd = null;

			// Inisialisasi Builder VPN
			VpnService.Builder builder =
				((VpnService.Builder) mHostService.newVpnServiceBuilder())
				.addAddress(mPrivateAddress.mIpAddress, mPrivateAddress.mPrefixLength);

			mRoutes.addIP(new CIDRIP("0.0.0.0", 0), true);
			mRoutes.addIP(new CIDRIP("10.0.0.0", 8), false);
			mRoutes.addIP(new CIDRIP(mPrivateAddress.mSubnet, mPrivateAddress.mPrefixLength), false);

			if (enableTethering) {
                mRoutes.addIP(new CIDRIP("192.168.42.0", 23), false);
                mRoutes.addIP(new CIDRIP("192.168.44.0", 24), false);
                mRoutes.addIP(new CIDRIP("192.168.49.0", 24), false);
            }

			// Masukkan DNS Resolver ke interface VPN
			if (dnsResolver != null) {
				for (String dns : dnsResolver) {
					try {
						if (dns != null && !dns.trim().isEmpty()) {
							builder.addDnsServer(dns.trim());
							mRoutes.addIP(new CIDRIP(dns.trim(), 32), forwardDns);
						}
					} catch (IllegalArgumentException iae) {
						mHostService.onDiagnosticMessage(String.format("Error saat menambah DNS %s: %s", dns, iae.getLocalizedMessage()));
					}
				}
			}

			// Kalibrasi MTU aman
			String release = Build.VERSION.RELEASE;
			if ((Build.VERSION.SDK_INT == Build.VERSION_CODES.KITKAT && !release.startsWith("4.4.3")
                && !release.startsWith("4.4.4") && !release.startsWith("4.4.5") && !release.startsWith("4.4.6"))
                && mMtu < 1280) {
				mMtu = 1280;
			}
			int safeMtu = (mMtu > 1400) ? 1400 : (mMtu < 1280 ? 1280 : mMtu);
builder.setMtu(safeMtu);

			// Tambah rute IP
			Collection<NetworkSpace.IpAddress> include_routes = mRoutes.getNetworks(true);
			Iterator<NetworkSpace.IpAddress> it = include_routes.iterator();
			while (it.hasNext()) {
				NetworkSpace.IpAddress ip = it.next();
				routeMessage.append(String.format("%s/%d, ", ip.getIPv4Address(), ip.networkMask));
			}
			if (routeMessage.toString().endsWith(", ")) {
				routeMessage.setLength(routeMessage.length() - 2);
			}

			mHostService.onDiagnosticMessage(routeMessage.toString());

			NetworkSpace.IpAddress multicastRange = new NetworkSpace.IpAddress(new CIDRIP("224.0.0.0", 3), true);

			for (NetworkSpace.IpAddress route : mRoutes.getPositiveIPList()) {
				try {
					if (multicastRange.containsNet(route)) {
						SkStatus.logDebug("VPN: Ignoring multicast route: " + route.toString());
					} else {
						builder.addRoute(route.getIPv4Address(), route.networkMask);
					}
				} catch (IllegalArgumentException ignored) {}
			}

			// Pengecualian Paket Aplikasi (Bypass Proteksi Routing Loop)
			if (Build.VERSION.SDK_INT >= 21) {
				// Selalu bypass paket dari aplikasi sendiri agar biner libdns tidak terjebak di antarmuka tun0
				try {
					builder.addDisallowedApplication(mHostService.getContext().getPackageName());
					mHostService.onDiagnosticMessage("<font color='#00E676'><b>SlowDNS / App Socket Bypass Aktif</b></font>");
				} catch (Exception ignored) {}

				if (enabledFilter && filterApps != null) {
					for (String app_pacote : filterApps) {
						try {
							if (filterBypassMode) {
								builder.addDisallowedApplication(app_pacote);
							} else {
								builder.addAllowedApplication(app_pacote);
							}
						} catch (PackageManager.NameNotFoundException e) {
							mHostService.onDiagnosticMessage("Aplikasi \"" + app_pacote + "\" tidak ditemukan.");
						}
					}
				}
			}

			// Establish TunFd
			tunFd = builder
				.setSession(mHostService.getAppName())
				.setConfigureIntent(MainService.getGraphPendingIntent(mHostService.getContext()))
				.establish();

			if (tunFd == null)
			{
				return false;
			}

			mTunFd.set(tunFd);
			mRoutingThroughTunnel.set(false);
			mHostService.onVpnEstablished();

			mRoutes.clear();

		}
		catch (IllegalArgumentException | SecurityException | IllegalStateException e)
		{
			throw new Exception(errorMessage, e);
		}
		finally
		{
			Locale.setDefault(previousLocale);
		}

		return true;
	}

	private boolean routeThroughTunnel(final String socksServerAddress, final String[] dnsResolver, boolean forwardDns, final String udpResolver, final boolean transparentDns)
	{
		if (!mRoutingThroughTunnel.compareAndSet(false, true))
		{
			return false;
		}

		final ParcelFileDescriptor tunFd = mTunFd.get();
		if (tunFd == null)
		{
			return false;
		}

		// Pdnsd Local Relay
		String dnsgwRelay = null;
		if (forwardDns) {
			int pdnsdPort = VpnUtils.findAvailablePort(8091, 10);
			String[] mServidorDNS = dnsResolver;
			dnsgwRelay = String.format("%s:%d", mPrivateAddress.mIpAddress, pdnsdPort);

			mPdnsd = new Pdnsd(mHostService.getContext(), mServidorDNS, DNS_RESOLVER_PORT,
							   mPrivateAddress.mIpAddress, pdnsdPort);
			mPdnsd.setOnPdnsdListener(new Pdnsd.OnPdnsdListener(){
					@Override
					public void onStart(){}
					@Override
					public void onStop(){
						stop();
					}
				});

			mPdnsd.start();
		}

		// Tun2Socks Engine
		mTun2Socks = new Tun2Socks(mHostService.getContext(), tunFd, mMtu,
								   mPrivateAddress.mRouter, VPN_INTERFACE_NETMASK, socksServerAddress,
								   udpResolver, dnsgwRelay, transparentDns);

		mTun2Socks.setOnTun2SocksListener(new Tun2Socks.OnTun2SocksListener(){
				@Override
				public void onStart(){}
				@Override
				public void onStop(){
					stop();
				}
			});

		mTun2Socks.start();
		mHostService.onTunnelConnected();

		return true;
	}

	private void stopRoutingThroughTunnel()
	{
		if (mTun2Socks != null && mTun2Socks.isAlive()) {
			mTun2Socks.interrupt();
		}
		mTun2Socks = null;

		if (mPdnsd != null && mPdnsd.isAlive()) {
			mPdnsd.interrupt();
		}
		mPdnsd = null;
	}

	public void signalUnexpectedDisconnect()
    {
        if (m_signalQueue != null)
        {
            m_signalQueue.clear();
            m_signalQueue.offer(Signal.UNEXPECTED_DISCONNECT);
        }
    }

	private void stopVpn()
	{
		stopRoutingThroughTunnel();

		ParcelFileDescriptor tunFd = mTunFd.getAndSet(null);
		if (tunFd != null)
		{
			try
			{
				mHostService.onDiagnosticMessage("VPNService Disconnected");
				tunFd.close();
			}
			catch (IOException ignored) {}
		}
	}

}
