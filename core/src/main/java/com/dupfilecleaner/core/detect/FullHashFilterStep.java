package com.dupfilecleaner.core.detect;

import com.dupfilecleaner.core.hash.HashStrategy;
import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.progress.ScanPhase;

import java.io.IOException;

/** 3. adım: dosyanın tamamının hash'ini alır. Kesin sonuç bu adımdan çıkar. */
public class FullHashFilterStep extends DuplicateFilterStep {

    private final HashStrategy hashStrategy;

    public FullHashFilterStep(HashStrategy hashStrategy) {
        this.hashStrategy = hashStrategy;
    }

    @Override
    protected ScanPhase phase() {
        return ScanPhase.FULL_HASH;
    }

    /**
     * 64 KB'tan küçük dosyaların tamamı önceki adımda zaten okundu;
     * tekrar okumaya gerek yok.
     */
    @Override
    protected boolean canSkip(CandidateGroup group) {
        return group.getFiles().get(0).getSize() <= PartialHashFilterStep.PARTIAL_BYTES;
    }

    @Override
    protected String keyOf(FileEntry file) throws IOException {
        return hashStrategy.hash(file.toPath(), -1);
    }
}
