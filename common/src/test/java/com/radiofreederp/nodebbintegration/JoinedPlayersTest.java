package com.radiofreederp.nodebbintegration;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JoinedPlayersTest {

    private final JoinedPlayers joined = new JoinedPlayers();

    private void status(String... players) {
        joined.statusStarted();
        joined.statusSent(Set.of(players));
    }

    @Test
    void onlyAReportedPlayerQuits() {
        joined.join("bob");
        assertTrue(joined.quit("bob"));
        assertFalse(joined.quit("bob"));
        assertFalse(joined.quit("ghost"));
    }

    @Test
    void aStatusReplacesThePlayers() {
        joined.join("bob");
        joined.join("ghost"); // Vanishes before the next status.
        status("bob", "alice"); // Alice was online before the plugin was reloaded.

        assertFalse(joined.quit("ghost"));
        assertTrue(joined.quit("alice"));
        assertTrue(joined.quit("bob"));
    }

    @Test
    void aPlayerWhoJoinsWhileAStatusIsBuiltStillQuits() {
        joined.statusStarted();
        joined.join("bob");
        joined.statusSent(Set.of());

        assertTrue(joined.quit("bob"));
    }

    @Test
    void aPlayerWhoQuitsWhileAStatusIsBuiltIsNotBroughtBack() {
        joined.join("bob");
        joined.statusStarted();
        assertTrue(joined.quit("bob"));
        joined.statusSent(Set.of("bob"));

        assertFalse(joined.quit("bob"));
    }

    @Test
    void anEarlierJoinIsForgottenByALaterStatus() {
        joined.statusStarted();
        joined.join("ghost");
        joined.statusSent(Set.of());
        status();

        assertFalse(joined.quit("ghost"));
    }

    @Test
    void aPlayerWhoVanishesQuitsOnceAndJoinsWhenTheyReturn() {
        joined.join("ghost");
        assertFalse(joined.show("ghost"));
        assertTrue(joined.hide("ghost"));
        assertFalse(joined.hide("ghost"));
        status("bob");
        assertFalse(joined.hide("ghost"));

        assertTrue(joined.show("ghost"));
        assertFalse(joined.show("ghost"));
        assertTrue(joined.quit("ghost"));
    }

    @Test
    void aPlayerWhoJoinedVanishedOnlyJoinsWhenTheyShowThemselves() {
        assertFalse(joined.hide("ghost"));
        assertFalse(joined.quit("ghost"));

        assertFalse(joined.hide("ghost"));
        assertTrue(joined.show("ghost"));
    }

    @Test
    void aReturnThatAStatusAlreadyToldIsNotToldAgain() {
        joined.hide("ghost");
        status("ghost");
        assertFalse(joined.show("ghost"));
        assertTrue(joined.hide("ghost"));
    }

    @Test
    void aPlayerOnlineBeforeAReloadIsLeftToTheStatus() {
        assertFalse(joined.show("bob"));
    }

    @Test
    void aStatusThatListsAPlayerWhoJustVanishedIsPutRight() {
        joined.join("ghost");
        joined.statusStarted();
        assertTrue(joined.hide("ghost"));
        joined.statusSent(Set.of("ghost"));

        assertTrue(joined.hide("ghost"));
        assertFalse(joined.hide("ghost"));
    }

    @Test
    void takingThePlayersForgetsThem() {
        joined.join("bob");
        joined.join("");
        assertEquals(List.of("bob"), joined.take());
        assertEquals(List.of(), joined.take());
    }
}
