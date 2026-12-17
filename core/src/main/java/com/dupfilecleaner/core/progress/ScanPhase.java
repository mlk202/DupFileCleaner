package com.dupfilecleaner.core.progress;

/** Taramanın aşamaları. */
public enum ScanPhase {
    COLLECTING("Dosyalar listeleniyor"),
    SIZE_FILTER("Boyutlar karşılaştırılıyor"),
    PARTIAL_HASH("Dosya başlangıçları karşılaştırılıyor"),
    FULL_HASH("Tam içerik karşılaştırılıyor"),
    DONE("Tamamlandı");

    private final String label;

    ScanPhase(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
