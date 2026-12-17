# Kurulum ve Derleme

## Gereksinimler

- **JDK 17 veya daha yenisi** (paketleme için `jpackage` JDK ile birlikte gelir)
- Android uygulaması için **Android Studio**

Gradle'ı ayrıca kurmaya gerek yoktur; projedeki `gradlew` / `gradlew.bat` gerekli sürümü kendisi indirir.
Windows'ta aşağıdaki komutlarda `./gradlew` yerine `gradlew.bat` (PowerShell'de `.\gradlew.bat`) yazın.

## Çalıştırma

```bash
./gradlew test                # core ve sunucu testleri
./gradlew :server:bootRun     # site ve API → http://localhost:8080
./gradlew :desktop:run        # masaüstü uygulaması
```

Masaüstü uygulamasının bağlandığı sunucu adresi giriş ekranındaki **Gelişmiş** bölümünden değiştirilebilir
(yerel sunucu için `http://localhost:8080`).

**Android:** Android Studio'da `android/` klasörünü açın ve emülatörde ya da telefonda çalıştırın.
Emülatörden bilgisayardaki yerel sunucuya `http://10.0.2.2:8080` adresiyle ulaşılır.

**Deneme verisi (Windows):** `scripts\demo-dosyalari-olustur.bat` Masaüstü'nde içinde kopyalar olan bir `DupDemo` klasörü oluşturur.

## Paketleme

| Platform | Komut | Çıktı |
|---|---|---|
| Windows | `scripts\package-windows.bat` | `dist\DupFileCleaner-Windows.zip` (Java gömülü) |
| Mac (bir Mac üzerinde) | `./scripts/package-mac.sh` | `dist-mac/DupFileCleaner-Mac.dmg` (Java gömülü) |
| Android | Android Studio → Build → Build APK(s) | `android/app/build/outputs/apk/debug/app-debug.apk` |

Paketler kullanıcıya GitHub Releases üzerinden dağıtılır. Mac paketi Apple tarafından imzalı olmadığı için
ilk açılışta **Sistem Ayarları → Gizlilik ve Güvenlik → Yine de Aç** gerekir.

## Yayınlama

Sunucu Docker imajı olarak çalışır (`Dockerfile`). [Render](https://render.com) için hazır bir Blueprint
dosyası vardır (`render.yaml`): Render'da **New → Blueprint** ile repo seçildiğinde web servisi ve
PostgreSQL veritabanı otomatik kurulur. `main` dalına yapılan her gönderim siteyi otomatik günceller.

## Ayarlar (ortam değişkenleri)

| Değişken | Varsayılan | Açıklama |
|---|---|---|
| `PORT` | `8080` | Sunucunun dinlediği port |
| `DATABASE_URL` | (yok) | `postgresql://...` biçiminde veritabanı adresi. Verilmezse dosya tabanlı H2 kullanılır. |
| `DOWNLOAD_WINDOWS_URL` | `/downloads/DupFileCleaner-Windows.zip` | Sitedeki Windows indirme bağlantısı |
| `DOWNLOAD_MAC_URL` | `/downloads/DupFileCleaner-Mac.dmg` | Sitedeki Mac indirme bağlantısı |
| `DOWNLOAD_ANDROID_URL` | `/downloads/DupFileCleaner.apk` | Sitedeki Android indirme bağlantısı |

İndirme bağlantısı sitenin kendi `/downloads/` klasörünü gösteriyorsa ve dosya orada yoksa, sitedeki buton "Yakında" olarak görünür.

Uygulamaların varsayılan sunucu adresi:
`desktop/.../util/AppConfig.java` (`DEFAULT_SERVER_URL`) ve `android/app/src/main/res/values/strings.xml` (`default_server_url`).
