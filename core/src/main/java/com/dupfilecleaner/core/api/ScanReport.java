package com.dupfilecleaner.core.api;

/**
 * Siteye gönderilen tarama raporu (DTO - Data Transfer Object).
 * Dosya isimleri veya içerikleri GÖNDERİLMEZ; sadece sayılar gider.
 */
public class ScanReport {

    public String deviceName;
    public String platform;       // WINDOWS, MAC, LINUX, ANDROID
    public int scannedFiles;
    public int duplicateGroups;
    public int duplicateFiles;
    public int deletedFiles;
    public long freedBytes;
    public long durationMs;

    public String toJson() {
        return new Json()
                .put("deviceName", deviceName)
                .put("platform", platform)
                .put("scannedFiles", scannedFiles)
                .put("duplicateGroups", duplicateGroups)
                .put("duplicateFiles", duplicateFiles)
                .put("deletedFiles", deletedFiles)
                .put("freedBytes", freedBytes)
                .put("durationMs", durationMs)
                .toString();
    }
}
