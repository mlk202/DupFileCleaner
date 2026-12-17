package com.dupfilecleaner.desktop.util;

import java.io.File;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** İşletim sistemi bilgileri: platform adı, bilgisayar adı, sürücüler. */
public final class SystemInfo {

    private SystemInfo() {
    }

    public static String platform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) return "WINDOWS";
        if (os.contains("mac")) return "MAC";
        if (os.contains("nux") || os.contains("nix")) return "LINUX";
        return "OTHER";
    }

    public static String deviceName() {
        String name = System.getenv("COMPUTERNAME"); // Windows
        if (name == null || name.isBlank()) {
            try {
                name = InetAddress.getLocalHost().getHostName();
            } catch (Exception e) {
                name = "Bilgisayarım";
            }
        }
        return name;
    }

    public static String userHome() {
        return System.getProperty("user.home");
    }

    /** "Tüm bilgisayar" seçeneği için: Windows'ta C:\, D:\ ...; Mac/Linux'ta ev klasörü. */
    public static List<String> allDrives() {
        List<String> roots = new ArrayList<>();
        if (platform().equals("WINDOWS")) {
            for (File f : File.listRoots()) {
                if (f.exists() && f.canRead()) roots.add(f.getAbsolutePath());
            }
        } else {
            // Mac/Linux'ta "/" altında kullanıcı dosyası neredeyse sadece ev klasöründedir
            roots.add(userHome());
            File volumes = new File("/Volumes");
            if (volumes.isDirectory()) {
                File[] list = volumes.listFiles();
                if (list != null) for (File v : list) if (v.isDirectory() && !v.getName().startsWith(".")) roots.add(v.getAbsolutePath());
            }
        }
        return roots;
    }
}
