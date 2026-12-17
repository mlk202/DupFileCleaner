package com.dupfilecleaner.core.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Kişisel dosya türleri: fotoğraf, video, müzik, belge, arşiv ve kurulum dosyaları.
 *
 * Programlar ve oyunlar çalışmak için aynı dosyanın birden çok kopyasını bilerek tutar
 * (.dll, .exe, oyun veri paketleri...). Bunlar silinirse program/oyun bozulur.
 * Bu yüzden varsayılan taramada sadece kullanıcının kendi oluşturduğu ya da indirdiği
 * dosya türlerine bakılır.
 */
public final class FileTypes {

    public static final Set<String> PERSONAL = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            // Fotoğraf ve görsel
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "heic", "heif", "tif", "tiff",
            "raw", "cr2", "cr3", "nef", "arw", "dng", "psd", "svg",
            // Video
            "mp4", "mov", "avi", "mkv", "wmv", "flv", "webm", "m4v", "3gp", "mts",
            // Müzik ve ses
            "mp3", "wav", "flac", "aac", "m4a", "ogg", "wma", "opus", "aiff",
            // Belge
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp",
            "txt", "rtf", "csv", "epub", "pages", "numbers", "key",
            // Arşiv ve kurulum dosyaları (İndirilenler'de en sık biriken kopyalar)
            "zip", "rar", "7z", "iso", "msi", "dmg", "apk"
    )));

    private FileTypes() {
    }

    /** "Tatil.JPG" -> "jpg"; uzantı yoksa boş metin. */
    public static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) return "";
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
