package com.dupfilecleaner.desktop.util;

import com.dupfilecleaner.core.clean.TrashStrategy;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;

/**
 * İşletim sisteminin çöp kutusu: Windows'ta Geri Dönüşüm Kutusu, Mac'te Çöp Sepeti.
 *
 * Bu sınıf core'da değil masaüstü modülünde, çünkü java.awt.Desktop Android'de yok.
 * Core'daki TrashStrategy arayüzünü uyguladığı için core kodunda HİÇBİR değişiklik
 * yapmadan yeni bir silme yöntemi eklemiş olduk (Open/Closed prensibi).
 *
 * Kısıt: Java, Geri Dönüşüm Kutusu'ndaki dosyayı programdan geri getiremez.
 * Kullanıcı yanlışlıkla sildiği dosyayı Geri Dönüşüm Kutusu'nu açıp "Geri yükle" ile getirir.
 */
public class RecycleBinTrash implements TrashStrategy {

    /** Bu bilgisayarda sistem çöp kutusu Java'dan kullanılabiliyor mu? */
    public static boolean isAvailable() {
        try {
            return Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH);
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public String getDisplayName() {
        return "Geri Dönüşüm Kutusu";
    }

    @Override
    public Path moveToTrash(Path file) throws IOException {
        boolean ok = Desktop.getDesktop().moveToTrash(file.toFile());
        if (!ok) {
            throw new IOException("Geri Dönüşüm Kutusu'na gönderilemedi");
        }
        return null; // çöpteki yeri bilinmiyor
    }

    @Override
    public boolean supportsUndo() {
        return false;
    }

    @Override
    public void restore(Path trashed, Path original) {
        throw new UnsupportedOperationException("Geri Dönüşüm Kutusu'ndan geri yükleme Windows üzerinden yapılır");
    }

    @Override
    public boolean supportsEmpty() {
        return false; // kullanıcı Windows'tan boşaltır
    }

    @Override
    public long sizeBytes() {
        return 0;
    }

    @Override
    public long empty() {
        return 0;
    }
}
