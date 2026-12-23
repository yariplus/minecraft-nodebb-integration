package com.radiofreederp.nodebbintegration.utils;

/** The forum API key as it may be shown: anyone who has all of it can act as this server. */
public final class ApiKey {
    private ApiKey() {}

    private static final int SHOWN = 4;

    /** Stars and the last few characters, to tell keys apart. A short key is all stars. */
    public static String mask(String key) {
        if (key == null || key.isEmpty()) return "";
        // At most a quarter of the key.
        return key.length() < SHOWN * 4 ? "****" : "****" + key.substring(key.length() - SHOWN);
    }
}
