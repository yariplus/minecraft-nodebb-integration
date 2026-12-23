package com.radiofreederp.nodebbintegration.utils;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class WebChatTest {

    private static String message(String text) {
        WebChat chat = WebChat.parse(new JSONObject().put("name", "alice").put("message", text));
        assertNotNull(chat);
        assertEquals("alice", chat.name);
        return chat.message;
    }

    @Test
    void keepsPlainTextAsItIs() {
        String text = " Hi & bye, &cred <red>tag</red> {\"text\":\"x\"} %s https://example.com é 日本 \uD83D\uDE00 ";
        assertEquals(text, message(text));
    }

    @Test
    void removesFormatCodes() {
        assertEquals("red bold reset", message("§cred §Lbold §rreset"));
        assertEquals("hex", message("§x§f§f§0§0§0§0hex"));
        assertEquals("a  5 z", message("a § 5 §z"));
        assertEquals("end", message("end§"));
    }

    @Test
    void removingACodeLeavesNoOther() {
        assertEquals("a", message("§§aa"));
        assertEquals("cred", message("§§§ccred"));
        assertEquals(" cx", message("§\ncx"));
    }

    @Test
    void controlCharactersBecomeSpaces() {
        assertEquals("one  two three four five", message("one\r\ntwo\tthree\u0085four\u2028five"));
        assertEquals("a b c", message("a\u0000b\u007Fc"));
    }

    @Test
    void cleansTheName() {
        WebChat chat = WebChat.parse(new JSONObject().put("name", "§4Admin\n").put("message", "hi"));
        assertNotNull(chat);
        assertEquals("Admin ", chat.name);
    }

    @Test
    void refusesWhatHasNothingToShow() {
        assertNull(WebChat.parse());
        assertNull(WebChat.parse((Object[]) null));
        assertNull(WebChat.parse((Object) null));
        assertNull(WebChat.parse("text"));
        assertNull(WebChat.parse(new JSONObject()));
        assertNull(WebChat.parse(new JSONObject().put("name", "alice")));
        assertNull(WebChat.parse(new JSONObject().put("message", "hi")));
        assertNull(WebChat.parse(new JSONObject().put("name", "alice").put("message", "§c\n")));
    }
}
