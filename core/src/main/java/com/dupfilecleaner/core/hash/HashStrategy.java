package com.dupfilecleaner.core.hash;

import java.io.IOException;
import java.nio.file.Path;

/**
 * STRATEGY deseni.
 * Dosya içeriğinden "parmak izi" (hash) çıkarma yöntemi. Hangi algoritmanın
 * kullanılacağı çalışma anında seçilir; kopya bulma kodu algoritmayı bilmez.
 * Yeni bir algoritma eklemek için sadece bu arayüzü uygulayan yeni bir sınıf yazılır.
 */
public interface HashStrategy {

    /** Kullanıcıya gösterilecek ad (ör. "SHA-256"). */
    String getName();

    /**
     * Dosyanın hash'ini hesaplar.
     * @param maxBytes en fazla kaç byte okunacağı; tüm dosya için -1
     * @return hash değeri (hex metin)
     */
    String hash(Path file, long maxBytes) throws IOException;
}
