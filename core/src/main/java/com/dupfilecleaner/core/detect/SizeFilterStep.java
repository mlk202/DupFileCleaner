package com.dupfilecleaner.core.detect;

import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.progress.ScanPhase;

/** 1. adım: dosyaları boyutlarına göre gruplar. Diske hiç dokunmaz, çok hızlıdır. */
public class SizeFilterStep extends DuplicateFilterStep {

    @Override
    protected ScanPhase phase() {
        return ScanPhase.SIZE_FILTER;
    }

    @Override
    protected String keyOf(FileEntry file) {
        return String.valueOf(file.getSize());
    }
}
