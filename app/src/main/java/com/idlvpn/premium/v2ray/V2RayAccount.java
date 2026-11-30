package com.idlvpn.premium.v2ray;

import java.io.Serializable;

public class V2RayAccount implements Serializable {
    public String protocol = "vless"; // "vless" atau "vmess"
    public String uuid = "";
    public String host = "";           // Domain VPS asli user (akan jadi header Host WS)
    public int port = 443;
    public String path = "/";
    public String sni = "";
    public String security = "none";   // "none" atau "tls"

    public boolean isTLS() {
        return "tls".equalsIgnoreCase(security);
    }
}
