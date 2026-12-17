# Sunum Notları

**Sunanlar:** Melike Çelen ve Ahmet Alperen Doğan

Yaklaşık **12-15 dakikalık** bir sunum için hazırlandı. Bölümler **Kişi A** ve **Kişi B** olarak ayrıldı;
kimin hangi bölümü anlatacağına birlikte karar verin.

---

## Sunumdan önce (15 dk önce)

1. Siteyi tarayıcıda açın (Render ücretsiz planda uyuyorsa uyanması ~1 dk sürer).
2. Kendi hesabınızla giriş yapıp **Panelim** sekmesini açık bırakın.
3. `scripts\demo-dosyalari-olustur.bat` ile Masaüstü'nde `DupDemo` klasörünü yeniden oluşturun.
4. Masaüstü uygulamasını açın, giriş yapılmış olsun, taranacak yer olarak sadece `DupDemo` seçili olsun.
5. Android emülatörünü açın, içine kopya fotoğrafları sürükleyin, uygulamaya giriş yapın.
6. Bir komut satırında `gradlew.bat test` çalıştırıp sonucu ekranda hazır tutun.
7. Geri Dönüşüm Kutusu'nu boşaltın (demoda dosyaların oraya düştüğünü göstereceksiniz).

---

## Akış

### 1. Problem (Kişi A, 1 dk)
> "Hepimizin bilgisayarında aynı fotoğrafın üç kopyası, iki kez indirilmiş videolar, 'yedek' klasörlerinde
> unutulmuş belgeler var. Dosya adları farklı olduğu için elle bulmak neredeyse imkansız.
> DupFileCleaner bu kopyaları dosya adına değil **içeriğe** bakarak buluyor ve güvenle temizliyor."

### 2. Neden site + uygulama? (Kişi A, 1 dk)
> "İlk fikrimiz sadece bir web sitesiydi. Ama tarayıcılar güvenlik nedeniyle sitelerin diskinizi
> taramasına ve dosya silmesine izin vermez; izin verseydi herhangi bir site dosyalarınızı silebilirdi.
> Bu yüzden CCleaner, Dropbox gibi gerçek ürünlerin modelini kullandık: asıl işi kurulan uygulama yapıyor,
> internetteki site ise hesap, indirme ve istatistik paneli sunuyor."

Burada `docs/MIMARI.md` içindeki genel mimari diyagramını gösterin.

### 3. Canlı demo: masaüstü (Kişi B, 3 dk)
1. Siteyi gösterin: ana sayfa, indirme butonları.
2. Masaüstü uygulamasında **Taramayı başlat**. İlerleme çubuğunun aşamaları gösterdiğine dikkat çekin
   ("Boyutlar karşılaştırılıyor", "Dosya başlangıçları karşılaştırılıyor"...).
3. Sonuç: **5 grup, 7 kopya, yaklaşık 26 MB**. Tabloda mavi "Kalacak" ve sarı-kahve "Kopya" yazılarını gösterin. Renkler her yerde aynı anlamda: mavi = kalan orijinal, sarı = kopya (logodaki mavi "D" ve sarı kopyası da bunu anlatıyor).
4. "Kopyalardan hangisi kalsın?" seçeneğini değiştirip tekrar tarayın, kalan dosyanın değiştiğini gösterin (Strategy deseni).
5. **Seçilenleri sil** deyin, onay penceresini okuyun.
6. Windows Geri Dönüşüm Kutusu'nu açıp dosyaların orada olduğunu gösterin.
7. Tarayıcıdaki panele geçin: birkaç saniye içinde yeni rapor görünür.

### 4. Canlı demo: Android (Kişi B, 1,5 dk)
1. Emülatörde **Telefonu tara**.
2. Kopyaları temizleyin, sonra **Geri al** deyin; dosyaların geri geldiğini gösterin.
3. Tekrar temizleyin. Panelde artık iki cihaz (bilgisayar ve telefon) görünür.

> "Telefondaki uygulama, masaüstündekiyle **aynı core kodunu** kullanıyor. Sadece ekranı farklı."

### 5. Kopyaları nasıl buluyoruz? (Kişi A, 2 dk)
Önce projenin gelişimini anlatın (GitHub'daki ilk commit'i gösterebilirsiniz):
> "İlk prototipimiz tek bir Java dosyasıydı: klasördeki **her** dosyanın SHA-256'sını alıp bir HashMap'te
> karşılaştırıyordu. Doğru çalışıyordu ama büyük bir diskte her dosyayı baştan sona okumak saatler sürer.
> Bu yüzden algoritmayı aşamalı bir elemeye çevirdik."

Sitedeki "Kopyaları nasıl buluyor?" bölümünü ya da `MIMARI.md` 4. bölümü gösterin.
> "Her dosyayı baştan sona okumak saatler sürer. Biz dosyaları üç adımda eliyoruz:
> önce boyut (diske hiç dokunmadan), sonra ilk 64 KB, en son tam SHA-256 parmak izi.
> Pahalı adıma sadece gerçekten şüpheli dosyalar kalıyor; tamamı okunan dosya genelde yüzde birden az.
> Bu adımları **Chain of Responsibility** deseniyle birbirine bağladık."

### 6. Tasarım desenleri ve mimari (Kişi A + B, 3 dk)
`MIMARI.md` içindeki sınıf diyagramını açın ve şu beş deseni anlatın (her biri ~30 sn):

| Desen | Söylenecek tek cümle |
|---|---|
| **Facade** | "Uygulamalar 15'ten fazla sınıfı bilmiyor, sadece `DupFileCleaner` ile konuşuyor." |
| **Strategy** | "Hash algoritması, kalacak dosya kuralı ve çöp kutusu birer strateji. Masaüstüne Geri Dönüşüm Kutusu eklerken core'da tek satır değiştirmedik." |
| **Chain of Responsibility** | "Boyut, ilk 64 KB ve tam hash adımları bir zincir; her adım eleyip sonrakine iletiyor." |
| **Command** | "Silme işlemi bir nesne; böylece Android'de geri alabiliyoruz." |
| **Observer** | "Core ilerlemeyi bildiriyor, JavaFX ve Android ekranları dinliyor. Core arayüzden habersiz." |

Sunucu için: "Controller, Service ve Repository katmanları; şifreler BCrypt ile, oturumlar token ile."

### 7. Güvenlik ve testler (Kişi B, 1,5 dk)
- Dosyalar cihazdan çıkmaz, siteye sadece sayılar gider.
- Sistem klasörleri taranmaz, her gruptan en az bir dosya kalır, silinenler çöp kutusuna gider.
- `gradlew.bat test` çıktısını gösterin: core ve sunucu testleri.
> "Örneğin bir testimiz, sadece **son byte'ı** farklı olan iki dosyanın kopya sayılmadığını doğruluyor."

### 8. Kapanış (Kişi A, 30 sn)
> "Özetle: tek bir core, iki platform, internette yayında bir site. Dosyalar cihazdan çıkmıyor,
> hiçbir şey onaysız silinmiyor. Teşekkürler, sorularınızı alabiliriz."

---

## Hocanın sorabileceği sorular

**Neden sadece web sitesi yapmadınız?**
Tarayıcılar güvenlik gereği sitelerin dosya sistemine erişmesine izin vermez. Bazı tarayıcılarda
kullanıcının seçtiği tek bir klasöre izin veren bir API var, ama tüm bilgisayarı taramak mümkün değil.
Bu yüzden işi kurulan uygulama yapıyor, site hesap ve panel sunuyor.

**İki farklı dosyanın hash'i aynı çıkabilir mi?**
SHA-256 için olasılık 2^256'da 1; evrendeki atom sayısından bile fazla bir sayı. Git ve Bitcoin de bu
varsayıma güveniyor. Ayrıca hash'ten önce boyutun ve ilk 64 KB'ın da aynı olması gerekiyor.

**Ekranda neden algoritma seçeneği yok?**
Kullanıcıyı ilgilendirmeyen bir teknik ayrıntı olduğu için. Uygulama her zaman SHA-256 kullanıyor. Ama kodda
algoritma `HashStrategy` arayüzünün arkasında; MD5 sınıfı da var ve testlerde kullanılıyor. Algoritmayı değiştirmek
için tek bir satır yeterli (Strategy deseni). MD5 kasıtlı saldırılara karşı zayıf, ama burada saldırgan yok;
kendi dosyalarımızı karşılaştırıyoruz.

**Dosya adına göre karşılaştırsanız olmaz mıydı?**
`tatil.jpg` ve `IMG_2041.jpg` aynı fotoğraf olabilir; `rapor.docx` adlı iki dosya farklı olabilir.
Ad güvenilir değil, içerik güvenilir.

**Kullanıcı yanlışlıkla önemli bir dosyayı silerse?**
Bilgisayarda Geri Dönüşüm Kutusu'na gider, oradan geri yüklenir. Telefonda uygulama içinden "Geri al" var.
Ayrıca bir gruptaki tüm dosyalar seçilse bile en az biri her zaman kalır.

**Bilgisayarda neden "Geri al" butonu yok?**
Java, Geri Dönüşüm Kutusu'na dosya gönderebiliyor ama oradan geri getiremiyor. Kullanıcı Windows'un
kendi "Geri yükle" özelliğini kullanıyor. Bunu `TrashStrategy.supportsUndo()` ile açıkça modelledik;
arayüz bu değere göre butonu gösteriyor ya da gizliyor.

**Sistem klasörlerini neden taramıyorsunuz?**
Windows ve programlar aynı dosyanın birden çok kopyasını bilerek tutar (ör. her programın kendi DLL'i).
Bunları silmek programları bozar. Gerçek ürünler de bu klasörleri hariç tutar.

**Büyük bir diskte ne kadar sürer?**
Testte yaklaşık 15.000 dosya 4 saniyede tarandı. Yüz binlerce dosyada süreyi belirleyen şey disk hızı;
eleme sayesinde dosyaların yalnızca küçük bir kısmı tamamen okunuyor. "1 MB'tan büyükler" seçeneği taramayı daha da hızlandırıyor.

**Şifreleri nasıl saklıyorsunuz?**
BCrypt ile tuzlanmış hash olarak. Veritabanı ele geçirilse bile şifre okunamaz. Giriş yapınca
`SecureRandom` ile 256 bitlik rastgele bir token üretiliyor; uygulamalar her istekte bunu gönderiyor.

**Siteye hangi veriler gidiyor?**
Sadece sayılar: cihaz adı, platform, taranan dosya sayısı, silinen kopya sayısı, açılan alan, süre.
Dosya adı, yolu ya da içeriği asla gönderilmiyor.

**Masaüstü ve Android aynı kodu nasıl kullanıyor?**
Core modülü sadece Java standart kütüphanesini kullanıyor ve Android'in desteklediği API'lerle sınırlı.
Android projesi core'u `settings.gradle` içinde `../core` olarak dahil ediyor; ayrı bir kopya yok.

**Arayüz tarama sırasında neden donmuyor?**
Tarama arka plan thread'inde çalışıyor (JavaFX'te `Task`, Android'de `ExecutorService`).
İlerleme Observer ile bildiriliyor ve ekran saniyede en fazla ~10 kez güncelleniyor.

**Yeni bir özellik eklemek isteseniz, örneğin benzer fotoğrafları bulmak?**
Zincire yeni bir adım (`DuplicateFilterStep` alt sınıfı) ya da yeni bir `HashStrategy` (ör. görsel benzerlik hash'i)
eklenir. Mevcut kod değişmez; bu Open/Closed prensibi.

**Veritabanı nedir, nerede?**
Yerelde dosya tabanlı H2, internette Render'ın ücretsiz PostgreSQL'i. Spring Data JPA (Repository deseni)
sayesinde ikisi arasında geçiş için kod değişmiyor, sadece bağlantı adresi değişiyor.

**Neden Spring Boot?**
Java ile REST API yazmanın en yaygın yolu; katmanlı mimariyi, dependency injection'ı ve doğrulamayı
hazır sunuyor. Sunucu tek bir jar olarak Docker içinde çalışıyor.

---

## Bir şey ters giderse

| Durum | Yapılacak |
|---|---|
| Site açılmıyor (internet yok) | Sunucuyu yerelde çalıştırın: `gradlew.bat :server:bootRun`. Uygulamalarda adresi `http://localhost:8080` (emülatörde `http://10.0.2.2:8080`) yapın. |
| Render çok yavaş | Uyanıyordur; 1 dk bekleyin. Sunum öncesi açmayı unutmayın. |
| Emülatör açılmıyor | Android bölümünü kod ve ekran görüntüleriyle anlatın; aynı core'u kullandığını vurgulayın. |
| Panelde rapor görünmüyor | "Yenile" için sayfayı yenileyin; uygulamada giriş yapılmış olduğundan emin olun (hesapsız modda rapor gitmez). |
| Demo klasöründe kopya kalmadı | `scripts\demo-dosyalari-olustur.bat` dosyasını tekrar çalıştırın. |
