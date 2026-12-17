package com.dupfilecleaner.core.scan;

import com.dupfilecleaner.core.model.FileTypes;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * İçindeki kopyaların BİLEREK tutulduğu, silinirse bir şeyin bozulacağı klasörleri tanır.
 *
 * Kural: Bir klasörün içinde program dosyası (.exe, .dll...), yazılım projesi dosyası
 * (build.gradle, package.json, .git...) ya da montaj/tasarım projesi (.prproj, .aep...) varsa
 * o klasör ve altındaki her şey "program/proje klasörü" sayılır ve taranmaz.
 * Örneğin bir oyunun klasöründeki aynı .png dosyaları ya da bir kod projesinde iki yerde
 * duran aynı ikon silinmez.
 *
 * İndirilenler ve Masaüstü gibi klasörlerin kendisi .exe kuralından muaftır, çünkü
 * oralarda kurulum dosyaları bulunması normaldir.
 */
public final class ProtectedFolders {

    /** Bu uzantılardan biri klasördeyse orası bir program/oyun klasörüdür. */
    private static final Set<String> PROGRAM_EXTENSIONS = set("exe", "dll", "so", "dylib", "sys");

    /** Bu dosyalardan biri klasördeyse orası bir yazılım projesidir. */
    private static final Set<String> PROJECT_FILES = set(
            "package.json", "pom.xml", "build.gradle", "build.gradle.kts", "settings.gradle",
            "cmakelists.txt", "makefile", "cargo.toml", "pyproject.toml", "requirements.txt", "go.mod",
            "composer.json", "gemfile",
            "index.html"); // web sitesi ya da kaydedilmiş web sayfası: görsellere yoluyla bağlı

    /** Bu uzantılardan biri klasördeyse orası bir yazılım, montaj ya da tasarım projesidir. */
    private static final Set<String> PROJECT_EXTENSIONS = set(
            "sln", "csproj", "vcxproj", "uproject", "prproj", "aep", "drp", "veg", "kdenlive", "fcpxml",
            "lrcat"); // Lightroom kataloğu

    /** Bu alt klasörlerden biri varsa orası bir projedir (.git: kod deposu, ProjectSettings: Unity projesi). */
    private static final Set<String> PROJECT_DIRS = set(".git", "projectsettings");

    /** Adı böyle biten klasörler bir bütün olarak çalışan paketlerdir (Mac uygulamaları, fotoğraf arşivleri...). */
    private static final String[] PACKAGE_SUFFIXES = {
            ".app", ".framework", ".bundle", ".plugin", ".appex", ".xcodeproj",
            ".photoslibrary", ".aplibrary", ".lrdata", ".fcpbundle", ".imovielibrary", ".musiclibrary"
    };

    /** .exe kuralından muaf kullanıcı klasörleri (kurulum dosyaları burada normaldir). */
    private static final Set<String> USER_FOLDERS = set(
            "downloads", "download", "indirilenler", "desktop", "masaüstü", "masaustu",
            "documents", "belgeler", "belgelerim");

    private ProtectedFolders() {
    }

    /** Bu klasör (ve altı) korunmalı mı, yani taranmamalı mı? */
    public static boolean isProtected(Path dir) {
        Path namePath = dir.getFileName();
        String name = namePath == null ? "" : namePath.toString().toLowerCase(Locale.ROOT);
        for (String suffix : PACKAGE_SUFFIXES) {
            if (name.endsWith(suffix)) return true;
        }
        boolean userFolder = USER_FOLDERS.contains(name);

        try {
            DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
            try {
                for (Path child : stream) {
                    Path childName = child.getFileName();
                    if (childName == null) continue;
                    String n = childName.toString().toLowerCase(Locale.ROOT);

                    if (PROJECT_DIRS.contains(n) && Files.isDirectory(child)) return true;
                    if (PROJECT_FILES.contains(n)) return true;

                    String ext = FileTypes.extensionOf(n);
                    if (PROJECT_EXTENSIONS.contains(ext)) return true;
                    if (!userFolder && PROGRAM_EXTENSIONS.contains(ext)) return true;
                }
            } finally {
                stream.close();
            }
        } catch (IOException e) {
            return false; // okunamayan klasör zaten taranamaz
        }
        return false;
    }

    private static Set<String> set(String... values) {
        return new HashSet<String>(Arrays.asList(values));
    }
}
