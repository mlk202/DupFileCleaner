package com.dupfilecleaner.core.scan;

import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.model.ScanOptions;
import com.dupfilecleaner.core.progress.ScanListener;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.FileVisitor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Seçilen klasörleri alt klasörleriyle birlikte dolaşır ve dosyaların listesini çıkarır.
 * Sistem klasörlerini, gizli dosyaları ve kısayolları (symlink) atlar.
 * Okunamayan klasörlerde hata vermez, atlayıp devam eder.
 */
public class FileScanner {

    private static final int PROGRESS_EVERY = 500;

    private final ScanOptions options;
    private final ScanListener listener;
    private final AtomicBoolean cancelled;

    public FileScanner(ScanOptions options, ScanListener listener, AtomicBoolean cancelled) {
        this.options = options;
        this.listener = listener;
        this.cancelled = cancelled;
    }

    public List<FileEntry> collect() {
        final List<FileEntry> files = new ArrayList<FileEntry>();
        final Set<Path> seen = new HashSet<Path>();

        for (String root : options.getRoots()) {
            if (cancelled.get()) break;
            Path rootPath = Paths.get(root);
            if (!Files.isDirectory(rootPath)) continue;
            try {
                Files.walkFileTree(rootPath, new Visitor(files, seen));
            } catch (IOException e) {
                // Kök klasör okunamadıysa diğer köklere devam et
            }
        }
        listener.onProgress(files.size(), -1);
        return files;
    }

    private class Visitor implements FileVisitor<Path> {
        private final List<FileEntry> files;
        private final Set<Path> seen;

        Visitor(List<FileEntry> files, Set<Path> seen) {
            this.files = files;
            this.seen = seen;
        }

        @Override
        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
            if (cancelled.get()) return FileVisitResult.TERMINATE;
            Path name = dir.getFileName();
            if (name != null) {
                String n = name.toString();
                if (options.isExcludedDirName(n)) return FileVisitResult.SKIP_SUBTREE;
                if (!options.isIncludeHidden() && n.startsWith(".")) return FileVisitResult.SKIP_SUBTREE;
            }
            // Program, oyun, kod projesi ya da uygulama paketi: içindeki kopyalar bilerek tutuluyor
            if (ProtectedFolders.isProtected(dir)) return FileVisitResult.SKIP_SUBTREE;
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            if (cancelled.get()) return FileVisitResult.TERMINATE;
            if (!attrs.isRegularFile() || attrs.isSymbolicLink()) return FileVisitResult.CONTINUE;
            if (attrs.size() < options.getMinFileSize()) return FileVisitResult.CONTINUE;
            if (!options.isIncludeHidden() && isHidden(file)) return FileVisitResult.CONTINUE;
            Path fileName = file.getFileName();
            if (fileName != null && !options.isAllowedFile(fileName.toString())) return FileVisitResult.CONTINUE;

            Path absolute = file.toAbsolutePath();
            // Aynı klasör iki kez seçildiyse (ör. hem C:\ hem C:\Users) dosyayı iki kez sayma
            if (seen.add(absolute)) {
                files.add(new FileEntry(absolute, attrs.size(), attrs.lastModifiedTime().toMillis()));
                if (files.size() % PROGRESS_EVERY == 0) {
                    listener.onProgress(files.size(), -1);
                }
            }
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult visitFileFailed(Path file, IOException exc) {
            // Erişim izni olmayan dosya/klasör: atla
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
            return FileVisitResult.CONTINUE;
        }
    }

    private static boolean isHidden(Path file) {
        Path name = file.getFileName();
        if (name != null && name.toString().startsWith(".")) return true;
        try {
            return Files.isHidden(file);
        } catch (IOException e) {
            return false;
        }
    }
}
