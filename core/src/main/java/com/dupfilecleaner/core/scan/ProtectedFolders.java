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
 * Oyunlar her zaman ana klasörde .exe tutmaz: Unreal oyunlarında .exe Binaries/Win64 içindedir,
 * Unity oyunlarında veriler "Oyun_Data" klasöründedir, birçok oyun .pak/.vpk gibi veri paketleri
 * kullanır. Bu yüzden oyun motorlarının izleri de aranır ve bin/Binaries/Win64 gibi alt klasörlere
 * iki seviye aşağıya kadar bakılır.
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

    /**
     * Oyun motorlarının veri paketleri. Klasörde bunlardan biri varsa orası bir oyundur:
     * Unreal (.pak, .ucas, .utoc, .uasset), Unity (.assets, .ress, .unity3d), Source (.vpk),
     * Bethesda (.bsa, .ba2, .esm), Godot (.pck), Wwise ses paketleri (.bnk, .wem),
     * Ren'Py (.rpa), RPG Maker (.rgss3a), GameMaker (.win) ve diğerleri.
     */
    private static final Set<String> GAME_EXTENSIONS = set(
            "pak", "ucas", "utoc", "upk", "uasset", "umap", "assets", "ress", "resource", "unity3d",
            "vpk", "gcf", "bsa", "ba2", "esm", "pck", "bnk", "wem", "rpa", "rpyc", "rgss3a", "rgss2a",
            "rgssad", "forge", "rpf", "xnb", "cpk", "win");

    /** Bu dosyalardan biri klasördeyse orası bir oyundur (Steam ve GameMaker oyunlarının izleri). */
    private static final Set<String> GAME_FILES = set("steam_appid.txt", "steam_api.dll", "steam_api64.dll", "data.win");

    /**
     * Programların ayar ve kayıt dosyaları. Klasörde bunlardan biri varsa orası büyük ihtimalle
     * bir programın klasörüdür (hangi marka olduğu fark etmez) ve içindeki kopyalar silinmez.
     */
    private static final Set<String> CONFIG_EXTENSIONS = set(
            "ini", "cfg", "conf", "log", "db", "sqlite", "sqlite3", "ldb", "lock");

    /** Windows'un kişisel klasörlere de koyduğu dosyalar: bunlar klasörü program klasörü yapmaz. */
    private static final Set<String> WINDOWS_FILES = set("desktop.ini", "thumbs.db", "ehthumbs.db", "ntuser.ini");

    /** Bu alt klasörlerden biri varsa orası bir oyundur (Unreal: Engine, Ren'Py: renpy). */
    private static final Set<String> GAME_DIRS = set("engine", "renpy", "monobleedingedge");

    /** Programın .exe/.dll dosyalarını tuttuğu alt klasör adları: içlerine iki seviye aşağıya kadar bakılır. */
    private static final Set<String> BINARY_DIRS = set(
            "bin", "bin32", "bin64", "binaries", "win64", "win32", "x64", "x86", "x86_64", "amd64",
            "game", "launcher", "release", "retail", "redist", "_commonredist", "runtime");

    /** Adı böyle biten klasörler bir bütün olarak çalışan paketlerdir (Mac uygulamaları, fotoğraf arşivleri...). */
    private static final String[] PACKAGE_SUFFIXES = {
            ".app", ".framework", ".bundle", ".plugin", ".appex", ".xcodeproj",
            ".photoslibrary", ".aplibrary", ".lrdata", ".fcpbundle", ".imovielibrary", ".musiclibrary"
    };

    /** .exe kuralından muaf kullanıcı klasörleri (kurulum dosyaları burada normaldir). */
    private static final Set<String> USER_FOLDERS = set(
            "downloads", "download", "indirilenler", "desktop", "masaüstü", "masaustu",
            "documents", "belgeler", "belgelerim", "pictures", "resimler", "music", "müzik", "muzik",
            "videos", "videolar");

    private ProtectedFolders() {
    }

    /** Bu klasör (ve altı) korunmalı mı, yani taranmamalı mı? */
    public static boolean isProtected(Path dir) {
        Path namePath = dir.getFileName();
        String name = namePath == null ? "" : namePath.toString().toLowerCase(Locale.ROOT);
        for (String suffix : PACKAGE_SUFFIXES) {
            if (name.endsWith(suffix)) return true;
        }
        // Sürücü kökü (C:\, D:\, /): Windows burada pagefile.sys gibi sistem dosyaları tutar.
        // Kök korunursa "Tüm bilgisayar" taramasında bütün sürücü atlanır; bu yüzden kök de
        // kullanıcı klasörü gibi .exe/.sys kuralından muaftır. Altındaki klasörler yine tek tek kontrol edilir.
        boolean driveRoot = namePath == null;
        boolean userFolder = driveRoot || USER_FOLDERS.contains(name) || isHomeFolder(dir);

        try {
            DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
            try {
                for (Path child : stream) {
                    Path childName = child.getFileName();
                    if (childName == null) continue;
                    String n = childName.toString().toLowerCase(Locale.ROOT);

                    boolean isDir = Files.isDirectory(child);
                    if (isDir) {
                        if (PROJECT_DIRS.contains(n)) return true;
                        if (userFolder) continue;
                        // Unity oyunları verilerini "OyunAdi_Data" klasöründe tutar
                        if (GAME_DIRS.contains(n) || n.endsWith("_data")) return true;
                        if (BINARY_DIRS.contains(n) && containsProgram(child, 2)) return true;
                        continue;
                    }
                    if (PROJECT_FILES.contains(n)) return true;

                    String ext = FileTypes.extensionOf(n);
                    if (PROJECT_EXTENSIONS.contains(ext)) return true;
                    if (userFolder) continue;
                    if (PROGRAM_EXTENSIONS.contains(ext)) return true;
                    if (GAME_EXTENSIONS.contains(ext) || GAME_FILES.contains(n)) return true;
                    if (CONFIG_EXTENSIONS.contains(ext) && !WINDOWS_FILES.contains(n) && !n.startsWith("ntuser.")) {
                        return true;
                    }
                }
            } finally {
                stream.close();
            }
        } catch (IOException e) {
            return false; // okunamayan klasör zaten taranamaz
        }
        return false;
    }

    /** Klasörde ya da en fazla {@code depth} seviye altında program dosyası (.exe, .dll...) var mı? */
    private static boolean containsProgram(Path dir, int depth) {
        try {
            DirectoryStream<Path> stream = Files.newDirectoryStream(dir);
            try {
                int seen = 0;
                for (Path child : stream) {
                    if (++seen > 2000) return false; // çok büyük klasörde aramayı uzatma
                    Path childName = child.getFileName();
                    if (childName == null) continue;
                    String n = childName.toString().toLowerCase(Locale.ROOT);
                    if (Files.isDirectory(child)) {
                        if (depth > 1 && containsProgram(child, depth - 1)) return true;
                    } else if (PROGRAM_EXTENSIONS.contains(FileTypes.extensionOf(n))) {
                        return true;
                    }
                }
            } finally {
                stream.close();
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }

    /**
     * Kullanıcının ana klasörü (C:\Users\Melike, /home/ali) ya da Users\Public: burada Windows ve
     * bazı araçlar kendi dosyalarını (.log, .db...) tutar; bu yüzden ana klasörün tamamı atlanmaz,
     * içindeki klasörler tek tek kontrol edilir.
     */
    private static boolean isHomeFolder(Path dir) {
        String home = System.getProperty("user.home");
        if (home != null && dir.toAbsolutePath().normalize().equals(java.nio.file.Paths.get(home).toAbsolutePath().normalize())) {
            return true;
        }
        Path parent = dir.getParent();
        if (parent == null || parent.getFileName() == null) return false;
        String parentName = parent.getFileName().toString().toLowerCase(Locale.ROOT);
        return parentName.equals("users") || parentName.equals("home");
    }

    private static Set<String> set(String... values) {
        return new HashSet<String>(Arrays.asList(values));
    }
}
