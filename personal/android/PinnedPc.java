package app.gentlevanguard.deck;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.*;

// Trust only the leaf displayed by the desktop. The stable local TLS identity must also cover loopback.
final class PinnedPc {
    static HttpsURLConnection configure(HttpsURLConnection c, String fingerprint) throws IOException {
        try {
            SSLContext tls = SSLContext.getInstance("TLS");
            tls.init(null, new TrustManager[]{new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
                public void checkClientTrusted(X509Certificate[] c,String auth) throws CertificateException {
                    throw new CertificateException();
                }
                public void checkServerTrusted(X509Certificate[] chain,String auth) throws CertificateException {
                    if(chain == null || chain.length == 0) throw new CertificateException();
                    chain[0].checkValidity();
                    try {
                        byte[] hash=MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded());
                        String pin=java.util.Base64.getEncoder().encodeToString(hash);
                        if(!pin.equals(fingerprint)) throw new CertificateException("Different PC certificate");
                    } catch(NoSuchAlgorithmException e){throw new CertificateException(e);}
                }
            }},null);
            c.setSSLSocketFactory(tls.getSocketFactory());
            // An address is only a route. Verify the stable loopback SAN and exact QR
            // identity again, including for a connection reused by Android.
            c.setHostnameVerifier((host,session)->{
                try {
                    X509Certificate leaf=(X509Certificate)session.getPeerCertificates()[0];
                    leaf.checkValidity();
                    String pin=java.util.Base64.getEncoder().encodeToString(
                        MessageDigest.getInstance("SHA-256").digest(leaf.getEncoded()));
                    if(!fingerprint.equals(pin) || leaf.getSubjectAlternativeNames()==null)return false;
                    for(java.util.List<?> san:leaf.getSubjectAlternativeNames())
                        if(Integer.valueOf(7).equals(san.get(0)) && "127.0.0.1".equals(san.get(1)))return true;
                } catch(GeneralSecurityException | SSLPeerUnverifiedException invalid){return false;}
                return false;
            });
            c.setConnectTimeout(5000);
            c.setReadTimeout(11000);
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            return c;
        } catch(GeneralSecurityException e){throw new IOException(e);}
    }

    static final class Reply {
        final String body,refresh;
        Reply(String body,String refresh){this.body=body;this.refresh=refresh;}
    }
    static Reply login(String origin,String pin,String code,String refresh) throws IOException {
        boolean renew=code==null;
        if(renew && (refresh==null || refresh.isEmpty())) throw new IOException();
        if(!renew && !code.matches("[0-9]{6}")) throw new IOException();
        URL url=new URL(origin+"/api/auth/"+(renew?"refresh":"device-enrollment/redeem"));
        HttpsURLConnection c=configure((HttpsURLConnection)url.openConnection(Proxy.NO_PROXY),pin);
        try {
            String cookie="md_refresh_"+url.getPort();
            if(renew)c.setRequestProperty("Cookie",cookie+"="+refresh);
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type","application/json");
            c.setDoOutput(true);
            byte[] bytes=(renew?"{}":"{\"token\":\""+code+"\"}").getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(bytes.length);
            try(OutputStream out=c.getOutputStream()){out.write(bytes);}
            if(c.getResponseCode()!=200)throw new IOException("Enrollment rejected");
            String next=null;
            for(int i=1;c.getHeaderFieldKey(i)!=null;i++){
                if(!"Set-Cookie".equalsIgnoreCase(c.getHeaderFieldKey(i)))continue;
                String pair=c.getHeaderField(i).split(";",2)[0];
                if(pair.startsWith(cookie+"="))next=pair.substring(cookie.length()+1);
            }
            if(next==null || next.isEmpty())throw new IOException("Missing session");
            StringBuilder text=new StringBuilder();
            try(Reader reader=new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8)){
                char[] buffer=new char[1024];int n;
                while((n=reader.read(buffer))!=-1){
                    if(text.length()+n>32768)throw new IOException();
                    text.append(buffer,0,n);
                }
            }
            return new Reply(text.toString(),next);
        } finally {c.disconnect();}
    }
}
