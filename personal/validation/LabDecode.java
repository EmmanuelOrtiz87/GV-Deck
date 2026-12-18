package app.gentlevanguard.deck;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.*;

final class LabDecode {
    public static void main(String[] args) throws Exception {
        BufferedImage image = ImageIO.read(System.in);
        int w = image.getWidth(), h = image.getHeight();
        byte[] y = new byte[w * h];
        for (int i = 0; i < y.length; i++) y[i] = (byte)image.getRGB(i % w, i / w);
        String raw = QrData.read(y, w, h);
        String origin = "https://127.0.0.1:8394";
        long now = System.currentTimeMillis();
        QrData data = QrData.parse(raw, origin, now);
        if (data == null || QrData.parse(raw, origin, now + 960001) != null ||
            QrData.parse(raw, "https://127.0.0.1:8294", now) != null) throw new AssertionError();
        if (args.length == 0) {
            // Private pipe to the headless test only, never the terminal.
            if (System.console() != null) throw new IllegalStateException();
            System.out.print(data.script());
            return;
        }
        JFrame window = new JFrame("GV Deck · QR temporal USB");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.add(new JLabel(new ImageIcon(image.getScaledInstance(w*2,h*2,java.awt.Image.SCALE_REPLICATE))));
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }
}
