package com.dupfilecleaner.core.update;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Yeni sürümün kurulum dosyasını (Windows: Setup.exe, Android: .apk) indirir.
 * Uygulama içinden tek tıkla güncelleme için kullanılır: kullanıcının tarayıcıya gidip
 * dosyayı kendisinin indirmesine gerek kalmaz.
 *
 * Dosya önce ".part" uzantısıyla indirilir, tamamlanınca asıl adına taşınır;
 * böylece yarım kalan bir indirme kurulmaya çalışılmaz.
 *
 * NOT: Ağ isteği yaptığı için arayüz thread'inde çağrılmamalıdır.
 */
public final class UpdateDownloader {

    /** İndirme ilerlemesi. total bilinmiyorsa -1 gelir. */
    public interface Progress {
        void onProgress(long done, long total);
    }

    private static final int TIMEOUT_MS = 60_000;
    private static final int MAX_REDIRECTS = 5;

    private UpdateDownloader() {
    }

    public static void download(String url, Path target, Progress progress) throws IOException {
        Files.createDirectories(target.toAbsolutePath().getParent());
        Path part = target.resolveSibling(target.getFileName() + ".part");

        HttpURLConnection conn = open(url);
        try {
            long total = conn.getContentLengthLong();
            InputStream in = conn.getInputStream();
            OutputStream out = Files.newOutputStream(part);
            try {
                byte[] buffer = new byte[64 * 1024];
                long done = 0;
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    done += read;
                    if (progress != null) progress.onProgress(done, total);
                }
                if (total > 0 && done != total) {
                    throw new IOException("İndirme yarım kaldı (" + done + "/" + total + " bayt)");
                }
            } finally {
                out.close();
                in.close();
            }
        } finally {
            conn.disconnect();
        }
        Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * GitHub "latest/download" adresi dosyanın asıl yerine yönlendirir (başka bir alan adına).
     * Yönlendirmeleri elle takip ediyoruz ki http/https arası geçişlerde de çalışsın.
     */
    private static HttpURLConnection open(String url) throws IOException {
        String current = url;
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            int code = conn.getResponseCode();
            if (code >= 300 && code < 400) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null) throw new IOException("Yönlendirme adresi yok");
                current = new URL(new URL(current), location).toString();
                continue;
            }
            if (code != HttpURLConnection.HTTP_OK) {
                conn.disconnect();
                throw new IOException("Sunucu " + code + " döndürdü");
            }
            return conn;
        }
        throw new IOException("Çok fazla yönlendirme");
    }
}
