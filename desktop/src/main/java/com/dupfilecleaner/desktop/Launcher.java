package com.dupfilecleaner.desktop;

/**
 * Programın başlangıç noktası.
 * JavaFX, Application'dan türeyen sınıf doğrudan main olarak paketlendiğinde
 * hata verebildiği için ayrı bir Launcher sınıfı kullanıyoruz (yaygın bir çözüm).
 */
public class Launcher {

    public static void main(String[] args) {
        DesktopApp.main(args);
    }
}
