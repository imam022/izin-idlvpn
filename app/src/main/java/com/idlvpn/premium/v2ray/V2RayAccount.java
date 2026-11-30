package com.idlvpn.premium.v2ray;

import java.io.Serializable;

public class V2RayAccount implements Serializable {
    public String protocol = "vless";
    public String uuid = "";
    public String method = "";
    public String host = "";
    public int port = 443;
    public String path = "/";
    public String sni = "";
    public String security = "none";
    public String obfs = "";
    public String obfsPassword = "";

    public boolean isTLS() {
        return "tls".equalsIgnoreCase(security);
    }
}
