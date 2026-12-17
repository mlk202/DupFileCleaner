package com.dupfilecleaner.server.repository;

import com.dupfilecleaner.server.entity.ScanReport;
import com.dupfilecleaner.server.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScanReportRepository extends JpaRepository<ScanReport, Long> {

    List<ScanReport> findByUserOrderByCreatedAtDesc(User user);
}
