package com.radiofreederp.nodebbintegration.utils;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Tells this server or proxy apart from others that use the same API key, such
 * as the proxies of one network, so that the forum can keep each one's players
 * and show them all. It stays the same across restarts, so that a restarted
 * proxy replaces its own players on the forum instead of adding a second list.
 *
 * Made from the machine's name and the plugin's folder: proxies set up by
 * copying one proxy's folder still differ, by machine or by folder. Hashed, so
 * that neither is sent to the forum.
 */
public final class InstanceId {
    private InstanceId() {}

    public static String of(String folder) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] hash = sha.digest((hostName() + "\n" + folder).getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 8; i++) hex.append(String.format("%02x", hash[i]));
            return hex.toString();
        } catch (Exception e) {
            // Every Java has SHA-256; a random id only lasts until a restart.
            return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
    }

    private static String hostName() {
        // Set in containers, where each container is its own machine.
        String name = System.getenv("HOSTNAME");
        if (name == null || name.isEmpty()) name = System.getenv("COMPUTERNAME");
        if (name != null && !name.isEmpty()) return name;

        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "";
        }
    }
}
