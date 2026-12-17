package com.dupfilecleaner.core.clean;

import java.util.Collections;
import java.util.List;

/** Temizleme işleminin sonucu. */
public class CleanResult {

    private final List<String> movedPaths;
    private final long movedBytes;
    private final List<String> failures;

    public CleanResult(List<String> movedPaths, long movedBytes, List<String> failures) {
        this.movedPaths = movedPaths;
        this.movedBytes = movedBytes;
        this.failures = failures;
    }

    public int getMovedCount() {
        return movedPaths.size();
    }

    /** Çöp kutusuna gönderilen dosyaların orijinal yolları. */
    public List<String> getMovedPaths() {
        return Collections.unmodifiableList(movedPaths);
    }

    public long getMovedBytes() {
        return movedBytes;
    }

    public List<String> getFailures() {
        return Collections.unmodifiableList(failures);
    }
}
