package app.gentlevanguard.deck;

import java.net.URI;

final class Endpoint {
    static String origin(String input) {
        String url = input.trim();
        if (!url.contains("://")) url = "http://" + url;
        URI uri = URI.create(url);
        String host = uri.getHost();
        String scheme = uri.getScheme();
        int port = uri.getPort();
        if (!("https".equals(scheme) || "http".equals(scheme)) || host == null ||
            uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null ||
            !(uri.getPath().isEmpty() || uri.getRawPath().equals("/")) || port == 0 || port > 65535)
            throw new IllegalArgumentException();
        if (!host.matches("(192\\.168|10\\.[0-9]{1,3}|172\\.(1[6-9]|2[0-9]|3[01]))\\.[0-9]{1,3}\\.[0-9]{1,3}|127\\.0\\.0\\.1"))
            throw new IllegalArgumentException();
        for (String part : host.split("\\.")) {
            int octet = Integer.parseInt(part);
            if (octet > 255 || !Integer.toString(octet).equals(part)) throw new IllegalArgumentException();
        }
        if (port < 0) port = scheme.equals("https") ? 8294 : 8293;
        return scheme + "://" + host + ":" + port;
    }
}
