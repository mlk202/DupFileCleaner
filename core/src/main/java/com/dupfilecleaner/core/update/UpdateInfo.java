package com.dupfilecleaner.core.update;

/** Yeni bir sürüm bulunduğunda: sürüm numarası ve indirme bağlantısı. */
public class UpdateInfo {

    private final String version;
    private final String downloadUrl;

    public UpdateInfo(String version, String downloadUrl) {
        this.version = version;
        this.downloadUrl = downloadUrl;
    }

    public String getVersion() {
        return version;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }
}
