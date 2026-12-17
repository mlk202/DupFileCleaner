package com.dupfilecleaner.server.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.Instant;

/**
 * Bir cihazdan gelen temizlik raporu.
 * Gizlilik: dosya adları/içerikleri tutulmaz, sadece sayılar.
 */
@Entity
public class ScanReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 80)
    private String deviceName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Platform platform;

    private int scannedFiles;
    private int duplicateGroups;
    private int duplicateFiles;
    private int deletedFiles;
    private long freedBytes;
    private long durationMs;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected ScanReport() {
    }

    public ScanReport(User user, String deviceName, Platform platform, int scannedFiles, int duplicateGroups,
                      int duplicateFiles, int deletedFiles, long freedBytes, long durationMs) {
        this.user = user;
        this.deviceName = deviceName;
        this.platform = platform;
        this.scannedFiles = scannedFiles;
        this.duplicateGroups = duplicateGroups;
        this.duplicateFiles = duplicateFiles;
        this.deletedFiles = deletedFiles;
        this.freedBytes = freedBytes;
        this.durationMs = durationMs;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getDeviceName() { return deviceName; }
    public Platform getPlatform() { return platform; }
    public int getScannedFiles() { return scannedFiles; }
    public int getDuplicateGroups() { return duplicateGroups; }
    public int getDuplicateFiles() { return duplicateFiles; }
    public int getDeletedFiles() { return deletedFiles; }
    public long getFreedBytes() { return freedBytes; }
    public long getDurationMs() { return durationMs; }
    public Instant getCreatedAt() { return createdAt; }
}
