package com.dupfilecleaner.core.clean;

import java.nio.file.Path;

/** Uygulama çöp kutusundaki bir dosya: çöpteki yeri, eski yeri, boyutu ve silinme zamanı. */
public class TrashItem {

    private final Path trashedPath;
    private final Path originalPath;
    private final long size;
    private final long deletedAt;

    public TrashItem(Path trashedPath, Path originalPath, long size, long deletedAt) {
        this.trashedPath = trashedPath;
        this.originalPath = originalPath;
        this.size = size;
        this.deletedAt = deletedAt;
    }

    /** Dosyanın çöp kutusundaki yeri. */
    public Path getTrashedPath() {
        return trashedPath;
    }

    /** Dosyanın silinmeden önceki yeri. Eski sürümlerde silinen dosyalar için bilinmeyebilir (null). */
    public Path getOriginalPath() {
        return originalPath;
    }

    /** Dosyanın kullanıcıya gösterilecek adı (çöpe eklenen zaman/sıra öneki olmadan). */
    public String getFileName() {
        if (originalPath != null && originalPath.getFileName() != null) {
            return originalPath.getFileName().toString();
        }
        String name = trashedPath.getFileName().toString();
        // Çöpteki ad: <zaman>_<sıra>_<asıl ad>
        String[] parts = name.split("_", 3);
        return parts.length == 3 ? parts[2] : name;
    }

    public long getSize() {
        return size;
    }

    /** Silinme zamanı (milisaniye); bilinmiyorsa 0. */
    public long getDeletedAt() {
        return deletedAt;
    }

    /** Eski yerine geri yüklenebilir mi? (Eski yeri biliniyorsa.) */
    public boolean canRestore() {
        return originalPath != null;
    }
}
