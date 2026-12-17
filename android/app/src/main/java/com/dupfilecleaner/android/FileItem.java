package com.dupfilecleaner.android;

import com.dupfilecleaner.core.model.FileEntry;

/** Listedeki bir satır: dosya + seçili mi + durumu. */
public class FileItem {

    final FileEntry entry;
    final int groupNo;
    final int groupSize;
    final boolean keep;
    boolean checked;
    boolean trashed;

    FileItem(FileEntry entry, int groupNo, int groupSize, boolean keep) {
        this.entry = entry;
        this.groupNo = groupNo;
        this.groupSize = groupSize;
        this.keep = keep;
        this.checked = !keep;
    }
}
