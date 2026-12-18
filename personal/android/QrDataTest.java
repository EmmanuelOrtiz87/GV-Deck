package app.gentlevanguard.deck;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

final class QrDataTest {
    public static void main(String[] args) throws Exception {
        BufferedImage image = ImageIO.read(new File(args[0]));
        int w = image.getWidth(), h = image.getHeight();
        byte[] y = new byte[w * h];
        for (int i = 0; i < y.length; i++) y[i] = (byte)image.getRGB(i % w, i / w);
        String raw = QrData.read(y, w, h);
        String origin = "https://192.168.0.2:8294";
        long now = 1899999999000L;
        QrData valid = QrData.parse(raw, origin, now);
        if (valid == null || !valid.script().contains("001234") ||
            QrData.parse(raw, origin, now + 1000) != null ||
            QrData.parse(raw, origin, now - 1000000) != null ||
            QrData.parse(raw, origin + "0", now) != null ||
            QrData.parse(raw.replace("001234","00000'"), origin, now) != null ||
            QrData.parse(raw + "|", origin, now) != null ||
            QrData.parse("gvdeck://test", origin, now) != null) throw new AssertionError();
        System.out.println("QR Windows to Android OK");
    }
}
