package com.radiofreederp.nodebbintegration.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiKeyTest {

    @Test
    void showsOnlyTheEnd() {
        assertEquals("****cdef", ApiKey.mask("01234567-89ab-4cde-8f01-23456789cdef"));
        assertEquals("****cdef", ApiKey.mask("0123456789abcdef"));
    }

    @Test
    void shortKeysAreAllStars() {
        assertEquals("****", ApiKey.mask("0123456789abcde"));
        assertEquals("****", ApiKey.mask("a"));
        assertEquals("", ApiKey.mask(""));
        assertEquals("", ApiKey.mask(null));
    }
}
