package com.dupfilecleaner.core;

import com.dupfilecleaner.core.clean.AppTrash;
import com.dupfilecleaner.core.clean.CleanResult;
import com.dupfilecleaner.core.clean.TrashItem;
import com.dupfilecleaner.core.clean.TrashStrategy;
import com.dupfilecleaner.core.hash.HashStrategyFactory;
import com.dupfilecleaner.core.keep.KeepStrategyFactory;
import com.dupfilecleaner.core.model.DuplicateGroup;
import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.model.ScanOptions;
import com.dupfilecleaner.core.model.ScanResult;
import com.dupfilecleaner.core.progress.ScanListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Uçtan uca testler: gerçek dosyalar oluşturup tarama + temizleme + geri alma. */
class DupFileCleanerTest {

    private Path root;
    private Path trashDir;
    private DupFileCleaner cleaner;

    @BeforeEach
    void setUp() throws Exception {
        root = Files.createTempDirectory("dfc-root");
        trashDir = Files.createTempDirectory("dfc-trash");
        cleaner = new DupFileCleaner(new AppTrash(trashDir));
    }

    @AfterEach
    void tearDown() throws Exception {
        TestFiles.deleteRecursively(root);
        TestFiles.deleteRecursively(trashDir);
    }

    private ScanResult scan(String keepStrategy) {
        // Bu testler kopya bulma mantığını sınar; dosya türü filtresi ayrı testlerde
        ScanOptions options = ScanOptions.builder().addRoot(root.toString()).allFileTypes(true).build();
        return cleaner.scan(options, HashStrategyFactory.create("SHA-256"),
                KeepStrategyFactory.create(keepStrategy), ScanListener.NONE);
    }

    @Test
    void findsExactDuplicatesOnly() throws Exception {
        byte[] photo = TestFiles.randomBytes(200_000, 1);   // 64 KB'tan büyük: tam hash adımı çalışır
        byte[] doc = TestFiles.randomBytes(2_000, 2);       // küçük dosya
        TestFiles.write(root, "Fotograflar/tatil.jpg", photo, 1000);
        TestFiles.write(root, "Indirilenler/tatil (1).jpg", photo, 2000);
        TestFiles.write(root, "Masaustu/tatil kopya.jpg", photo, 3000);
        TestFiles.write(root, "Belgeler/odev.docx", doc, 1000);
        TestFiles.write(root, "Belgeler/yedek/odev.docx", doc, 2000);
        // 1 KB'tan küçük dosyalar (programların ayar/işaret dosyaları) taranmaz
        byte[] tiny = {1};
        TestFiles.write(root, "Ayarlar/a/durum.txt", tiny, 1000);
        TestFiles.write(root, "Ayarlar/b/durum.txt", tiny, 2000);

        // Aynı boyutta ama sadece SONU farklı olan dosya: kopya sayılmamalı
        byte[] almost = photo.clone();
        almost[almost.length - 1] ^= 1;
        TestFiles.write(root, "Fotograflar/farkli.jpg", almost, 1000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);

        assertEquals(6, result.getScannedFileCount());
        assertEquals(2, result.getGroups().size());
        assertEquals(3, result.getDuplicateFileCount());
        // En çok yer kaplayan grup en üstte
        assertEquals(3, result.getGroups().get(0).getFiles().size());
        assertEquals(photo.length * 2L + doc.length, result.getWastedBytes());
    }

    @Test
    void keepStrategiesChooseCorrectFile() throws Exception {
        byte[] data = TestFiles.randomBytes(5_000, 3);
        TestFiles.write(root, "a/uzun/klasor/yolu/dosya.txt", data, 1000);
        TestFiles.write(root, "dosya.txt", data, 3000);
        TestFiles.write(root, "b/dosya.txt", data, 2000);

        DuplicateGroup oldest = scan(KeepStrategyFactory.OLDEST).getGroups().get(0);
        assertTrue(oldest.getKeep().getPath().endsWith("yolu" + java.io.File.separator + "dosya.txt"));

        DuplicateGroup newest = scan(KeepStrategyFactory.NEWEST).getGroups().get(0);
        assertEquals(root.resolve("dosya.txt").toString(), newest.getKeep().getPath());

        DuplicateGroup shortest = scan(KeepStrategyFactory.SHORTEST_PATH).getGroups().get(0);
        assertEquals(root.resolve("dosya.txt").toString(), shortest.getKeep().getPath());
    }

    @Test
    void cleanMovesToTrashAndUndoRestores() throws Exception {
        byte[] data = TestFiles.randomBytes(10_000, 4);
        Path original = TestFiles.write(root, "orijinal.bin", data, 1000);
        Path copy = TestFiles.write(root, "kopya/orijinal.bin", data, 2000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        DuplicateGroup group = result.getGroups().get(0);

        CleanResult clean = cleaner.clean(result.getGroups(), group.getRemovable());
        assertEquals(1, clean.getMovedCount());
        assertEquals(copy.toString(), clean.getMovedPaths().get(0));
        assertEquals(data.length, clean.getMovedBytes());
        assertTrue(Files.exists(original));
        assertFalse(Files.exists(copy));
        assertEquals(data.length, cleaner.getTrashSize());

        assertTrue(cleaner.canUndo());
        cleaner.undoLast();
        assertTrue(Files.exists(copy));
        assertEquals(0, cleaner.getTrashSize());
    }

    @Test
    void trashListsFilesAndRestoresThemOneByOne() throws Exception {
        byte[] photo = TestFiles.randomBytes(5_000, 11);
        byte[] song = TestFiles.randomBytes(6_000, 12);
        TestFiles.write(root, "Fotograflar/tatil.jpg", photo, 1000);
        Path photoCopy = TestFiles.write(root, "Indirilenler/tatil (1).jpg", photo, 2000);
        TestFiles.write(root, "Muzik/sarki.mp3", song, 1000);
        Path songCopy = TestFiles.write(root, "Indirilenler/sarki.mp3", song, 2000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        List<FileEntry> removable = new ArrayList<FileEntry>();
        for (DuplicateGroup g : result.getGroups()) removable.addAll(g.getRemovable());
        cleaner.clean(result.getGroups(), removable);

        // Uygulama kapatılıp açılmış gibi: yeni bir AppTrash aynı klasörü okur
        AppTrash trash = new AppTrash(trashDir);
        List<TrashItem> items = trash.list();
        assertEquals(2, items.size());
        TrashItem photoItem = items.get(0).getFileName().equals("tatil (1).jpg") ? items.get(0) : items.get(1);
        TrashItem songItem = photoItem == items.get(0) ? items.get(1) : items.get(0);
        assertEquals("sarki.mp3", songItem.getFileName());
        assertEquals(photoCopy.toAbsolutePath(), photoItem.getOriginalPath());
        assertEquals(photo.length, photoItem.getSize());

        // Biri eski yerine geri yüklenir, diğeri kalıcı olarak silinir
        trash.restore(photoItem);
        assertTrue(Files.exists(photoCopy));
        assertEquals(song.length, trash.delete(songItem));
        assertFalse(Files.exists(songCopy));
        assertEquals(0, trash.list().size());
        assertEquals(0, trash.sizeBytes());
    }

    @Test
    void neverRemovesAllCopiesOfAFile() throws Exception {
        byte[] data = TestFiles.randomBytes(3_000, 5);
        TestFiles.write(root, "x.dat", data, 1000);
        TestFiles.write(root, "y.dat", data, 2000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        // Kullanıcı gruptaki TÜM dosyaları seçmiş olsun
        List<FileEntry> all = new ArrayList<FileEntry>(result.getGroups().get(0).getFiles());

        CleanResult clean = cleaner.clean(result.getGroups(), all);
        assertEquals(1, clean.getMovedCount());
        assertTrue(Files.exists(root.resolve("x.dat"))); // en eski olan kaldı
    }

    @Test
    void skipsSystemAndHiddenFolders() throws Exception {
        byte[] data = TestFiles.randomBytes(2_000, 6);
        TestFiles.write(root, "Belgeler/a.txt", data, 1000);
        TestFiles.write(root, "Windows/System32/a.txt", data, 1000);
        TestFiles.write(root, "node_modules/lib/a.txt", data, 1000);
        TestFiles.write(root, ".gizli/a.txt", data, 1000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        assertEquals(1, result.getScannedFileCount());
        assertEquals(0, result.getGroups().size());
    }

    @Test
    void emptyTrashFreesSpace() throws Exception {
        byte[] data = TestFiles.randomBytes(8_000, 7);
        TestFiles.write(root, "1.bin", data, 1000);
        TestFiles.write(root, "2.bin", data, 2000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        cleaner.clean(result.getGroups(), result.getGroups().get(0).getRemovable());

        assertEquals(data.length, cleaner.emptyTrash());
        assertEquals(0, cleaner.getTrashSize());
        assertFalse(cleaner.canUndo());
    }

    @Test
    void trashWithoutUndoDisablesUndo() throws Exception {
        // Masaüstündeki Geri Dönüşüm Kutusu gibi: geri alma desteklemeyen bir çöp kutusu
        final List<Path> deleted = new ArrayList<Path>();
        TrashStrategy noUndoTrash = new TrashStrategy() {
            public String getDisplayName() { return "Test çöp kutusu"; }
            public Path moveToTrash(Path file) throws java.io.IOException { deleted.add(file); Files.delete(file); return null; }
            public boolean supportsUndo() { return false; }
            public void restore(Path trashed, Path original) { throw new UnsupportedOperationException(); }
            public boolean supportsEmpty() { return false; }
            public long sizeBytes() { return 0; }
            public long empty() { return 0; }
        };
        DupFileCleaner c = new DupFileCleaner(noUndoTrash);
        byte[] data = TestFiles.randomBytes(4_000, 8);
        TestFiles.write(root, "a.bin", data, 1000);
        TestFiles.write(root, "b.bin", data, 2000);

        ScanResult result = c.scan(ScanOptions.builder().addRoot(root.toString()).allFileTypes(true).build(),
                HashStrategyFactory.create("MD5"), KeepStrategyFactory.create(KeepStrategyFactory.OLDEST), ScanListener.NONE);
        CleanResult clean = c.clean(result.getGroups(), result.getGroups().get(0).getRemovable());

        assertEquals(1, clean.getMovedCount());
        assertEquals(1, deleted.size());
        assertTrue(deleted.get(0).endsWith("b.bin"));
        assertFalse(c.canUndo());
    }

    @Test
    void reportsProgressForEveryDeletedFile() throws Exception {
        byte[] a = TestFiles.randomBytes(2_000, 9);
        byte[] b = TestFiles.randomBytes(3_000, 10);
        TestFiles.write(root, "a1.bin", a, 1000);
        TestFiles.write(root, "a2.bin", a, 2000);
        TestFiles.write(root, "a3.bin", a, 3000);
        TestFiles.write(root, "b1.bin", b, 1000);
        TestFiles.write(root, "b2.bin", b, 2000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        List<FileEntry> removable = new ArrayList<FileEntry>();
        for (com.dupfilecleaner.core.model.DuplicateGroup g : result.getGroups()) removable.addAll(g.getRemovable());

        final List<String> events = new ArrayList<String>();
        CleanResult clean = cleaner.clean(result.getGroups(), removable, new com.dupfilecleaner.core.clean.DeleteListener() {
            public void onFileDone(FileEntry file, boolean success, int done, int total) {
                events.add(done + "/" + total + ":" + success);
            }
        });

        assertEquals(3, clean.getMovedCount());
        assertEquals(3, events.size());
        assertEquals("1/3:true", events.get(0));
        assertEquals("3/3:true", events.get(2));
    }

    @Test
    void scansOnlyPersonalFilesByDefault() throws Exception {
        byte[] photo = TestFiles.randomBytes(5_000, 11);
        byte[] dll = TestFiles.randomBytes(5_000, 12);
        TestFiles.write(root, "Fotograflar/tatil.JPG", photo, 1000);
        TestFiles.write(root, "Indirilenler/tatil (1).jpg", photo, 2000);
        // Bir programın klasöründe bilerek duran iki aynı .dll: dokunulmamalı
        TestFiles.write(root, "Araclar/Program/bin/engine.dll", dll, 1000);
        TestFiles.write(root, "Araclar/Program/plugins/engine.dll", dll, 1000);

        ScanResult result = cleaner.scan(ScanOptions.builder().addRoot(root.toString()).build(),
                HashStrategyFactory.create("SHA-256"), KeepStrategyFactory.create(KeepStrategyFactory.OLDEST),
                ScanListener.NONE);

        assertEquals(2, result.getScannedFileCount());
        assertEquals(1, result.getGroups().size());
        assertTrue(result.getGroups().get(0).getKeep().getPath().endsWith("tatil.JPG"));
    }

    @Test
    void skipsGameFolders() throws Exception {
        byte[] texture = TestFiles.randomBytes(5_000, 13);
        TestFiles.write(root, "SteamLibrary/steamapps/common/Oyun/doku1.png", texture, 1000);
        TestFiles.write(root, "SteamLibrary/steamapps/common/Oyun/doku2.png", texture, 1000);
        TestFiles.write(root, "Riot Games/Oyun2/doku.png", texture, 1000);
        TestFiles.write(root, "Epic Games/Oyun3/doku.png", texture, 1000);
        // Sürücü ve geliştirici aracı klasörleri de korunur
        TestFiles.write(root, "AMD/Chipset_Software/ReleaseNotes.txt", texture, 1000);
        TestFiles.write(root, "msys64/mingw64/share/zoneinfo/Istanbul", texture, 1000);

        ScanResult result = scan(KeepStrategyFactory.OLDEST);
        assertEquals(0, result.getScannedFileCount());
    }

    @Test
    void skipsProgramAndProjectFolders() throws Exception {
        byte[] icon = TestFiles.randomBytes(4_000, 14);
        byte[] photo = TestFiles.randomBytes(6_000, 15);

        // Bilinmeyen bir isimde oyun: klasörde .exe var, içindeki aynı görseller korunmalı
        TestFiles.write(root, "Oyunlarim/XGame/XGame.exe", TestFiles.randomBytes(100, 16), 1000);
        TestFiles.write(root, "Oyunlarim/XGame/data/a.png", icon, 1000);
        TestFiles.write(root, "Oyunlarim/XGame/data/b.png", icon, 1000);
        // Kod projesi: aynı ikon iki yerde
        TestFiles.write(root, "Projeler/okul/build.gradle", "x".getBytes("UTF-8"), 1000);
        TestFiles.write(root, "Projeler/okul/src/icon.png", icon, 1000);
        TestFiles.write(root, "Projeler/okul/res/icon.png", icon, 1000);
        // Mac uygulama paketi
        TestFiles.write(root, "Uygulamalar/Muzik.app/Contents/Resources/logo.png", icon, 1000);
        // İndirilenler'de kurulum dosyası olması normal: buradaki fotoğraf kopyası BULUNMALI
        TestFiles.write(root, "Downloads/setup.exe", TestFiles.randomBytes(100, 17), 1000);
        TestFiles.write(root, "Downloads/foto.jpg", photo, 1000);
        TestFiles.write(root, "Downloads/foto (1).jpg", photo, 2000);

        ScanResult result = cleaner.scan(ScanOptions.builder().addRoot(root.toString()).build(),
                HashStrategyFactory.create("SHA-256"), KeepStrategyFactory.create(KeepStrategyFactory.OLDEST),
                ScanListener.NONE);

        assertEquals(1, result.getGroups().size());
        assertTrue(result.getGroups().get(0).getKeep().getPath().endsWith("foto.jpg"));
        assertEquals(2, result.getScannedFileCount());
    }

    @Test
    void skipsGamesWithoutExeInMainFolder() throws Exception {
        byte[] texture = TestFiles.randomBytes(5_000, 18);
        byte[] photo = TestFiles.randomBytes(6_000, 19);
        byte[] exe = TestFiles.randomBytes(100, 20);

        // Unreal: .exe Binaries/Win64 içinde, görseller Content altında
        TestFiles.write(root, "Oyun1/Proje/Binaries/Win64/Oyun1.exe", exe, 1000);
        TestFiles.write(root, "Oyun1/Proje/Content/Movies/intro.mp4", texture, 1000);
        TestFiles.write(root, "Oyun1/Proje/Content/Splash/intro.mp4", texture, 1000);
        // Unreal ana klasörü: Engine klasörü var
        TestFiles.write(root, "Oyun2/Engine/Content/a.png", texture, 1000);
        TestFiles.write(root, "Oyun2/Oyun2/Content/a.png", texture, 1000);
        // Unity: veriler Oyun_Data içinde
        TestFiles.write(root, "Oyun3/Oyun3_Data/StreamingAssets/a.png", texture, 1000);
        TestFiles.write(root, "Oyun3/Oyun3_Data/StreamingAssets/b.png", texture, 1000);
        // .exe bin/x64 içinde, veriler yan klasörde
        TestFiles.write(root, "Oyun4/bin/x64/oyun.exe", exe, 1000);
        TestFiles.write(root, "Oyun4/data/ses1.ogg", texture, 1000);
        TestFiles.write(root, "Oyun4/data/ses2.ogg", texture, 1000);
        // Veri paketi kullanan oyun
        TestFiles.write(root, "Oyun5/oyun.pak", exe, 1000);
        TestFiles.write(root, "Oyun5/muzik/a.mp3", texture, 1000);
        TestFiles.write(root, "Oyun5/muzik/b.mp3", texture, 1000);
        // Kullanıcının fotoğraf kopyası yine bulunmalı
        TestFiles.write(root, "Fotograflar/tatil.jpg", photo, 1000);
        TestFiles.write(root, "Fotograflar/Yedek/tatil.jpg", photo, 2000);

        ScanResult result = cleaner.scan(ScanOptions.builder().addRoot(root.toString()).build(),
                HashStrategyFactory.create("SHA-256"), KeepStrategyFactory.create(KeepStrategyFactory.OLDEST),
                ScanListener.NONE);

        assertEquals(2, result.getScannedFileCount());
        assertEquals(1, result.getGroups().size());
        assertTrue(result.getGroups().get(0).getKeep().getPath().endsWith("tatil.jpg"));
    }

    @Test
    void skipsFoldersWithProgramSettings() throws Exception {
        byte[] data = TestFiles.randomBytes(4_000, 21);
        byte[] photo = TestFiles.randomBytes(6_000, 22);

        // Bir programın ayar klasörü: .ini ve .log dosyası var, .exe yok
        TestFiles.write(root, "Ortak/Uretici/Yardimci/ayarlar.ini", TestFiles.randomBytes(2_000, 23), 1000);
        TestFiles.write(root, "Ortak/Uretici/Yardimci/sonuc.txt", data, 1000);
        TestFiles.write(root, "Ortak/Uretici/Yardimci/sonuc_eski.txt", data, 2000);
        TestFiles.write(root, "Ortak/Kayitlar/olay.log", TestFiles.randomBytes(2_000, 24), 1000);
        TestFiles.write(root, "Ortak/Kayitlar/rapor.pdf", data, 1000);
        // Windows'un koyduğu desktop.ini ve Thumbs.db kişisel klasörü korunan yapmamalı
        TestFiles.write(root, "Resimler/desktop.ini", TestFiles.randomBytes(2_000, 25), 1000);
        TestFiles.write(root, "Resimler/Thumbs.db", TestFiles.randomBytes(2_000, 26), 1000);
        TestFiles.write(root, "Resimler/deniz.jpg", photo, 1000);
        TestFiles.write(root, "Resimler/Yedek/deniz.jpg", photo, 2000);

        ScanResult result = cleaner.scan(ScanOptions.builder().addRoot(root.toString()).build(),
                HashStrategyFactory.create("SHA-256"), KeepStrategyFactory.create(KeepStrategyFactory.OLDEST),
                ScanListener.NONE);

        assertEquals(2, result.getScannedFileCount());
        assertEquals(1, result.getGroups().size());
        assertTrue(result.getGroups().get(0).getKeep().getPath().endsWith("deniz.jpg"));
    }
}
