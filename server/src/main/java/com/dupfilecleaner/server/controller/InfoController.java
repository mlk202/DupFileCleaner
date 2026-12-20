package com.dupfilecleaner.server.controller;

import com.dupfilecleaner.server.dto.DownloadsResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Herkese açık bilgiler: indirme bağlantıları ve sağlık kontrolü. */
@RestController
@RequestMapping("/api")
public class InfoController {

    private final String windowsUrl;
    private final String macUrl;
    private final String macIntelUrl;
    private final String androidUrl;
    private final String version;

    public InfoController(@Value("${app.downloads.windows}") String windowsUrl,
                          @Value("${app.downloads.mac}") String macUrl,
                          @Value("${app.downloads.mac-intel}") String macIntelUrl,
                          @Value("${app.downloads.android}") String androidUrl,
                          @Value("${app.version}") String version) {
        this.windowsUrl = windowsUrl;
        this.macUrl = macUrl;
        this.macIntelUrl = macIntelUrl;
        this.androidUrl = androidUrl;
        this.version = version.trim(); // panelden yapıştırırken sona eklenen boşluk/satır sonu sorun çıkarmasın
    }

    /**
     * İndirme bağlantıları. Dosya sitenin kendi downloads klasöründe olacaksa ve henüz
     * yüklenmemişse null döner; site o butonu "Yakında" olarak gösterir.
     * Dış bağlantılar (ör. GitHub Releases) olduğu gibi döner.
     */
    @GetMapping("/downloads")
    public DownloadsResponse downloads() {
        return new DownloadsResponse(available(windowsUrl), available(macUrl), available(macIntelUrl),
                available(androidUrl), version);
    }

    private static String available(String url) {
        if (url == null || url.isBlank()) return null;
        if (url.startsWith("/")) {
            return new ClassPathResource("static" + url).exists() ? url : null;
        }
        return url;
    }

    /** Sunucunun ayakta olup olmadığını kontrol etmek için (Render da bunu kullanır). */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
