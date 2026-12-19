package com.dupfilecleaner.core.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Taramanın ayarları: hangi klasörler taranacak, hangileri atlanacak,
 * en küçük dosya boyutu, gizli dosyalar dahil mi.
 * Builder deseni ile oluşturulur: ScanOptions.builder().addRoot(...).build()
 */
public class ScanOptions {

    /**
     * Asla taranmayacak klasör adları. Sistem ve program klasörlerindeki "kopya" dosyalar
     * aslında programların ihtiyaç duyduğu dosyalardır; silinirse bilgisayar bozulabilir.
     */
    public static final Set<String> DEFAULT_EXCLUDED_DIRS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "windows", "program files", "program files (x86)", "programdata", "appdata",
            "$recycle.bin", "system volume information", "recovery", "$windows.~bt", "$windows.~ws",
            "system", "library", "applications", "bin", "boot", "dev", "etc", "lib", "lib64",
            "proc", "sbin", "sys", "usr", "var", "snap",
            "android", "node_modules", ".git", ".gradle", ".m2", ".idea", ".dupfilecleaner",
            // Oyun ve uygulama mağazası klasörleri: oyunlar aynı dosyanın kopyalarına ihtiyaç duyar
            "steam", "steamapps", "steamlibrary", "epic games", "riot games", "ubisoft",
            "ubisoft game launcher", "ea games", "ea app", "origin games", "gog games", "gog galaxy",
            "battle.net", "xboxgames", "windowsapps", "games", "oyunlar", "my games", "saved games",
            "rockstar games", "riot client", "electronic arts", "bethesda.net launcher", "hoyoplay",
            "wargaming.net", "itch", "minecraft", ".minecraft", "roblox", "amazon games", "playnite",
            // Yedekleme klasörleri: içindeki kopyalar yedek oldukları için duruyor
            "filehistory", "windowsimagebackup", "backups.backupdb",
            // Sürücü kurulum klasörleri ve geliştirici araçları: programların kendi dosyaları
            "amd", "nvidia", "nvidia corporation", "intel", "drivers",
            // Donanım üreticilerinin yardımcı programları ve uygulama ayar klasörleri (AppData\Roaming benzeri)
            "roaming", "locallow", "asus", "realtek", "dell", "lenovo", "hp", "acer", "msi", "razer",
            "logitech", "corsair", "steelseries", "nahimic",
            "msys64", "msys2", "cygwin", "cygwin64", "mingw", "mingw64", "anaconda3", "miniconda3"
    )));

    private final List<String> roots;
    private final Set<String> excludedDirNames;
    private final long minFileSize;
    private final boolean includeHidden;
    /** Sadece bu uzantılar taranır; null ise bütün dosya türleri. */
    private final Set<String> allowedExtensions;

    private ScanOptions(Builder b) {
        this.roots = Collections.unmodifiableList(new ArrayList<String>(b.roots));
        Set<String> lower = new HashSet<String>();
        for (String s : b.excludedDirNames) {
            lower.add(s.toLowerCase(Locale.ROOT));
        }
        this.excludedDirNames = Collections.unmodifiableSet(lower);
        this.minFileSize = b.minFileSize;
        this.includeHidden = b.includeHidden;
        this.allowedExtensions = b.allowedExtensions;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<String> getRoots() {
        return roots;
    }

    public boolean isExcludedDirName(String name) {
        return name != null && excludedDirNames.contains(name.toLowerCase(Locale.ROOT));
    }

    public long getMinFileSize() {
        return minFileSize;
    }

    public boolean isIncludeHidden() {
        return includeHidden;
    }

    /** Bu dosya türü taranacak mı? */
    public boolean isAllowedFile(String fileName) {
        return allowedExtensions == null || allowedExtensions.contains(FileTypes.extensionOf(fileName));
    }

    public static class Builder {
        private final List<String> roots = new ArrayList<String>();
        private final Set<String> excludedDirNames = new HashSet<String>(DEFAULT_EXCLUDED_DIRS);
        /**
         * 1 KB'tan küçük dosyalar varsayılan olarak taranmaz: bunlar çoğunlukla programların ayar ve
         * işaret dosyalarıdır (ör. 1 baytlık .txt) ve silinmeleri yer açmaz ama programı bozabilir.
         */
        private long minFileSize = 1024;
        private boolean includeHidden = false;
        private Set<String> allowedExtensions = FileTypes.PERSONAL; // varsayılan: sadece kişisel dosyalar

        public Builder addRoot(String root) {
            roots.add(root);
            return this;
        }

        public Builder addRoots(List<String> list) {
            roots.addAll(list);
            return this;
        }

        public Builder exclude(String dirName) {
            excludedDirNames.add(dirName);
            return this;
        }

        public Builder minFileSize(long bytes) {
            this.minFileSize = Math.max(1, bytes);
            return this;
        }

        /** true: bütün dosya türleri taranır; false (varsayılan): sadece kişisel dosyalar. */
        public Builder allFileTypes(boolean all) {
            this.allowedExtensions = all ? null : FileTypes.PERSONAL;
            return this;
        }

        public Builder includeHidden(boolean include) {
            this.includeHidden = include;
            return this;
        }

        public ScanOptions build() {
            if (roots.isEmpty()) {
                throw new IllegalStateException("En az bir klasör seçilmeli");
            }
            return new ScanOptions(this);
        }
    }
}
