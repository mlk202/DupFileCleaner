package com.dupfilecleaner.core.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sürüm karşılaştırma ve güncelleme bildirimi testleri. */
class UpdateCheckerTest {

    private static final String JSON =
            "{\"windowsUrl\":\"https://github.com/x/releases/latest/download/DupFileCleaner-Setup.exe\","
            + "\"macUrl\":null,\"androidUrl\":\"/downloads/DupFileCleaner.apk\",\"version\":\"1.2.0\"}";

    @Test
    void comparesVersionsPartByPart() {
        assertTrue(Version.isNewer("1.10.0", "1.9.2"));
        assertTrue(Version.isNewer("v2.0", "1.99.99"));
        assertFalse(Version.isNewer("1.0.0", "1.0.0"));
        assertFalse(Version.isNewer("1.0.0", "1.0.1"));
        assertEquals(0, Version.compare("1.0", "1.0.0"));
    }

    @Test
    void offersUpdateWhenServerHasNewerVersion() {
        UpdateInfo info = UpdateChecker.fromJson(JSON, "WINDOWS", "https://site", "1.0.0");
        assertEquals("1.2.0", info.getVersion());
        assertEquals("https://github.com/x/releases/latest/download/DupFileCleaner-Setup.exe", info.getDownloadUrl());

        // Sitenin kendi klasöründeki dosya: adresin başına site eklenir
        UpdateInfo android = UpdateChecker.fromJson(JSON, "ANDROID", "https://site", "1.0.0");
        assertEquals("https://site/downloads/DupFileCleaner.apk", android.getDownloadUrl());
    }

    @Test
    void noUpdateWhenUpToDateOrFileMissing() {
        assertEquals(null, UpdateChecker.fromJson(JSON, "WINDOWS", "https://site", "1.2.0"));
        assertEquals(null, UpdateChecker.fromJson(JSON, "MAC", "https://site", "1.0.0")); // Mac dosyası yok
        assertEquals(null, UpdateChecker.fromJson(JSON, "LINUX", "https://site", "1.0.0"));
    }

    @Test
    void macGetsTheFileForItsProcessor() {
        String json = "{\"macUrl\":\"https://x/DupFileCleaner-Mac.dmg\","
                + "\"macIntelUrl\":\"https://x/DupFileCleaner-Mac-Intel.dmg\",\"version\":\"1.2.0\"}";
        assertEquals("https://x/DupFileCleaner-Mac.dmg",
                UpdateChecker.fromJson(json, "MAC", "https://site", "1.0.0").getDownloadUrl());
        assertEquals("https://x/DupFileCleaner-Mac-Intel.dmg",
                UpdateChecker.fromJson(json, "MAC_INTEL", "https://site", "1.0.0").getDownloadUrl());
        // Intel dosyası yoksa Apple işlemcili dosya önerilmez (Intel Mac'te çalışmaz)
        assertEquals(null, UpdateChecker.fromJson(JSON, "MAC_INTEL", "https://site", "1.0.0"));
    }

    @Test
    void ignoresSpacesAndLineBreaksInServerVersion() {
        // Render panelinde değer yapıştırılırken sona satır sonu eklenirse dosya adı bozuluyordu
        String json = JSON.replace("\"1.2.0\"", "\"1.2.0\\n \"");
        assertEquals("1.2.0", UpdateChecker.fromJson(json, "WINDOWS", "https://site", "1.0.0").getVersion());
        assertEquals(null, UpdateChecker.fromJson(JSON.replace("1.2.0", "yeni"), "WINDOWS", "https://site", "1.0.0"));
    }
}
