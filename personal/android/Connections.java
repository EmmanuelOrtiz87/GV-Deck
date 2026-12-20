package app.gentlevanguard.deck;

import java.util.ArrayList;
import java.util.List;

/** Deterministic policy. Alternate only the read subscription of a paired board. */
final class Connections {
    static final String USB = "https://127.0.0.1:8294";

    static boolean identityFailure(Throwable failure) {
        for(int i=0; failure!=null && i<12; i++,failure=failure.getCause()){
            if(failure instanceof java.security.cert.CertificateException ||
               failure instanceof javax.net.ssl.SSLPeerUnverifiedException)return true;
        }
        return false;
    }

    static int delaySeconds(int failures) {
        return 1 << Math.min(4, Math.max(0, failures));
    }

    static boolean transientHttp(int code) {
        return code == 502 || code == 503 || code == 504;
    }

    static List<String> choices(String wifi, String saved) {
        List<String> items = new ArrayList<>();
        if (!wifi.isEmpty()) items.add(wifi);
        items.add(USB);
        for (String raw : saved.split("\n")) {
            if (items.size() >= 8) break;
            try {
                String origin = Endpoint.origin(raw);
                if (origin.startsWith("https://") && !items.contains(origin)) items.add(origin);
            } catch (IllegalArgumentException ignored) {
                // A damaged preference must not prevent opening the connection screen.
            }
        }
        return items;
    }

    static int direction(float dx, float dy, float density) {
        if (Math.abs(dx) < 56 * density || Math.abs(dx) < 2 * Math.abs(dy)) return 0;
        return dx < 0 ? 1 : -1;
    }

    static String next(List<String> items, String current, int direction) {
        int index = items.indexOf(current);
        return items.get(index < 0 ? 0 : Math.floorMod(index + direction, items.size()));
    }
}
