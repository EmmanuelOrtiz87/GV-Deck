package app.gentlevanguard.deck;

final class RouteQrTest {
    public static void main(String[] args) {
        javax.net.ssl.SSLHandshakeException reset=new javax.net.ssl.SSLHandshakeException("connection closed");
        reset.initCause(new java.io.EOFException());
        javax.net.ssl.SSLHandshakeException rejected=new javax.net.ssl.SSLHandshakeException("identity");
        rejected.initCause(new java.security.cert.CertificateException());
        if(Connections.identityFailure(reset) || !Connections.identityFailure(rejected)
            || !Connections.identityFailure(new javax.net.ssl.SSLPeerUnverifiedException("peer")))
            throw new AssertionError("transport loss versus certificate rejection");
        String tail=":8294|1900000000|001234|"+"A".repeat(43)+"=";
        String usb="GVUSB|https://127.0.0.1"+tail;
        String wifi="GVD2|https://192.168.1.2"+tail;
        long now=1899999999000L;
        if(QrData.parse(usb,null,now)==null || QrData.parse(wifi,null,now)==null)
            throw new AssertionError("valid routes");
        for(String invalid:new String[]{usb.replace("GVUSB","GVD2"),wifi.replace("GVD2","GVUSB"),
            wifi.replace("192.168.1.2","192.168.1.256"),wifi.replace("192.168.1.2","8.8.8.8"),
            wifi.replace("192.168.1.2","010.0.0.1"),wifi.replace(":8294",":8293")})
            if(QrData.parse(invalid,null,now)!=null)throw new AssertionError("invalid route");
        System.out.println("USB and Wi-Fi QR separation OK");
    }
}
