package app.gentlevanguard.deck;

import java.net.*;

public final class WakeTest {
    private static void require(boolean value) {
        if (!value) throw new AssertionError("Wake-on-LAN");
    }

    public static void main(String[] args) throws Exception {
        InetAddress host = InetAddress.getByName("192.168.7.29");
        InetAddress phone = InetAddress.getByName("192.168.7.80");
        require(WakePacket.broadcast(phone, 24, host).getHostAddress().equals("192.168.7.255"));
        require(WakePacket.broadcast(phone, 25, host).getHostAddress().equals("192.168.7.127"));
        require(WakePacket.broadcast(phone, 26, host) == null);
        require(WakePacket.broadcast(phone, 31, host) == null);
        require(WakePacket.broadcast(phone, 0, host) == null);
        require(WakePacket.broadcast(phone, 24, phone) == null);
        require(WakePacket.broadcast(phone, 24, InetAddress.getByName("192.168.7.0")) == null);
        require(WakePacket.broadcast(phone, 24, InetAddress.getByName("192.168.7.255")) == null);
        require(WakePacket.broadcast(phone, 24, InetAddress.getByName("::1")) == null);
        for (String mac : new String[]{"", "00:00:00:00:00:00", "01:12:34:56:78:90", "ff:ff:ff:ff:ff:ff", "xy:12:34:56:78:90"}) {
            try {
                WakePacket.magic(mac);
                throw new AssertionError("Accepted invalid address");
            } catch (IllegalArgumentException expected) {
                // Invalid or multicast hardware address.
            }
        }
        InetAddress loop = InetAddress.getByName("127.0.0.1");
        try (DatagramSocket receiver = new DatagramSocket(0, loop);
             DatagramSocket sender = new DatagramSocket(0, loop)) {
            receiver.setSoTimeout(2000);
            WakePacket.send(sender, loop, receiver.getLocalPort(), "02:23:45:67:89:AB");
            DatagramPacket received = new DatagramPacket(new byte[204], 204);
            receiver.receive(received);
            require(received.getLength() == 102);
            int[] octets = {2, 35, 69, 103, 137, 171};
            for (int i = 0; i < 102; i++)
                require((received.getData()[i] & 255) == (i < 6 ? 255 : octets[i % 6]));
        }
        System.out.println("Wake-on-LAN OK: local subnet, validation, UDP loopback, 102 bytes");
    }
}
