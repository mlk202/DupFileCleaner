package com.dupfilecleaner.server.dto;

import com.dupfilecleaner.server.entity.ScanReport;

import java.time.Instant;

/**
 * DTO (Data Transfer Object): veritabanı nesnesini (entity) doğrudan dışarı
 * vermek yerine, sadece göstermek istediğimiz alanları taşıyan sade bir nesne.
 */
public record ReportResponse(
        Long id,
        String deviceName,
        String platform,
        int scannedFiles,
        int duplicateGroups,
        int duplicateFiles,
        int deletedFiles,
        long freedBytes,
        long durationMs,
        Instant createdAt
) {
    public static ReportResponse from(ScanReport r) {
        return new ReportResponse(r.getId(), r.getDeviceName(), r.getPlatform().name(),
                r.getScannedFiles(), r.getDuplicateGroups(), r.getDuplicateFiles(),
                r.getDeletedFiles(), r.getFreedBytes(), r.getDurationMs(), r.getCreatedAt());
    }
}
