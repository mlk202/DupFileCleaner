package com.dupfilecleaner.core.model;

import java.nio.file.Path;

/**
 * Taranan tek bir dosyayı temsil eder.
 * Sadece bilgi tutar (yol, boyut, değiştirilme zamanı); iş mantığı içermez.
 *
 * Not: Yol metin olarak değil Path nesnesi olarak saklanır. Metne çevirip geri
 * okumak, bazı sistemlerde özel karakterli dosya adlarında hataya yol açabiliyor.
 */
public class FileEntry {

    private final Path path;
    private final String pathText;
    private final long size;
    private final long lastModified;

    public FileEntry(Path path, long size, long lastModified) {
        this.path = path;
        this.pathText = path.toString();
        this.size = size;
        this.lastModified = lastModified;
    }

    /** Dosyanın tam yolu (metin olarak). */
    public String getPath() {
        return pathText;
    }

    public Path toPath() {
        return path;
    }

    public String getFileName() {
        Path name = path.getFileName();
        return name == null ? pathText : name.toString();
    }

    public long getSize() {
        return size;
    }

    public long getLastModified() {
        return lastModified;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FileEntry)) return false;
        return path.equals(((FileEntry) o).path);
    }

    @Override
    public int hashCode() {
        return path.hashCode();
    }

    @Override
    public String toString() {
        return pathText;
    }
}
