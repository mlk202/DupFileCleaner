package com.dupfilecleaner.server.entity;

import java.util.Locale;

/** Raporun geldiği cihaz türü. */
public enum Platform {
    WINDOWS, MAC, LINUX, ANDROID, OTHER;

    public static Platform parse(String value) {
        if (value == null) return OTHER;
        try {
            // Locale.ROOT: Türkçe sistemlerde "windows".toUpperCase() -> "WİNDOWS" olmasın diye
            return Platform.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
