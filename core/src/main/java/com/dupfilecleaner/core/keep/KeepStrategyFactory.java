package com.dupfilecleaner.core.keep;

import java.util.Arrays;
import java.util.List;

/**
 * FACTORY deseni.
 * Tutma stratejilerini tek bir yerden üretir. Arayüzler buradaki listeyi
 * gösterir; yeni bir strateji eklendiğinde arayüz kodu değişmez.
 */
public final class KeepStrategyFactory {

    public static final String OLDEST = "OLDEST";
    public static final String NEWEST = "NEWEST";
    public static final String SHORTEST_PATH = "SHORTEST_PATH";

    private KeepStrategyFactory() {
    }

    public static List<String> availableIds() {
        return Arrays.asList(OLDEST, SHORTEST_PATH, NEWEST);
    }

    public static KeepStrategy create(String id) {
        if (NEWEST.equals(id)) return new KeepNewestStrategy();
        if (SHORTEST_PATH.equals(id)) return new KeepShortestPathStrategy();
        if (OLDEST.equals(id) || id == null) return new KeepOldestStrategy();
        throw new IllegalArgumentException("Bilinmeyen strateji: " + id);
    }
}
