package com.dupfilecleaner.core.detect;

import com.dupfilecleaner.core.model.FileEntry;

import java.util.List;

/** Zincirin adımları arasında taşınan "kopya olabilir" dosya grubu. */
public class CandidateGroup {

    private final String key;
    private final List<FileEntry> files;

    public CandidateGroup(String key, List<FileEntry> files) {
        this.key = key;
        this.files = files;
    }

    public String getKey() {
        return key;
    }

    public List<FileEntry> getFiles() {
        return files;
    }
}
