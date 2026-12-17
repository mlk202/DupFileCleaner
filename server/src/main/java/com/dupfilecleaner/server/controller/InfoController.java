package com.dupfilecleaner.server.controller;

import com.dupfilecleaner.server.dto.DownloadsResponse;
import org.springframework.beans.factory.annotation.Value;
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
    private final String androidUrl;
    private final String version;

    public InfoController(@Value("${app.downloads.windows}") String windowsUrl,
                          @Value("${app.downloads.mac}") String macUrl,
                          @Value("${app.downloads.android}") String androidUrl,
                          @Value("${app.version}") String version) {
        this.windowsUrl = windowsUrl;
        this.macUrl = macUrl;
        this.androidUrl = androidUrl;
        this.version = version;
    }

    @GetMapping("/downloads")
    public DownloadsResponse downloads() {
        return new DownloadsResponse(windowsUrl, macUrl, androidUrl, version);
    }

    /** Sunucunun ayakta olup olmadığını kontrol etmek için (Render da bunu kullanır). */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
