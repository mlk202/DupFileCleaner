# DupFileCleaner

Bilgisayardaki ve telefondaki **kopya dosyaları içeriğe bakarak bulan** ve güvenle temizleyen sistem.

**Geliştirenler:** [Melike Çelen](https://github.com/mlk202) ve [Ahmet Alperen Doğan](https://github.com/alperen101)
Software Design and Architecture dersi projesi

**Site:** https://dupfilecleaner.onrender.com

| Parça | Teknoloji | Ne yapar |
|---|---|---|
| `core/` | Saf Java (dış kütüphane yok) | Tarama, kopya bulma, çöp kutusuna gönderme, geri alma. **Masaüstü ve Android aynı kodu kullanır.** |
| `server/` | Spring Boot + HTML/CSS/JS | İnternette yayında olan site: kayıt, giriş, indirme sayfası, istatistik paneli, REST API |
| `desktop/` | JavaFX | Windows (ve Mac/Linux) uygulaması: tüm bilgisayarı tarar |
| `android/` | Android (Java) | Telefon uygulaması: telefonun depolamasını tarar |

```
 ┌──────────────┐    ┌──────────────┐
 │  Masaüstü    │    │   Android    │      ← ikisi de core modülünü kullanır
 │  (JavaFX)    │    │   (Java)     │
 └──────┬───────┘    └──────┬───────┘
        │  REST API (JSON, sadece sayılar)
        ▼                   ▼
 ┌──────────────────────────────────┐     ┌──────────────┐
 │  Sunucu (Spring Boot)            │◄────│  Web sitesi  │  ← tarayıcıdan panel
 │  Controller → Service → Repository│     └──────────────┘
 └──────────────┬───────────────────┘
                ▼
         PostgreSQL / H2
```

Mimari ve tasarım desenlerinin açıklaması: **[docs/MIMARI.md](docs/MIMARI.md)**
Sunum akışı ve hocanın sorabileceği sorular: **[docs/SUNUM_NOTLARI.md](docs/SUNUM_NOTLARI.md)**

---

## Yapılacaklar listesi (sırayla)

| # | Adım | Tahmini süre |
|---|---|---|
| 1 | Programları kur | 30-60 dk (indirme) |
| 2 | Sunucuyu kendi bilgisayarında çalıştır | 10 dk |
| 3 | Masaüstü uygulamasını çalıştır | 5 dk |
| 4 | Android uygulamasını emülatörde çalıştır | 20-30 dk |
| 5 | Siteyi internete yayınla (GitHub + Render) | 20 dk |
| 6 | Site adresini uygulamalara yaz | 5 dk |
| 7 | Uygulamaları paketleyip siteye koy | 20 dk |
| 8 | Sunum provası | — |

> **İpucu:** 1. adımdaki indirmeler uzun sürdüğü için hepsini aynı anda başlatın.

---

## 1. Kurulacak programlar

1. **JDK 21** (Java): https://adoptium.net → "Temurin 21 LTS" → Windows .msi.
   Kurulumda **"Set JAVA_HOME variable"** seçeneğini mutlaka açın.
   Kontrol: yeni bir komut satırı (cmd) açıp `java -version` yazın → `21` görmelisiniz.
2. **Android Studio**: https://developer.android.com/studio (Android SDK ve emülatör içinde gelir).
3. **Git**: https://git-scm.com
4. **IntelliJ IDEA Community** (isteğe bağlı ama tavsiye edilir, kodu okumak/çalıştırmak için): https://www.jetbrains.com/idea/download
5. Hesaplar: **GitHub** (github.com) ve **Render** (render.com → GitHub hesabıyla giriş yapın).

---

## 2. Sunucuyu (siteyi) kendi bilgisayarında çalıştır

Proje klasöründe komut satırı açın (klasörde adres çubuğuna `cmd` yazıp Enter):

```bat
gradlew.bat :server:bootRun
```

İlk çalıştırmada gerekli kütüphaneler indirilir (birkaç dakika). `Started ServerApplication` yazısını görünce
tarayıcıda **http://localhost:8080** adresini açın → site açılır. Kayıt olup panele girebilirsiniz.

Testleri çalıştırmak için (sunumda göstermek için güzel):

```bat
gradlew.bat test
```

> IntelliJ ile: proje klasörünü **Open** ile açın, `server/src/main/java/.../ServerApplication.java` dosyasındaki yeşil ▶ butonuna basın.

---

## 3. Masaüstü uygulamasını çalıştır

Sunucu açıkken **ikinci bir** komut satırında:

```bat
gradlew.bat :desktop:run
```

Giriş ekranında **"Gelişmiş"** bölümünü açıp sunucu adresini `http://localhost:8080` yapın, sonra kayıt olun / giriş yapın.

**Deneme dosyaları:** `scripts\demo-dosyalari-olustur.bat` dosyasına çift tıklayın. Masaüstünde `DupDemo` klasörü oluşur
(5 grup, 7 kopya, ~26 MB). Uygulamada **"Klasör ekle"** ile bu klasörü seçip tarayın.

> Ev klasörünüzün tamamını veya "Tüm bilgisayar"ı taramak da güvenlidir: sistem klasörleri atlanır, hiçbir şey
> sizin onayınız olmadan silinmez ve silinenler Windows Geri Dönüşüm Kutusu'na gider (oradan geri yüklenebilir).

---

## 4. Android uygulamasını emülatörde çalıştır

1. Android Studio → **Open** → projedeki **`android`** klasörünü seçin (ana klasörü değil).
2. Gradle senkronizasyonunun bitmesini bekleyin (alt çubukta ilerler, ilk sefer uzun sürer).
   "Upgrade Android Gradle Plugin" önerisi çıkarsa şimdilik **"Remind me later"** deyin.
3. Sağdaki **Device Manager** → **+** → **Create Virtual Device** → *Pixel 7* → önerilen sistem görüntüsü → Finish.
4. Üstteki yeşil **▶ (Run)** butonuna basın. Emülatör açılır ve uygulama kurulur.
5. Giriş ekranında sunucu adresi kutusuna: kendi bilgisayarınızdaki sunucu için **`http://10.0.2.2:8080`**
   (emülatörde `10.0.2.2` = sizin bilgisayarınız), internetteki site için Render adresiniz.
6. **Kopya dosya koymak:** Bilgisayarınızdan birkaç fotoğrafı (aynı fotoğrafın 2-3 kopyası dahil)
   emülatör penceresine **sürükleyip bırakın** → telefonun *Download* klasörüne gider.
   (İsterseniz `DupDemo` klasöründeki dosyaları sürükleyin.)
7. **"Telefonu tara"** → izin ekranında **"Tüm dosyalara erişime izin ver"** açın → geri dönüp tekrar **"Telefonu tara"**.

> **Bilgisayarınız emülatörü kaldırmazsa:** 8 GB RAM altı makinelerde yavaş olabilir. BIOS'ta sanallaştırma
> (Intel VT-x / AMD-V) kapalıysa emülatör açılmaz; bu durumda arkadaşınızın bilgisayarını deneyin.

---

## 5. Siteyi internete yayınla (GitHub + Render)

### 5a. Kodu GitHub'a yükle
GitHub'da yeni bir repo oluşturun (ör. `dupfilecleaner`, **Public** veya Private fark etmez). Sonra proje klasöründe:

```bat
git init
git add .
git commit -m "DupFileCleaner ilk surum"
git branch -M main
git remote add origin https://github.com/KULLANICI_ADINIZ/dupfilecleaner.git
git push -u origin main
```

### 5b. Render'da yayınla
1. https://dashboard.render.com → **New** → **Blueprint**.
2. GitHub reponuzu seçin → Render, projedeki `render.yaml` dosyasını okuyup **site + ücretsiz PostgreSQL**'i kendisi kurar.
3. **Apply** deyin. İlk derleme 5-10 dakika sürer (Logs sekmesinden izleyebilirsiniz).
4. Bitince adresiniz görünür: ör. `https://dupfilecleaner.onrender.com` (isim alınmışsa sonuna ek gelir, ör. `dupfilecleaner-ab12`).

> **Önemli — ücretsiz planın davranışı:** 15 dakika kimse girmezse site uyur; sonraki ilk açılış ~1 dakika sürer.
> **Sunumdan 5 dakika önce siteyi tarayıcıda açın** ki uyanık olsun. Ücretsiz veritabanı 30 gün geçerlidir.

---

## 6. Site adresini uygulamalara yaz

Render adresinizi aldıktan sonra iki dosyada varsayılan adresi değiştirin (yoksa kullanıcı her seferinde elle yazmak zorunda kalır):

- `desktop/src/main/java/com/dupfilecleaner/desktop/util/AppConfig.java` → `DEFAULT_SERVER_URL`
- `android/app/src/main/res/values/strings.xml` → `default_server_url`

---

## 7. Uygulamaları paketleyip siteye koy

### Windows uygulaması
```bat
scripts\package-windows.bat
```
Sonuç: `dist\DupFileCleaner\DupFileCleaner.exe` (Java gömülü, çift tıklayınca açılır) ve `dist\DupFileCleaner-Windows.zip`.

### Android APK
Android Studio → **Build** → **Build App Bundle(s) / APK(s)** → **Build APK(s)**.
Sonuç: `android\app\build\outputs\apk\debug\app-debug.apk` → adını **`DupFileCleaner.apk`** yapın.

### Mac uygulaması (bir Mac üzerinde)
Mac paketi sadece bir Mac'te üretilebilir. Mac'te:

1. **JDK 21** kurun: https://adoptium.net → "Temurin 21 LTS" → **macOS .pkg** (Apple çipli Mac'ler için aarch64, Intel için x64).
2. **Terminal**'i açıp şunları sırayla yazın:
   ```bash
   cd Desktop
   git clone https://github.com/mlk202/DupFileCleaner.git
   cd DupFileCleaner
   ./scripts/package-mac.sh
   ```
   (`git` yoksa Mac kurmayı önerir, kabul edin.)
3. Sonuç: `dist-mac/DupFileCleaner-Mac.dmg`. Açıp **DupFileCleaner**'ı **Applications** klasörüne sürükleyin.
4. İlk açılışta "geliştirici doğrulanamadı" uyarısı çıkarsa: **Sistem Ayarları → Gizlilik ve Güvenlik** → aşağıda
   DupFileCleaner için **Yine de Aç**. (Uygulama Apple tarafından imzalanmadığı için bu uyarı normaldir.)

Sadece denemek için paketlemeden de çalıştırabilirsiniz: `./gradlew :desktop:run`

### Siteye koymak
**Kolay yol (APK için):** Dosyayı `server/src/main/resources/static/downloads/` klasörüne koyup GitHub'a push edin.
Render otomatik yeniden yayınlar.

**Windows zip'i ve Mac dmg'si için (büyük dosyalar):** GitHub'da reponuz → **Releases** → **Create a new release** →
zip'i, dmg'yi (ve APK'yı) sürükleyip yayınlayın. Dosyaya sağ tıklayıp bağlantı adresini kopyalayın. Render → servisiniz →
**Environment** → `DOWNLOAD_WINDOWS_URL`, `DOWNLOAD_MAC_URL` (ve `DOWNLOAD_ANDROID_URL`) değerlerine bu linkleri yazın → **Save**.

---

## 8. Sunum günü kontrol listesi

- [ ] Siteyi 5 dk önce aç (uyansın), kendi hesabınla giriş yap, paneli bir sekmede açık bırak
- [ ] `DupDemo` klasörünü yeniden oluştur (`scripts\demo-dosyalari-olustur.bat`)
- [ ] Emülatörü önceden aç, içine kopya fotoğrafları sürükle, uygulamaya giriş yap
- [ ] Masaüstü uygulamasında giriş yapılmış olsun
- [ ] İnternet giderse B planı: sunucuyu `gradlew.bat :server:bootRun` ile yerelde çalıştır, adresleri `localhost:8080` / `10.0.2.2:8080` yap
- [ ] `gradlew.bat test` çıktısını göstermeye hazır ol

Ayrıntılı sunum akışı: [docs/SUNUM_NOTLARI.md](docs/SUNUM_NOTLARI.md)

---

## 9. İsteğe bağlı: sitenin hiç uyumaması ve Google'da çıkması

İkisi de kod gerektirmez; siteyi Render'a yükledikten sonra yapılır.

### Site hiç uyumasın (UptimeRobot, 5 dk)
Render'ın ücretsiz sitesi 15 dakika kimse girmezse uyur. Siteyi düzenli olarak açan ücretsiz bir servisle bu engellenir.

1. https://uptimerobot.com adresinde ücretsiz hesap açın.
2. **New monitor** → tür: **HTTP(s)**.
3. URL: `https://SITENIZ.onrender.com/api/health`, kontrol aralığı: **5 veya 10 dakika**.
4. **Create monitor**. Artık site sürekli uyanık kalır (Render'ın aylık 750 saatlik ücretsiz kotası tek site için yeterli).

### Google'da çıksın (Google Search Console, 10 dk)
1. https://search.google.com/search-console adresine Google hesabınızla girin.
2. **Mülk ekle** → **URL ön eki** → `https://SITENIZ.onrender.com/` yazın.
3. Doğrulama yöntemi olarak **HTML etiketi**'ni seçin. Size `<meta name="google-site-verification" content="...">` gibi bir satır verir.
4. Bu satırı `server/src/main/resources/static/index.html` dosyasında `<title>` satırının hemen altına yapıştırın,
   GitHub'a gönderin (`git add .`, `git commit -m "Google dogrulama"`, `git push`). Render siteyi kendisi günceller.
5. Birkaç dakika sonra Search Console'da **Doğrula**'ya basın.
6. Üstteki arama kutusuna ana sayfa adresinizi yazıp **Dizine eklenmesini iste** deyin.

Google'ın siteyi listelemesi birkaç gün ile birkaç hafta sürebilir. "DupFileCleaner" diye aratınca çıkması beklenir;
"kopya dosya silme" gibi genel aramalarda üst sıralara çıkmak yeni bir site için gerçekçi değildir.

---

## Sorun giderme

| Sorun | Çözüm |
|---|---|
| `'java' is not recognized` | JDK kurulu değil veya kurulumdan sonra cmd'yi kapatıp açmadınız. |
| `gradlew.bat` çok uzun bekliyor | İlk çalıştırmada Gradle ve kütüphaneler iniyor (normal, bir kez olur). |
| `Port 8080 was already in use` | Sunucu zaten açık. Diğer pencereyi kapatın. |
| Uygulama "Sunucuya bağlanılamadı" diyor | Adres doğru mu? Render uyuyorsa 1 dk bekleyip tekrar deneyin. |
| Android "Telefonu tara" bir şey bulmuyor | Dosya erişim iznini açtınız mı? Kopya dosyaları emülatöre sürüklediniz mi? |
| Emülatörde `localhost` çalışmıyor | Emülatörde bilgisayarınız `10.0.2.2`'dir, `localhost` emülatörün kendisidir. |
| `jpackage` bulunamadı | JDK 21 kurulu ve `JAVA_HOME` ayarlı olmalı (1. adım). |
| Render derlemesi hata veriyor | Logs sekmesindeki ilk kırmızı satırı bize gönderin. |

## Klasör yapısı

```
dupfilecleaner/
├── core/          Ortak iş mantığı + JUnit testleri
├── server/        Spring Boot: API + site (src/main/resources/static)
├── desktop/       JavaFX masaüstü uygulaması
├── android/       Android Studio projesi (core'u ../core'dan kullanır)
├── scripts/       Windows paketleme ve demo dosya scriptleri
├── docs/          Mimari ve sunum notları
├── Dockerfile     Sunucunun Docker imajı (Render kullanır)
└── render.yaml    Render kurulum dosyası
```
