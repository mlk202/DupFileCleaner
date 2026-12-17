package com.dupfilecleaner.core.hash;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * FACTORY deseni.
 * Kullanıcının seçtiği isme göre doğru HashStrategy nesnesini üretir.
 * Arayüz kodu "new Sha256HashStrategy()" yazmaz, sadece ismi verir.
 */
public final class HashStrategyFactory {

    public static final String SHA256 = "SHA-256";
    public static final String MD5 = "MD5";

    private HashStrategyFactory() {
    }

    public static List<String> availableNames() {
        return Arrays.asList(SHA256, MD5);
    }

    public static HashStrategy create(String name) {
        if (name == null) return new Sha256HashStrategy();
        String n = name.toUpperCase(Locale.ROOT).replace("-", "");
        if (n.equals("MD5")) return new Md5HashStrategy();
        if (n.equals("SHA256")) return new Sha256HashStrategy();
        throw new IllegalArgumentException("Bilinmeyen hash algoritması: " + name);
    }
}
