package com.dupfilecleaner.core.keep;

import com.dupfilecleaner.core.model.FileEntry;

import java.util.List;

/** En eski dosya kalır (genelde "orijinal" olan odur). */
public class KeepOldestStrategy implements KeepStrategy {

    @Override
    public String getDisplayName() {
        return "İlk kaydedilen (önerilen)";
    }

    @Override
    public FileEntry chooseKeep(List<FileEntry> files) {
        FileEntry best = files.get(0);
        for (FileEntry f : files) {
            if (f.getLastModified() < best.getLastModified()) best = f;
        }
        return best;
    }
}
