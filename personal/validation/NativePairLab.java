package app.gentlevanguard.deck;

import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.net.ssl.SSLHandshakeException;

final class NativePairLab {
    public static void main(String[] args) throws Exception {
        var image=ImageIO.read(System.in);
        int w=image.getWidth(),h=image.getHeight();
        byte[] pixels=new byte[w*h];
        for(int i=0;i<pixels.length;i++) pixels[i]=(byte)image.getRGB(i%w,i/w);
        String raw=QrData.read(pixels,w,h);
        long now=System.currentTimeMillis();
        QrData data=QrData.parse(raw,"",now);
        if(data==null || data.pin==null || !data.wifi.equals("https://192.168.1.9:8294")
            || QrData.parse(raw,"",data.until)!=null || QrData.parse(raw+"|","",now)!=null)
            throw new AssertionError("Invalid QR boundary");
        for(String host:new String[]{"127.0.0.1","8.8.8.8","192.168.1.999","user@192.168.1.9","example.org"})
            if(QrData.parse(raw.replace("192.168.1.9",host),"",now)!=null)throw new AssertionError(host);
        // The disposable host runs on loopback. Its actual leaf is in the Windows QR.
        String origin="https://127.0.0.1:8394";
        try {
            PinnedPc.login(origin,Base64.getEncoder().encodeToString(new byte[32]),data.digits,null);
            throw new AssertionError("Unexpected trust");
        } catch(SSLHandshakeException expected) { }
        var paired=PinnedPc.login(origin,data.pin,data.digits,null);
        if(!paired.body.contains("\"accessToken\""))throw new AssertionError("No access");
        var next=PinnedPc.login(origin,data.pin,null,paired.refresh);
        if(!next.body.contains("\"accessToken\"") || next.refresh.equals(paired.refresh))
            throw new AssertionError("Refresh failed");
        try {
            PinnedPc.login(origin,data.pin,data.digits,null);
            throw new AssertionError("Replayed code");
        } catch(IOException expected) {
            if(!"Enrollment rejected".equals(expected.getMessage()))throw expected;
        }
    }
}
