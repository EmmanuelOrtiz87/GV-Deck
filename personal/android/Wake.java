package app.gentlevanguard.deck;

import android.app.AlertDialog;
import android.net.*;
import android.widget.Toast;
import java.io.IOException;
import java.net.*;

final class Wake {
    static void confirm(DeckActivity app, String wifi) {
        String mac = app.getString(R.string.wake_mac);
        if (mac.isEmpty()) {
            Toast.makeText(app, app.tr("Volvé a compilar con el adaptador de la PC conectado.",
                "Rebuild with the PC adapter connected.", "Recompile com o adaptador do PC conectado."), Toast.LENGTH_LONG).show();
            return;
        }
        String host = Uri.parse(wifi).getHost();
        new AlertDialog.Builder(app)
            .setTitle("Wake-on-LAN · " + host)
            .setMessage(app.tr("Usá la Wi-Fi de tu PC. El adaptador debe admitir el encendido por red y tenerlo activado.",
                "Use the same Wi-Fi as your PC. Its adapter must support and enable network wake.",
                "Use o Wi-Fi do PC. O adaptador precisa aceitar e ter a ativação pela rede habilitada."))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(app.tr("Enviar", "Send", "Enviar"), (d, which) ->
                new Thread(() -> send(app, host, mac), "GV-Wake").start()).show();
    }

    private static void send(DeckActivity app, String host, String mac) {
        boolean sent;
        try {
            ConnectivityManager cm = app.getSystemService(ConnectivityManager.class);
            Network wifi = cm.getActiveNetwork();
            NetworkCapabilities caps = wifi == null ? null : cm.getNetworkCapabilities(wifi);
            LinkProperties link = wifi == null ? null : cm.getLinkProperties(wifi);
            if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN) || link == null)
                throw new IOException("No Wi-Fi");
            InetAddress pc = InetAddresses.parseNumericAddress(host);
            InetAddress target = null;
            for (LinkAddress address : link.getLinkAddresses()) {
                target = WakePacket.broadcast(address.getAddress(), address.getPrefixLength(), pc);
                if (target != null) break;
            }
            if (target == null) throw new IOException("Different subnet");
            try (DatagramSocket socket = new DatagramSocket()) {
                wifi.bindSocket(socket);
                WakePacket.send(socket, target, 9, mac);
            }
            sent = true;
        } catch (IOException | IllegalArgumentException | SecurityException failure) {
            sent = false;
        }
        app.getSharedPreferences("deck",0).edit().putLong("wakeAt",System.currentTimeMillis())
            .putBoolean("wakeSent",sent).apply();
        String message = sent ? app.tr("Señal enviada. Esperá y abrí Wi-Fi para comprobar el encendido.",
            "Signal sent. Wait and open Wi-Fi to check.", "Sinal enviado. Aguarde e abra Wi-Fi para verificar.")
            : app.tr("No se pudo enviar. Revisá la Wi-Fi de la PC y la VPN.",
            "Could not send. Check local Wi-Fi and VPN.", "Falha no envio. Confira o Wi-Fi local e a VPN.");
        app.runOnUiThread(() -> {
            if (!app.isDestroyed() && !app.isFinishing()) Toast.makeText(app, message, Toast.LENGTH_LONG).show();
        });
    }
}
