package com.radiofreederp.nodebbintegration.utils;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Forum addresses as people type them, such as {@code localhost:4567} or
 * {@code forum.example.com}, made into full URLs.
 *
 * An address without {@code http://} or {@code https://} gets https, unless
 * it is on this machine or the local network: those forums rarely have a
 * certificate, so they get http. An address with either is kept as it is.
 * Color codes, such as {@code &a}, are left out.
 */
public final class ForumURL {
    private ForumURL() {}

    private static final Pattern SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*://");
    private static final Pattern COLOR_CODES = Pattern.compile("[&§][0-9a-fk-orA-FK-OR]");
    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.\\d{1,3}\\.\\d{1,3}$");
    // Four digits: fc:: is short for 00fc::, which is not a local address.
    private static final Pattern LOCAL_IPV6 = Pattern.compile("^(f[cd][0-9a-f]{2}|fe[89ab][0-9a-f]):");

    /** The address with a scheme and a trailing slash. Blank stays blank. */
    public static String format(String address) {
        if (address == null) return null;

        String url = COLOR_CODES.matcher(address).replaceAll("").trim();
        if (url.isEmpty()) return url;

        if (!SCHEME.matcher(url).find()) url = (isLocal(host(url)) ? "http://" : "https://") + url;
        if (!url.endsWith("/")) url = url + "/";

        return url;
    }

    /**
     * Whether what is sent to this address can be read on its way: it is
     * neither encrypted nor on this machine or the local network.
     */
    public static boolean isInsecure(String address) {
        String url = format(address);
        if (url == null || url.isEmpty()) return false;

        String scheme = url.substring(0, url.indexOf("://")).toLowerCase(Locale.ROOT);
        // The socket.io client takes ws as http.
        if (!scheme.equals("http") && !scheme.equals("ws")) return false;

        return !isLocal(host(url.substring(scheme.length() + 3)));
    }

    /** What to tell an admin about an insecure address. */
    public static String insecureWarning(String address) {
        return "The API key is sent unencrypted to " + address + ", so others on the way there can read it. Use an https:// address if the forum has one.";
    }

    // The host of an address without a scheme: before any path, without any user or port.
    static String host(String address) {
        String host = address.split("[/?#]", 2)[0];
        host = host.substring(host.lastIndexOf('@') + 1);

        // [::1]:4567
        if (host.startsWith("[")) {
            int end = host.indexOf(']');
            return end < 0 ? host.substring(1) : host.substring(1, end);
        }

        // An IPv6 address without brackets has no port to take off.
        if (host.indexOf(':') != host.lastIndexOf(':')) return host;

        int colon = host.indexOf(':');
        return colon < 0 ? host : host.substring(0, colon);
    }

    /**
     * Whether a host is this machine or on the local network: localhost,
     * .localhost and .local names, loopback, private and link-local
     * addresses, and names without a dot, such as a Docker service.
     */
    static boolean isLocal(String host) {
        host = host.toLowerCase(Locale.ROOT);
        if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        if (host.isEmpty()) return false;

        if (host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".local")) return true;

        // IPv6: loopback, unique local (fc00::/7) and link-local (fe80::/10).
        if (host.contains(":")) {
            // An IPv4 address written as IPv6.
            if (host.startsWith("::ffff:") && host.contains(".")) return isLocal(host.substring(7));
            return host.equals("::1") || host.equals("0:0:0:0:0:0:0:1") || LOCAL_IPV6.matcher(host).find();
        }

        Matcher ip = IPV4.matcher(host);
        if (ip.matches()) {
            int a = Integer.parseInt(ip.group(1));
            int b = Integer.parseInt(ip.group(2));
            return a == 127 || a == 10 || (a == 192 && b == 168) || (a == 172 && b >= 16 && b <= 31) || (a == 169 && b == 254);
        }

        return !host.contains(".");
    }
}
