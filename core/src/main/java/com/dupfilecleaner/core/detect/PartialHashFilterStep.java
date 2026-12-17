package com.dupfilecleaner.core.detect;

import com.dupfilecleaner.core.hash.HashStrategy;
import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.progress.ScanPhase;

import java.io.IOException;

/** 2. adım: dosyaların sadece ilk 64 KB'ını okuyup karşılaştırır. */
public class PartialHashFilterStep extends DuplicateFilterStep {

    public static final long PARTIAL_BYTES = 64 * 1024;

    private final HashStrategy hashStrategy;

    public PartialHashFilterStep(HashStrategy hashStrategy) {
        this.hashStrategy = hashStrategy;
    }

    @Override
    protected ScanPhase phase() {
        return ScanPhase.PARTIAL_HASH;
    }

    @Override
    protected String keyOf(FileEntry file) throws IOException {
        return hashStrategy.hash(file.toPath(), PARTIAL_BYTES);
    }
}
