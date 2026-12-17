package com.dupfilecleaner.core.clean;

import com.dupfilecleaner.core.model.FileEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * COMMAND deseni: seçilen kopyaları çöp kutusuna gönderen komut.
 * Hangi çöp kutusunun kullanılacağını TrashStrategy belirler.
 * Strateji destekliyorsa undo() ile dosyalar eski yerlerine döner.
 */
public class DeleteCommand implements Command {

    private final List<FileEntry> files;
    private final TrashStrategy trash;
    private final DeleteListener listener;

    /** orijinal yol -> çöpteki yol (çöpteki yer bilinmiyorsa null) */
    private final Map<Path, Path> moved = new LinkedHashMap<Path, Path>();
    private final List<String> failures = new ArrayList<String>();
    private long movedBytes;

    public DeleteCommand(List<FileEntry> files, TrashStrategy trash) {
        this(files, trash, DeleteListener.NONE);
    }

    public DeleteCommand(List<FileEntry> files, TrashStrategy trash, DeleteListener listener) {
        this.files = new ArrayList<FileEntry>(files);
        this.trash = trash;
        this.listener = listener;
    }

    @Override
    public String getDescription() {
        return files.size() + " kopya çöp kutusuna gönderildi (" + trash.getDisplayName() + ")";
    }

    @Override
    public void execute() {
        int done = 0;
        for (FileEntry f : files) {
            boolean success = deleteOne(f);
            done++;
            listener.onFileDone(f, success, done, files.size());
        }
    }

    private boolean deleteOne(FileEntry f) {
        Path original = f.toPath();
        try {
            // Güvenlik: tarama ile silme arasında dosya değiştiyse dokunma
            if (!Files.isRegularFile(original) || Files.size(original) != f.getSize()) {
                failures.add(f.getFileName() + ": dosya taramadan sonra değişmiş veya silinmiş");
                return false;
            }
            Path trashed = trash.moveToTrash(original);
            moved.put(original, trashed);
            movedBytes += f.getSize();
            return true;
        } catch (IOException e) {
            failures.add(f.getFileName() + ": " + e.getMessage());
        } catch (RuntimeException e) {
            failures.add(f.getFileName() + ": " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean canUndo() {
        return trash.supportsUndo() && !moved.isEmpty();
    }

    @Override
    public void undo() {
        if (!trash.supportsUndo()) {
            throw new UnsupportedOperationException(trash.getDisplayName() + " uygulama içinden geri alınamaz");
        }
        for (Map.Entry<Path, Path> e : moved.entrySet()) {
            try {
                if (e.getValue() != null) trash.restore(e.getValue(), e.getKey());
            } catch (IOException ex) {
                failures.add("Geri alınamadı: " + e.getKey() + " (" + ex.getMessage() + ")");
            }
        }
        moved.clear();
        movedBytes = 0;
    }

    /** Çöpe gönderilen dosyaların orijinal yolları. */
    public List<String> getMovedOriginalPaths() {
        List<String> result = new ArrayList<String>();
        for (Path p : moved.keySet()) result.add(p.toString());
        return result;
    }

    public long getMovedBytes() {
        return movedBytes;
    }

    public List<String> getFailures() {
        return failures;
    }
}
