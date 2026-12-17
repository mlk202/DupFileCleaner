package com.dupfilecleaner.server.dto;

import java.time.Instant;
import java.util.List;

/** Panelde gösterilen özet istatistikler. */
public record StatsResponse(
        int totalScans,
        int totalDeletedFiles,
        long totalFreedBytes,
        List<DeviceStats> devices
) {
    public record DeviceStats(
            String deviceName,
            String platform,
            int scans,
            int deletedFiles,
            long freedBytes,
            Instant lastScan
    ) {
    }
}
