package com.radiofreederp.nodebbintegration.socketio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepeatedErrorsTest {

    private static final String MAINTENANCE = "[[pages:maintenance.text, NodeBB]]";

    private final RepeatedErrors errors = new RepeatedErrors();

    @Test
    void theSameErrorIsNewOnce() {
        assertTrue(errors.isNew("ping", MAINTENANCE));
        assertFalse(errors.isNew("ping", MAINTENANCE));
        assertFalse(errors.isNew("ping", MAINTENANCE));
    }

    @Test
    void otherEventsAndErrorsAreNew() {
        assertTrue(errors.isNew("ping", MAINTENANCE));
        assertTrue(errors.isNew("status", MAINTENANCE));
        assertTrue(errors.isNew("ping", "Too many requests"));
        assertFalse(errors.isNew("ping", MAINTENANCE));
    }

    @Test
    void anErrorIsNewAgainOnceItsEventSucceeds() {
        errors.isNew("ping", MAINTENANCE);
        errors.isNew("join", MAINTENANCE);

        errors.succeeded("ping");

        assertTrue(errors.isNew("ping", MAINTENANCE));
        assertFalse(errors.isNew("join", MAINTENANCE));
    }
}
