package com.dupfilecleaner.core;

import com.dupfilecleaner.core.api.Json;
import com.dupfilecleaner.core.api.ScanReport;
import com.dupfilecleaner.core.hash.HashStrategyFactory;
import com.dupfilecleaner.core.hash.Md5HashStrategy;
import com.dupfilecleaner.core.hash.Sha256HashStrategy;
import com.dupfilecleaner.core.keep.KeepNewestStrategy;
import com.dupfilecleaner.core.keep.KeepStrategyFactory;
import com.dupfilecleaner.core.model.ScanOptions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Küçük parçaların tek tek testleri. */
class UnitTests {

    @Test
    void sha256OfKnownText() throws Exception {
        Path f = Files.createTempFile("dfc", ".txt");
        try {
            Files.write(f, "abc".getBytes(StandardCharsets.UTF_8));
            assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                    new Sha256HashStrategy().hash(f, -1));
            assertEquals("900150983cd24fb0d6963f7d28e17f72", new Md5HashStrategy().hash(f, -1));
            // Sadece ilk 2 byte ("ab") okunursa farklı sonuç çıkmalı
            assertEquals("187ef4436122d1cc2f40dc2b92f0eba0", new Md5HashStrategy().hash(f, 2));
        } finally {
            Files.deleteIfExists(f);
        }
    }

    @Test
    void factoriesCreateRightTypes() {
        assertTrue(HashStrategyFactory.create("md5") instanceof Md5HashStrategy);
        assertTrue(HashStrategyFactory.create("SHA-256") instanceof Sha256HashStrategy);
        assertTrue(KeepStrategyFactory.create(KeepStrategyFactory.NEWEST) instanceof KeepNewestStrategy);
        assertThrows(IllegalArgumentException.class, () -> HashStrategyFactory.create("xyz"));
    }

    @Test
    void scanOptionsRequiresRoot() {
        assertThrows(IllegalStateException.class, () -> ScanOptions.builder().build());
        ScanOptions o = ScanOptions.builder().addRoot("/tmp").build();
        assertTrue(o.isExcludedDirName("Program Files"));
        assertTrue(o.isExcludedDirName("WINDOWS"));
    }

    @Test
    void jsonRoundTrip() {
        String json = new Json().put("username", "ali \"veli\"").put("count", 5).toString();
        assertEquals("{\"username\":\"ali \\\"veli\\\"\",\"count\":5}", json);
        assertEquals("ali \"veli\"", Json.readString(json, "username"));
        assertEquals("abc123", Json.readString("{\"token\" : \"abc123\", \"x\":1}", "token"));

        ScanReport r = new ScanReport();
        r.deviceName = "Laptop";
        r.platform = "WINDOWS";
        r.freedBytes = 1024;
        assertTrue(r.toJson().contains("\"freedBytes\":1024"));
    }

    @Test
    void personalFileTypes() {
        ScanOptions personal = ScanOptions.builder().addRoot("/tmp").build();
        assertTrue(personal.isAllowedFile("Tatil.JPG"));
        assertTrue(personal.isAllowedFile("odev.docx"));
        assertTrue(!personal.isAllowedFile("engine.dll"));
        assertTrue(!personal.isAllowedFile("oyun.exe"));
        assertTrue(!personal.isAllowedFile("README"));
        ScanOptions all = ScanOptions.builder().addRoot("/tmp").allFileTypes(true).build();
        assertTrue(all.isAllowedFile("engine.dll"));
    }

    @Test
    void formatsBytes() {
        assertEquals("512 B", Format.bytes(512));
        assertEquals("1.5 KB", Format.bytes(1536));
        assertEquals("3.0 GB", Format.bytes(3L * 1024 * 1024 * 1024));
        assertEquals("1 dk 23 sn", Format.duration(83_500));
        assertEquals("1.234.567", Format.count(1_234_567));
    }
}
