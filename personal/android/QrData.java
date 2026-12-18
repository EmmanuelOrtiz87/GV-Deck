package app.gentlevanguard.deck;

import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

final class QrData {
    final String wifi;
    final long until;
    private final String digits;
    private QrData(String wifi, long until, String digits) {
        this.wifi = wifi;
        this.until = until;
        this.digits = digits;
    }
    static String read(byte[] y, int width, int height) throws ReaderException {
        LuminanceSource src = new PlanarYUVLuminanceSource(y, width, height, 0, 0, width, height, false);
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(src))).getText();
    }
    static QrData parse(String raw, String wifi, long now) {
        if (raw == null || raw.length() > 100 || wifi == null || !wifi.startsWith("https://")) return null;
        try { if (!wifi.equals(Endpoint.origin(wifi))) return null; }
        catch (IllegalArgumentException invalid) { return null; }
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 4 || !"GVD1".equals(parts[0]) || !wifi.equals(parts[1])
                || !parts[2].matches("[0-9]{10}") || !parts[3].matches("[0-9]{6}")) return null;
        long end = Long.parseLong(parts[2]) * 1000L;
        if (end <= now || end > now + 960000L) return null;
        return new QrData(wifi, end, parts[3]);
    }
    // Only after consent. Feed the same input as typing. Never put the code in a URL or local storage.
    String script() {
        return "(function(){if(location.origin!=='" + wifi + "'||location.pathname!=='/'||Date.now()>=" + until
            + ")return false;var i=document.querySelector('form.wc-login input[name=pairing-code]');"
            + "if(!i||i.disabled||i.value)return false;i.value='" + digits
            + "';i.dispatchEvent(new Event('input',{bubbles:true}));return true;})()";
    }
}
