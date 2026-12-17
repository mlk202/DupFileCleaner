package com.dupfilecleaner.core.clean;

import com.dupfilecleaner.core.model.FileEntry;

/**
 * OBSERVER deseni (silme için).
 * Silme işlemi her dosyadan sonra bu arayüz üzerinden haber verir;
 * arayüz ilerleme çubuğunu ve tablodaki satırı anında günceller.
 */
public interface DeleteListener {

    /**
     * Bir dosyanın işi bitti.
     * @param file    işlenen dosya
     * @param success çöp kutusuna gönderildiyse true; gönderilemediyse false
     * @param done    şu ana kadar işlenen dosya sayısı
     * @param total   toplam dosya sayısı
     */
    void onFileDone(FileEntry file, boolean success, int done, int total);

    /** Hiçbir şey yapmayan dinleyici. */
    DeleteListener NONE = new DeleteListener() {
        @Override
        public void onFileDone(FileEntry file, boolean success, int done, int total) {
        }
    };
}
