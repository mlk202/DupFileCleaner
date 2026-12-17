package com.dupfilecleaner.server.dto;

/** İndirme sayfasındaki bağlantılar. */
public record DownloadsResponse(String windowsUrl, String androidUrl, String version) {
}
