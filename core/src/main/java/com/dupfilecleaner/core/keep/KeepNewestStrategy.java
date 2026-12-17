package com.dupfilecleaner.core.keep;

import com.dupfilecleaner.core.model.FileEntry;

import java.util.List;

/** En yeni dosya kalır. */
public class KeepNewestStrategy implements KeepStrategy {

    @Override
    public String getDisplayName() {
        return "En yeni dosya kalsın";
    }

    @Override
    public FileEntry chooseKeep(List<FileEntry> files) {
        FileEntry best = files.get(0);
        for (FileEntry f : files) {
            if (f.getLastModified() > best.getLastModified()) best = f;
        }
        return best;
    }
}
