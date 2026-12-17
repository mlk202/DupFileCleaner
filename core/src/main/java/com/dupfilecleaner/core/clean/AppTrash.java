package com.dupfilecleaner.core.clean;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Uygulamanın kendi çöp kutusu.
 * Android'de Windows'taki gibi genel bir çöp kutusu olmadığı için kullanılır.
 * Silinen dosyalar uygulamanın klasörüne taşınır; "Geri al" ile yerine döner,
 * "Çöp kutusunu boşalt" ile kalıcı olarak silinir ve diskte yer açılır.
 */
public class AppTrash implements TrashStrategy {

    private final Path dir;
    private final AtomicLong counter = new AtomicLong();

    public AppTrash(Path dir) {
        this.dir = dir;
    }

    @Override
    public String getDisplayName() {
        return "Uygulama çöp kutusu";
    }

    @Override
    public Path moveToTrash(Path file) throws IOException {
        Files.createDirectories(dir);
        // Aynı isimli dosyalar çakışmasın diye başına zaman + sıra numarası eklenir
        String name = System.currentTimeMillis() + "_" + counter.incrementAndGet() + "_" + file.getFileName();
        Path target = dir.resolve(name);
        Files.move(file, target);
        return target;
    }

    @Override
    public boolean supportsUndo() {
        return true;
    }

    @Override
    public void restore(Path trashed, Path original) throws IOException {
        if (Files.exists(original)) {
            throw new IOException("Hedefte aynı isimde dosya var: " + original);
        }
        Path parent = original.getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.move(trashed, original);
    }

    @Override
    public boolean supportsEmpty() {
        return true;
    }

    @Override
    public long sizeBytes() {
        long total = 0;
        if (!Files.isDirectory(dir)) return 0;
        try {
            DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
            try {
                for (Path p : stream) {
                    if (Files.isRegularFile(p)) total += Files.size(p);
                }
            } finally {
                stream.close();
            }
        } catch (IOException e) {
            // okunamadıysa bilinen kadarını döndür
        }
        return total;
    }

    @Override
    public long empty() throws IOException {
        long freed = 0;
        if (!Files.isDirectory(dir)) return 0;
        DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
        try {
            for (Path p : stream) {
                if (Files.isRegularFile(p)) {
                    long size = Files.size(p);
                    Files.delete(p);
                    freed += size;
                }
            }
        } finally {
            stream.close();
        }
        return freed;
    }
}
