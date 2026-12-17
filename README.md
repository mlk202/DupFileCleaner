<p align="center">
  <img src="docs/img/logo.svg" width="88" alt="DupFileCleaner logosu">
</p>

<h1 align="center">DupFileCleaner</h1>

<p align="center">
  Bilgisayardaki ve telefondaki kopya dosyaları <b>içeriğe bakarak</b> bulan ve güvenle temizleyen uygulama.<br>
  <a href="https://dupfilecleaner.onrender.com"><b>dupfilecleaner.onrender.com</b></a>
  ·
  <a href="https://github.com/mlk202/DupFileCleaner/releases/latest">İndir</a>
</p>

<p align="center">
  <a href="https://github.com/mlk202">Melike Çelen</a> ve <a href="https://github.com/alperen101">Ahmet Alperen Doğan</a> ·
  Software Design and Architecture dersi projesi
</p>

![DupFileCleaner web sitesi](docs/img/site.png)

## Özellikler

- **İçeriğe göre karşılaştırma:** Adı farklı olsa bile birebir aynı dosyaları bulur (SHA-256).
- **Hızlı tarama:** Dosyalar boyut, ilk 64 KB ve tam içerik olmak üzere üç adımda elenir. Tamamı okunan dosya genellikle toplamın %1'inden azdır.
- **Güvenli silme:** Silinenler Windows'ta Geri Dönüşüm Kutusu'na, Mac'te Çöp Sepeti'ne, Android'de uygulamanın çöp kutusuna gider. Sistem klasörleri taranmaz ve her gruptan en az bir dosya her zaman kalır.
- **Üç platform, tek çekirdek:** Windows, Mac ve Android uygulamaları aynı `core` modülünü kullanır.
- **Web paneli:** Tüm cihazlarda ne kadar yer açıldığı tek bir panelde görünür. Siteye dosya bilgisi gitmez, sadece sayılar gider.

## Mimari

```
 Masaüstü (JavaFX)      Android         Web sitesi
        │                  │                 │
        └──── core ────────┘                 │
     (tarama, kopya bulma, silme)            │
              │                              │
              └────── REST API (JSON) ───────┤
                                             ▼
                        Sunucu (Spring Boot): Controller → Service → Repository → PostgreSQL
```

Kullanılan tasarım desenleri: **Facade, Chain of Responsibility, Strategy, Factory, Command, Observer, Builder, Repository.**
Ayrıntılar, UML diyagramları ve SOLID prensipleri için [docs/MIMARI.md](docs/MIMARI.md).

## Proje yapısı

| Klasör | İçerik |
|---|---|
| `core/` | Ortak iş mantığı (dış kütüphane yok) ve JUnit testleri |
| `server/` | Spring Boot REST API ve web sitesi |
| `desktop/` | JavaFX masaüstü uygulaması (Windows, Mac) |
| `android/` | Android uygulaması |
| `scripts/` | Windows/Mac paketleme ve demo dosya scriptleri |
| `docs/` | Mimari, kurulum ve sunum dökümanları |

## Hızlı başlangıç

Java 17 veya daha yenisi gerekir.

```bash
./gradlew test               # testleri çalıştır
./gradlew :server:bootRun    # siteyi başlat → http://localhost:8080
./gradlew :desktop:run       # masaüstü uygulamasını aç
```

Windows'ta `./gradlew` yerine `gradlew.bat` yazın. Android uygulaması için `android/` klasörünü Android Studio ile açın.

Kurulum, internete yayınlama ve paketleme adımları: [docs/KURULUM.md](docs/KURULUM.md)

## Dökümanlar

- [Kurulum ve yayınlama kılavuzu](docs/KURULUM.md)
- [Mimari ve tasarım desenleri](docs/MIMARI.md)
- [Sunum notları](docs/SUNUM_NOTLARI.md)
