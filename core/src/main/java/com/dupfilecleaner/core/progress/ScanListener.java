package com.dupfilecleaner.core.progress;

/**
 * OBSERVER deseni.
 * Tarama motoru ilerlemeyi bu arayüz üzerinden bildirir. Masaüstü uygulaması
 * ilerleme çubuğunu, Android uygulaması kendi ekranını bu bildirimlerle günceller.
 * Böylece core modülü hiçbir arayüz (JavaFX/Android) kodunu bilmek zorunda kalmaz.
 */
public interface ScanListener {

    /** Yeni bir aşamaya geçildi (dosya toplama, boyut karşılaştırma, hash...). */
    void onPhaseChanged(ScanPhase phase);

    /**
     * Aşama içindeki ilerleme.
     * @param done  biten iş sayısı
     * @param total toplam iş sayısı (bilinmiyorsa -1)
     */
    void onProgress(long done, long total);

    /** Hiçbir şey yapmayan dinleyici (testlerde ve dinleyici gerekmediğinde). */
    ScanListener NONE = new ScanListener() {
        @Override
        public void onPhaseChanged(ScanPhase phase) {
        }

        @Override
        public void onProgress(long done, long total) {
        }
    };
}
