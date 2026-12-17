package com.dupfilecleaner.server.dto;

/** İndirme sayfasındaki bağlantılar. */
public record DownloadsResponse(String windowsUrl, String macUrl, String androidUrl, String version) {
}
