package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Masaüstü/Android uygulamasının gönderdiği rapor. */
public record ReportRequest(
        @NotBlank(message = "Cihaz adı boş olamaz")
        @Size(max = 80, message = "Cihaz adı en fazla 80 karakter olabilir")
        String deviceName,
        String platform,
        @PositiveOrZero int scannedFiles,
        @PositiveOrZero int duplicateGroups,
        @PositiveOrZero int duplicateFiles,
        @PositiveOrZero int deletedFiles,
        @PositiveOrZero long freedBytes,
        @PositiveOrZero long durationMs
) {
}
