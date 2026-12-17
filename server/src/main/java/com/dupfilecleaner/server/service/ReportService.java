package com.dupfilecleaner.server.service;

import com.dupfilecleaner.server.dto.ReportRequest;
import com.dupfilecleaner.server.dto.ReportResponse;
import com.dupfilecleaner.server.dto.StatsResponse;
import com.dupfilecleaner.server.dto.StatsResponse.DeviceStats;
import com.dupfilecleaner.server.entity.Platform;
import com.dupfilecleaner.server.entity.ScanReport;
import com.dupfilecleaner.server.entity.User;
import com.dupfilecleaner.server.repository.ScanReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Rapor kaydetme, listeleme ve istatistik hesaplama. */
@Service
public class ReportService {

    private final ScanReportRepository reports;

    public ReportService(ScanReportRepository reports) {
        this.reports = reports;
    }

    @Transactional
    public ReportResponse save(User user, ReportRequest r) {
        ScanReport saved = reports.save(new ScanReport(user, r.deviceName().trim(), Platform.parse(r.platform()),
                r.scannedFiles(), r.duplicateGroups(), r.duplicateFiles(),
                r.deletedFiles(), r.freedBytes(), r.durationMs()));
        return ReportResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> list(User user) {
        return reports.findByUserOrderByCreatedAtDesc(user).stream()
                .map(ReportResponse::from)
                .toList();
    }

    /** Kullanıcının tüm raporlarından toplamları ve cihaz bazında özetleri hesaplar. */
    @Transactional(readOnly = true)
    public StatsResponse stats(User user) {
        List<ScanReport> all = reports.findByUserOrderByCreatedAtDesc(user);

        int totalDeleted = 0;
        long totalFreed = 0;
        // Aynı cihaz adı + platform = aynı cihaz. Liste yeniden eskiye sıralı geldiği için
        // her cihazın ilk görülen raporu en son taramasıdır.
        Map<String, DeviceStats> devices = new LinkedHashMap<>();

        for (ScanReport r : all) {
            totalDeleted += r.getDeletedFiles();
            totalFreed += r.getFreedBytes();

            String key = r.getDeviceName() + "|" + r.getPlatform();
            DeviceStats old = devices.get(key);
            if (old == null) {
                devices.put(key, new DeviceStats(r.getDeviceName(), r.getPlatform().name(), 1,
                        r.getDeletedFiles(), r.getFreedBytes(), r.getCreatedAt()));
            } else {
                devices.put(key, new DeviceStats(old.deviceName(), old.platform(), old.scans() + 1,
                        old.deletedFiles() + r.getDeletedFiles(), old.freedBytes() + r.getFreedBytes(),
                        old.lastScan()));
            }
        }

        List<DeviceStats> deviceList = new ArrayList<>(devices.values());
        deviceList.sort(Comparator.comparingLong(DeviceStats::freedBytes).reversed());
        return new StatsResponse(all.size(), totalDeleted, totalFreed, deviceList);
    }
}
