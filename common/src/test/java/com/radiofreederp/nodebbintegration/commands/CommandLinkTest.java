package com.radiofreederp.nodebbintegration.commands;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandLinkTest {

    @Test
    void anOlderForumSendsNoLinkedUsers() {
        assertEquals(List.of(), CommandLink.linkedUsers(new JSONObject("{\"key\":\"abc\"}")));
    }

    @Test
    void readsTheLinkedUsersNames() {
        JSONObject result = new JSONObject("{\"key\":\"abc\",\"linked\":[\"yariplus\",\"\",\"alice\"],\"linkAnother\":false}");
        assertEquals(List.of("yariplus", "alice"), CommandLink.linkedUsers(result));
    }

    @Test
    void aPlayerLinkedToNoOneHasAnEmptyList() {
        assertEquals(List.of(), CommandLink.linkedUsers(new JSONObject("{\"key\":\"abc\",\"linked\":[]}")));
    }
}
