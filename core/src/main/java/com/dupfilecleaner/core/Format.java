package com.dupfilecleaner.core;

import java.util.Locale;

/** Arayüzlerde ortak kullanılan biçimlendirme yardımcıları. */
public final class Format {

    private Format() {
    }

    /** 1536 -> "1.5 KB", 3221225472 -> "3.0 GB" */
    public static String bytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        String[] units = {"KB", "MB", "GB", "TB"};
        double value = bytes;
        int i = -1;
        while (value >= 1024 && i < units.length - 1) {
            value /= 1024;
            i++;
        }
        return String.format(Locale.ROOT, "%.1f %s", value, units[i]);
    }

    /** 1234567 -> "1.234.567" (Türkçe binlik ayracı) */
    public static String count(long n) {
        return String.format(Locale.ROOT, "%,d", n).replace(',', '.');
    }

    /** 83500 -> "1 dk 23 sn" */
    public static String duration(long ms) {
        long sec = ms / 1000;
        if (sec < 60) return sec + " sn";
        return (sec / 60) + " dk " + (sec % 60) + " sn";
    }
}
