package com.dupfilecleaner.core.clean;

import java.io.IOException;
import java.nio.file.Path;

/**
 * STRATEGY deseni: "Silinen dosya nereye gidecek?"
 *
 * Her platformun çöp kutusu farklı:
 *   - Masaüstü: Windows Geri Dönüşüm Kutusu  (desktop modülündeki RecycleBinTrash)
 *   - Android : uygulamanın kendi çöp kutusu (core'daki AppTrash)
 *
 * Silme komutu sadece bu arayüzü bilir; hangi çöp kutusunun kullanıldığını bilmez.
 * Yeni bir silme yöntemi eklemek için core'u değiştirmeye gerek yoktur
 * (Open/Closed prensibi: genişlemeye açık, değişikliğe kapalı).
 */
public interface TrashStrategy {

    /** Kullanıcıya gösterilecek ad (ör. "Geri Dönüşüm Kutusu"). */
    String getDisplayName();

    /**
     * Dosyayı çöp kutusuna gönderir.
     * @return dosyanın çöp kutusundaki yeni yeri (geri alma için); bilinmiyorsa null
     */
    Path moveToTrash(Path file) throws IOException;

    /** Bu çöp kutusundan uygulama içinden geri alma yapılabiliyor mu? */
    boolean supportsUndo();

    /** Çöpteki dosyayı eski yerine geri getirir (sadece supportsUndo() true ise). */
    void restore(Path trashed, Path original) throws IOException;

    /** Uygulama bu çöp kutusunu kendisi boşaltabiliyor mu? */
    boolean supportsEmpty();

    /** Çöp kutusundaki dosyaların toplam boyutu (bilinmiyorsa 0). */
    long sizeBytes();

    /** Çöp kutusunu kalıcı olarak boşaltır; açılan alanı döndürür. */
    long empty() throws IOException;
}
