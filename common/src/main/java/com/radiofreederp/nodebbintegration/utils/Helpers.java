package com.radiofreederp.nodebbintegration.utils;

import java.util.HashMap;
import java.util.Map;

public class Helpers {

    public static String replaceMap (String message, HashMap<String, String> vars) {
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            message = message.replace(entry.getKey(), entry.getValue());
        }
        return message;
    }
}
