package com.radiofreederp.nodebbintegration.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
}
