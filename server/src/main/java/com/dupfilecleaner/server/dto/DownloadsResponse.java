package com.dupfilecleaner.server.dto;

/**
 * İndirme sayfasındaki bağlantılar.
 * macUrl: Apple işlemcili Mac'ler (M1, M2...), macIntelUrl: Intel işlemcili Mac'ler.
 */
public record DownloadsResponse(String windowsUrl, String macUrl, String macIntelUrl, String androidUrl,
                                String version) {
}
