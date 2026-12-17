package com.dupfilecleaner.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * İçeriği birebir aynı olan dosyalar grubu.
 * Gruptaki bir dosya "tutulacak" (keep), diğerleri "silinebilir" olarak işaretlenir.
 */
public class DuplicateGroup {

    private final String hash;
    private final List<FileEntry> files;
    private FileEntry keep;

    public DuplicateGroup(String hash, List<FileEntry> files) {
        this.hash = hash;
        this.files = new ArrayList<FileEntry>(files);
    }

    public String getHash() {
        return hash;
    }

    public List<FileEntry> getFiles() {
        return Collections.unmodifiableList(files);
    }

    public long getFileSize() {
        return files.isEmpty() ? 0 : files.get(0).getSize();
    }

    public FileEntry getKeep() {
        return keep;
    }

    public void setKeep(FileEntry keep) {
        if (!files.contains(keep)) {
            throw new IllegalArgumentException("Tutulacak dosya grupta yok: " + keep);
        }
        this.keep = keep;
    }

    /** Tutulacak dosya dışındaki tüm kopyalar. */
    public List<FileEntry> getRemovable() {
        List<FileEntry> result = new ArrayList<FileEntry>();
        for (FileEntry f : files) {
            if (!f.equals(keep)) {
                result.add(f);
            }
        }
        return result;
    }

    /** Kopyalar silinirse açılacak alan (byte). */
    public long getWastedBytes() {
        return getFileSize() * (files.size() - 1);
    }
}
