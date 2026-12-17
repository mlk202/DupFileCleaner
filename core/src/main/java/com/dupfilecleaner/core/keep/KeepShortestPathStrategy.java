package com.dupfilecleaner.core.keep;

import com.dupfilecleaner.core.model.FileEntry;

import java.util.List;

/**
 * Yolu en kısa olan dosya kalır.
 * Ör. "Belgeler/rapor.pdf" kalır, "Belgeler/yedek/eski/rapor (1).pdf" silinir.
 */
public class KeepShortestPathStrategy implements KeepStrategy {

    @Override
    public String getDisplayName() {
        return "En kısa yoldaki dosya kalsın";
    }

    @Override
    public FileEntry chooseKeep(List<FileEntry> files) {
        FileEntry best = files.get(0);
        for (FileEntry f : files) {
            int len = f.getPath().length();
            int bestLen = best.getPath().length();
            if (len < bestLen || (len == bestLen && f.getPath().compareTo(best.getPath()) < 0)) {
                best = f;
            }
        }
        return best;
    }
}
