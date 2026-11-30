package com.idlvpn.tunnel.tunnel.vpn;

import android.os.Parcel;
import android.os.Parcelable;

public class TunnelVpnSettings implements Parcelable {

  public String mSocksServer;
  public boolean mDnsForward;
  public String[] mDnsResolver;
  public String mUdpResolver;
  public String[] mExcludeIps;
  public boolean mUdpDnsRelay;
  public boolean bypass;
  public boolean mEnableFilterApps;
  public boolean mFilterBypassMode;
  public String[] mFilterApps;
  public boolean mTetheringSubnet;

  public TunnelVpnSettings(
      String socksServer,
      boolean dnsForward,
      String[] dnsResolver,
      boolean udpDnsRelay,
      String udpResolver,
      String[] excludeIps,
      boolean enableFilterApps,
      boolean filterBypassMode,
      String[] filterApps,
      boolean enableTethering,
      boolean useBypass) {
    this.mSocksServer = socksServer;
    this.mDnsForward = dnsForward;
    this.mDnsResolver = (dnsResolver != null) ? dnsResolver : new String[0];
    this.mUdpDnsRelay = udpDnsRelay;
    this.mUdpResolver = udpResolver;
    this.mExcludeIps = (excludeIps != null) ? excludeIps : new String[0];
    this.mEnableFilterApps = enableFilterApps;
    this.mFilterBypassMode = filterBypassMode;
    this.mFilterApps = (filterApps != null) ? filterApps : new String[0];
    this.mTetheringSubnet = enableTethering;
    this.bypass = useBypass;
  }

  @Override
  public int describeContents() {
    return 0;
  }

  @Override
  public void writeToParcel(Parcel dest, int flags) {
    dest.writeString(this.mSocksServer);
    dest.writeByte((byte) (this.mDnsForward ? 1 : 0));
    dest.writeStringArray(this.mDnsResolver);
    dest.writeByte((byte) (this.mUdpDnsRelay ? 1 : 0));
    dest.writeString(this.mUdpResolver);
    dest.writeStringArray(this.mExcludeIps);
    dest.writeByte((byte) (this.mEnableFilterApps ? 1 : 0));
    dest.writeByte((byte) (this.mFilterBypassMode ? 1 : 0));
    dest.writeStringArray(this.mFilterApps);
    dest.writeByte((byte) (this.mTetheringSubnet ? 1 : 0));
    dest.writeByte((byte) (this.bypass ? 1 : 0));
  }

  protected TunnelVpnSettings(Parcel in) {
    this.mSocksServer = in.readString();
    this.mDnsForward = in.readByte() != 0;
    this.mDnsResolver = in.createStringArray();
    this.mUdpDnsRelay = in.readByte() != 0;
    this.mUdpResolver = in.readString();
    this.mExcludeIps = in.createStringArray();
    this.mEnableFilterApps = in.readByte() != 0;
    this.mFilterBypassMode = in.readByte() != 0;
    this.mFilterApps = in.createStringArray();
    this.mTetheringSubnet = in.readByte() != 0;
    this.bypass = in.readByte() != 0;
  }

  public static final Creator<TunnelVpnSettings> CREATOR =
      new Creator<TunnelVpnSettings>() {
        @Override
        public TunnelVpnSettings createFromParcel(Parcel source) {
          return new TunnelVpnSettings(source);
        }

        @Override
        public TunnelVpnSettings[] newArray(int size) {
          return new TunnelVpnSettings[size];
        }
      };
}
