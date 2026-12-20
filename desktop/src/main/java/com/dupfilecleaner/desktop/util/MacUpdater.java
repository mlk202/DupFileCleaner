package com.dupfilecleaner.desktop.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Mac'te uygulama içinden güncelleme.
 *
 * Windows'taki kurulum dosyasının yerine Mac'te bir disk görüntüsü (.dmg) indirilir.
 * Program kapandıktan sonra küçük bir betik çalışır: disk görüntüsünü açar, içindeki
 * yeni DupFileCleaner.app'i eskisinin yerine koyar ve programı yeniden açar.
 * Ayarlar ve çöp kutusu kullanıcının klasöründe durduğu için korunur.
 *
 * Program kendi klasörüne yazamıyorsa (ör. başka bir kullanıcı kurmuşsa) disk görüntüsü
 * Finder'da açılır; kullanıcı uygulamayı Uygulamalar klasörüne kendisi sürükler.
 */
public final class MacUpdater {

    private static final String SCRIPT = String.join("\n",
            "#!/bin/bash",
            "# DupFileCleaner Mac güncellemesi: program kapanınca yeni sürümü eskisinin yerine koyar ve açar.",
            "PID=\"$1\"; DMG=\"$2\"; APP=\"$3\"",
            "# Programın kapanmasını bekle (en fazla 60 saniye)",
            "for i in $(seq 1 120); do kill -0 \"$PID\" 2>/dev/null || break; sleep 0.5; done",
            "MNT=\"$(mktemp -d /tmp/dupfilecleaner-mnt.XXXXXX)\"",
            "if hdiutil attach -nobrowse -noautoopen -quiet -mountpoint \"$MNT\" \"$DMG\"; then",
            "  SRC=\"$(find \"$MNT\" -maxdepth 1 -name '*.app' | head -n 1)\"",
            "  # Önce yanına kopyala, sonra yer değiştir: yarıda kalırsa eski sürüm bozulmaz",
            "  if [ -n \"$SRC\" ] && rm -rf \"$APP.new\" && ditto \"$SRC\" \"$APP.new\"; then",
            "    rm -rf \"$APP.old\"",
            "    if mv \"$APP\" \"$APP.old\" && mv \"$APP.new\" \"$APP\"; then",
            "      rm -rf \"$APP.old\"",
            "    else",
            "      [ -d \"$APP\" ] || mv \"$APP.old\" \"$APP\"",
            "      rm -rf \"$APP.new\"",
            "    fi",
            "  fi",
            "  hdiutil detach -quiet \"$MNT\" || hdiutil detach -force -quiet \"$MNT\"",
            "fi",
            "rmdir \"$MNT\" 2>/dev/null",
            "rm -f \"$DMG\"",
            "open \"$APP\"",
            "");

    private MacUpdater() {
    }

    /**
     * Programın .app paketi (ör. /Applications/DupFileCleaner.app).
     * Program kurulum paketinden değil de geliştirme ortamından çalışıyorsa null.
     */
    public static Path appBundle() {
        String launcher = System.getProperty("jpackage.app-path");
        if (launcher == null || launcher.isEmpty()) return null;
        Path p = Paths.get(launcher).toAbsolutePath();
        while (p != null) {
            Path name = p.getFileName();
            if (name != null && name.toString().endsWith(".app")) return p;
            p = p.getParent();
        }
        return null;
    }

    /** Program kendi kendini güncelleyebilir mi? (.app paketinin bulunduğu klasöre yazılabiliyor mu) */
    public static boolean canReplace(Path app) {
        return app != null && app.getParent() != null
                && Files.isWritable(app.getParent()) && Files.isWritable(app);
    }

    /** Program kapandıktan sonra yeni sürümü kuracak betiği başlatır. Hemen ardından program kapatılmalıdır. */
    public static void installAfterExit(Path dmg, Path app) throws IOException {
        Path script = Files.createTempFile("dupfilecleaner-update", ".sh");
        Files.write(script, SCRIPT.getBytes(StandardCharsets.UTF_8));
        Path log = Paths.get(System.getProperty("java.io.tmpdir"), "dupfilecleaner-update.log");
        new ProcessBuilder("/bin/bash", script.toString(),
                Long.toString(ProcessHandle.current().pid()), dmg.toString(), app.toString())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile())
                .start();
    }

    /** Disk görüntüsünü Finder'da açar; kullanıcı yeni sürümü Uygulamalar klasörüne sürükler. */
    public static void openDiskImage(Path dmg) throws IOException {
        new ProcessBuilder("open", dmg.toString()).start();
    }
}
