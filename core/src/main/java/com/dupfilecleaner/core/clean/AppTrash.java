package com.dupfilecleaner.core.clean;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Uygulamanın kendi çöp kutusu.
 * Android'de Windows'taki gibi genel bir çöp kutusu olmadığı için kullanılır.
 * Silinen dosyalar uygulamanın klasörüne taşınır; "Geri al" ile yerine döner,
 * "Çöp kutusunu boşalt" ile kalıcı olarak silinir ve diskte yer açılır.
 *
 * Her dosyanın eski yeri, çöp kutusundaki ".meta" klasöründe küçük bir metin dosyasında
 * saklanır. Böylece uygulama kapatılıp açılsa bile çöp kutusu ekranından dosyalar
 * tek tek eski yerlerine geri yüklenebilir.
 */
public class AppTrash implements TrashStrategy {

    private static final String META_DIR = ".meta";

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
        try {
            Path meta = dir.resolve(META_DIR);
            Files.createDirectories(meta);
            Files.write(meta.resolve(name), file.toAbsolutePath().toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // Eski yer kaydedilemese de dosya çöpte; "Geri al" yine çalışır (yer bellekte tutuluyor)
        }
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
        Files.deleteIfExists(metaFile(trashed));
    }

    @Override
    public boolean supportsEmpty() {
        return true;
    }

    @Override
    public long sizeBytes() {
        long total = 0;
        for (Path p : trashedFiles()) {
            try {
                total += Files.size(p);
            } catch (IOException e) {
                // okunamadıysa bilinen kadarını döndür
            }
        }
        return total;
    }

    @Override
    public long empty() throws IOException {
        long freed = 0;
        for (Path p : trashedFiles()) {
            long size = Files.size(p);
            Files.delete(p);
            Files.deleteIfExists(metaFile(p));
            freed += size;
        }
        return freed;
    }

    /** Çöp kutusundaki dosyalar, en son silinen en üstte. */
    public List<TrashItem> list() {
        List<TrashItem> items = new ArrayList<TrashItem>();
        for (Path p : trashedFiles()) {
            long size = 0;
            try {
                size = Files.size(p);
            } catch (IOException e) {
                // boyutu okunamazsa 0 gösterilir
            }
            items.add(new TrashItem(p, readOriginal(p), size, deletedAt(p)));
        }
        Collections.sort(items, new Comparator<TrashItem>() {
            @Override
            public int compare(TrashItem a, TrashItem b) {
                return Long.compare(b.getDeletedAt(), a.getDeletedAt());
            }
        });
        return items;
    }

    /** Bir dosyayı eski yerine geri yükler. Eski yeri bilinmiyorsa ya da orada aynı adlı dosya varsa hata verir. */
    public void restore(TrashItem item) throws IOException {
        if (!item.canRestore()) {
            throw new IOException("Dosyanın eski yeri bilinmiyor");
        }
        restore(item.getTrashedPath(), item.getOriginalPath());
    }

    /** Bir dosyayı çöp kutusundan kalıcı olarak siler; açılan alanı döndürür. */
    public long delete(TrashItem item) throws IOException {
        Path p = item.getTrashedPath();
        long size = Files.exists(p) ? Files.size(p) : 0;
        Files.deleteIfExists(p);
        Files.deleteIfExists(metaFile(p));
        return size;
    }

    private List<Path> trashedFiles() {
        List<Path> files = new ArrayList<Path>();
        if (!Files.isDirectory(dir)) return files;
        try {
            DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
            try {
                for (Path p : stream) {
                    if (Files.isRegularFile(p)) files.add(p);
                }
            } finally {
                stream.close();
            }
        } catch (IOException e) {
            // okunamadıysa bulunabilenler döner
        }
        return files;
    }

    private Path metaFile(Path trashed) {
        return dir.resolve(META_DIR).resolve(trashed.getFileName().toString());
    }

    private Path readOriginal(Path trashed) {
        Path meta = metaFile(trashed);
        if (!Files.isRegularFile(meta)) return null;
        try {
            String text = new String(Files.readAllBytes(meta), StandardCharsets.UTF_8).trim();
            return text.isEmpty() ? null : Paths.get(text);
        } catch (Exception e) {
            return null;
        }
    }

    /** Çöpteki adın başındaki zamanı okur (<zaman>_<sıra>_<ad>); okunamazsa dosyanın tarihini kullanır. */
    private static long deletedAt(Path trashed) {
        String name = trashed.getFileName().toString();
        int underscore = name.indexOf('_');
        if (underscore > 0) {
            try {
                return Long.parseLong(name.substring(0, underscore));
            } catch (NumberFormatException e) {
                // aşağıda dosya tarihine bakılır
            }
        }
        try {
            return Files.getLastModifiedTime(trashed).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }
}
