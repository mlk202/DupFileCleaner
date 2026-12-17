package com.dupfilecleaner.core.model;

import java.util.Collections;
import java.util.List;

/** Bir taramanın sonucu: bulunan kopya grupları ve özet bilgiler. */
public class ScanResult {

    private final List<DuplicateGroup> groups;
    private final int scannedFileCount;
    private final long durationMs;
    private final boolean cancelled;

    public ScanResult(List<DuplicateGroup> groups, int scannedFileCount, long durationMs, boolean cancelled) {
        this.groups = groups;
        this.scannedFileCount = scannedFileCount;
        this.durationMs = durationMs;
        this.cancelled = cancelled;
    }

    public List<DuplicateGroup> getGroups() {
        return Collections.unmodifiableList(groups);
    }

    public int getScannedFileCount() {
        return scannedFileCount;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public int getDuplicateFileCount() {
        int count = 0;
        for (DuplicateGroup g : groups) {
            count += g.getFiles().size() - 1;
        }
        return count;
    }

    public long getWastedBytes() {
        long total = 0;
        for (DuplicateGroup g : groups) {
            total += g.getWastedBytes();
        }
        return total;
    }
}
