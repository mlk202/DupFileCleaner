package com.dupfilecleaner.desktop.view;

import com.dupfilecleaner.core.model.FileEntry;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** Sonuç tablosundaki bir satır: bir dosya + "silinsin mi" kutusu + durum. */
public class FileRow {

    private final FileEntry entry;
    private final int groupNo;
    private final boolean keep;
    private final BooleanProperty delete = new SimpleBooleanProperty();
    private final StringProperty status = new SimpleStringProperty();
    private boolean trashed;

    public FileRow(FileEntry entry, int groupNo, boolean keep) {
        this.entry = entry;
        this.groupNo = groupNo;
        this.keep = keep;
        this.delete.set(!keep);
        this.status.set(keep ? "Kalacak" : "Kopya");
    }

    public FileEntry getEntry() { return entry; }
    public int getGroupNo() { return groupNo; }
    public boolean isKeep() { return keep; }
    public BooleanProperty deleteProperty() { return delete; }
    public StringProperty statusProperty() { return status; }
    public boolean isTrashed() { return trashed; }

    public void markTrashed() {
        trashed = true;
        delete.set(false);
        status.set("Silindi");
    }

    public void markRestored() {
        trashed = false;
        status.set("Geri alındı");
    }
}
