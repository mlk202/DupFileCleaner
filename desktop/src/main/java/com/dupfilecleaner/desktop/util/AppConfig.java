package com.dupfilecleaner.desktop.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Uygulama ayarlarını kullanıcının bilgisayarında saklar:
 *   ~/.dupfilecleaner/config.properties  (sunucu adresi, kullanıcı adı, oturum token'ı)
 *   ~/.dupfilecleaner/trash/             (Geri Dönüşüm Kutusu yoksa kullanılan uygulama çöp kutusu)
 */
public class AppConfig {

    /**
     * SİTENİZİN ADRESİ. Render'a yükledikten sonra buraya kendi adresinizi yazın
     * (ör. "https://dupfilecleaner.onrender.com"). Giriş ekranından da değiştirilebilir.
     */
    public static final String DEFAULT_SERVER_URL = "https://dupfilecleaner.onrender.com";

    private static final Path HOME = Paths.get(System.getProperty("user.home"), ".dupfilecleaner");
    private static final Path FILE = HOME.resolve("config.properties");

    private final Properties props = new Properties();

    public static AppConfig load() {
        AppConfig c = new AppConfig();
        if (Files.exists(FILE)) {
            try (InputStream in = Files.newInputStream(FILE)) {
                c.props.load(in);
            } catch (IOException e) {
                // bozuk ayar dosyası: varsayılanlarla devam
            }
        }
        return c;
    }

    /** Sistem çöp kutusu kullanılamazsa (ör. bazı Linux'lar) uygulamanın kendi çöp kutusu. */
    public Path getTrashDir() {
        return HOME.resolve("trash");
    }

    public String getServerUrl() {
        return props.getProperty("serverUrl", DEFAULT_SERVER_URL);
    }

    public String getUsername() {
        return props.getProperty("username");
    }

    public String getToken() {
        return props.getProperty("token");
    }

    public void saveSession(String serverUrl, String username, String token) {
        props.setProperty("serverUrl", serverUrl);
        props.setProperty("username", username);
        props.setProperty("token", token);
        save();
    }

    public void saveServerUrl(String serverUrl) {
        props.setProperty("serverUrl", serverUrl);
        save();
    }

    public void clearSession() {
        props.remove("token");
        save();
    }

    private void save() {
        try {
            Files.createDirectories(HOME);
            try (OutputStream out = Files.newOutputStream(FILE)) {
                props.store(out, "DupFileCleaner ayarlari");
            }
        } catch (IOException e) {
            // ayar kaydedilemedi: uygulama yine çalışır, sadece bir dahaki açılışta hatırlamaz
        }
    }
}
