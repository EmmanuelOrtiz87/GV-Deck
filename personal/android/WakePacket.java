package app.gentlevanguard.deck;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.Arrays;

final class WakePacket {
    static byte[] magic(String mac) {
        if (mac == null || !mac.matches("(?i)[0-9a-f][02468ace](:[0-9a-f]{2}){5}") ||
            mac.equals("00:00:00:00:00:00")) throw new IllegalArgumentException("Invalid device address");
        byte[] packet = new byte[102];
        Arrays.fill(packet, 0, 6, (byte) 0xff);
        for (int i = 0; i < 6; i++) {
            byte value = (byte) Integer.parseInt(mac.substring(3*i, 3*i+2), 16);
            for (int pos = 6+i; pos < packet.length; pos += 6) packet[pos] = value;
        }
        return packet;
    }

    // Reject peer-to-peer prefixes and never send beyond the phone's local link.
    static InetAddress broadcast(InetAddress local, int prefix, InetAddress pc) throws IOException {
        if (local.getAddress().length != 4 || pc.getAddress().length != 4 ||
            !local.isSiteLocalAddress() || !pc.isSiteLocalAddress() ||
            prefix < 8 || prefix > 30 || local.equals(pc)) return null;
        int mask = -1 << (32 - prefix);
        int host = java.nio.ByteBuffer.wrap(pc.getAddress()).getInt();
        int phone = java.nio.ByteBuffer.wrap(local.getAddress()).getInt();
        if ((phone & mask) != (host & mask) || (host & ~mask) == 0 || (host | mask) == -1) return null;
        InetAddress target = InetAddress.getByAddress(java.nio.ByteBuffer.allocate(4).putInt(host | ~mask).array());
        return target.isSiteLocalAddress() ? target : null;
    }

    static void send(DatagramSocket socket, InetAddress target, int port, String mac) throws IOException {
        byte[] data = magic(mac);
        socket.setBroadcast(true);
        socket.send(new DatagramPacket(data, data.length, target, port));
    }
}
