package com.radiofreederp.nodebbintegration.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForumURLTest {

    @Test
    void localAddressesGetHttp() {
        assertEquals("http://localhost:4567/", ForumURL.format("localhost:4567"));
        assertEquals("http://LOCALHOST/", ForumURL.format("LOCALHOST"));
        assertEquals("http://forum.localhost/", ForumURL.format("forum.localhost"));
        assertEquals("http://nodebb.local:4567/", ForumURL.format("nodebb.local:4567"));
        assertEquals("http://127.0.0.1:4567/", ForumURL.format("127.0.0.1:4567"));
        assertEquals("http://192.168.2.139:4567/", ForumURL.format("192.168.2.139:4567"));
        assertEquals("http://10.0.0.5/forum/", ForumURL.format("10.0.0.5/forum"));
        assertEquals("http://172.20.1.1/", ForumURL.format("172.20.1.1"));
        assertEquals("http://[::1]:4567/", ForumURL.format("[::1]:4567"));
        assertEquals("http://nodebb:4567/", ForumURL.format("nodebb:4567"));
    }

    @Test
    void publicAddressesGetHttps() {
        assertEquals("https://forum.example.com/", ForumURL.format("forum.example.com"));
        assertEquals("https://example.com:4567/forum/", ForumURL.format("example.com:4567/forum"));
        assertEquals("https://8.8.8.8/", ForumURL.format("8.8.8.8"));
        assertEquals("https://172.32.0.1/", ForumURL.format("172.32.0.1"));
        assertEquals("https://192.169.0.1/", ForumURL.format("192.169.0.1"));
        assertEquals("https://example.local.com/", ForumURL.format("example.local.com"));
    }

    @Test
    void schemesAreKept() {
        assertEquals("https://localhost:4567/", ForumURL.format("https://localhost:4567"));
        assertEquals("http://forum.example.com/", ForumURL.format("http://forum.example.com/"));
        assertEquals("HTTP://localhost/", ForumURL.format(" HTTP://localhost "));
    }

    @Test
    void colorCodesAreLeftOut() {
        assertEquals("https://forum.example.com/", ForumURL.format("&aforum.example.com&r"));
        assertEquals("http://localhost:4567/", ForumURL.format("§9 http://localhost:4567"));
    }

    @Test
    void blankStaysBlank() {
        assertEquals("", ForumURL.format("  "));
        assertNull(ForumURL.format(null));
    }

    @Test
    void unencryptedPublicAddressesAreInsecure() {
        for (String address : new String[] {
            "http://forum.example.com", "HTTP://FORUM.EXAMPLE.COM:4567/forum/", "ws://forum.example.com",
            "http://8.8.8.8:4567", "http://172.32.0.1", "http://192.168.1.1.example.com", "http://localhost.example.com",
            "http://10.example.com", "http://[2001:db8::1]:4567", "http://[fc::1]", "http://[::ffff:8.8.8.8]",
            "http://localhost@example.com", "http://localhost:4567@example.com", "http://user:pass@example.com",
            "http://example.com/?@localhost", "&ahttp://forum.example.com"
        }) assertTrue(ForumURL.isInsecure(address), address);
    }

    @Test
    void encryptedAndLocalAddressesAreNotInsecure() {
        for (String address : new String[] {
            "https://forum.example.com", "HTTPS://forum.example.com", "wss://forum.example.com", "forum.example.com",
            "http://localhost:4567", "HTTP://LocalHost", "ws://localhost:4567", "localhost:4567", "http://localhost.:4567",
            "http://127.0.0.1", "http://192.168.1.20:4567/forum", "http://10.0.0.5", "http://172.16.0.1", "http://169.254.1.1",
            "http://[::1]:4567", "http://[0:0:0:0:0:0:0:1]", "http://[FD12:3456::1]:4567", "http://[fe80::1%25eth0]",
            "http://[::ffff:192.168.1.1]", "http://user:pass@localhost:4567", "http://nodebb:4567", "http://nodebb.local", "", null
        }) assertFalse(ForumURL.isInsecure(address), address);
    }

    // The host is after the user, so this is a public address.
    @Test
    void aUserIsNotTheHost() {
        assertEquals("https://localhost:4567@example.com/", ForumURL.format("localhost:4567@example.com"));
    }
}
