package com.dupfilecleaner.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Random;

/** Testler için geçici dosya oluşturma yardımcıları. */
final class TestFiles {

    private TestFiles() {
    }

    static Path write(Path dir, String relative, byte[] content, long lastModified) throws IOException {
        Path p = dir.resolve(relative);
        Files.createDirectories(p.getParent());
        Files.write(p, content);
        Files.setLastModifiedTime(p, FileTime.fromMillis(lastModified));
        return p;
    }

    static byte[] randomBytes(int size, long seed) {
        byte[] b = new byte[size];
        new Random(seed).nextBytes(b);
        return b;
    }

    static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        java.util.List<Path> all = new java.util.ArrayList<Path>();
        java.util.stream.Stream<Path> s = Files.walk(dir);
        try {
            s.forEach(all::add);
        } finally {
            s.close();
        }
        java.util.Collections.reverse(all);
        for (Path p : all) Files.deleteIfExists(p);
    }
}
