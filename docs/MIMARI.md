# DupFileCleaner: Mimari ve Tasarım

Bu döküman sistemin nasıl tasarlandığını, hangi tasarım desenlerinin nerede ve neden kullanıldığını anlatır.
Diyagramlar [Mermaid](https://mermaid.js.org) ile yazıldı; GitHub'da otomatik olarak çizilir.

## 1. Genel mimari

Sistem üç katmandan oluşur: **istemciler** (masaüstü, Android, tarayıcı), **sunucu** (Spring Boot) ve **veritabanı**.
Masaüstü ve Android istemcileri iş mantığını kendileri yazmaz; ikisi de aynı **core** modülünü kullanır.

```mermaid
flowchart TB
    subgraph Istemciler["İstemciler (kullanıcının cihazı)"]
        D["Masaüstü uygulaması<br/>JavaFX"]
        A["Android uygulaması"]
        W["Web sitesi<br/>HTML / CSS / JS"]
    end
    C["core modülü<br/>tarama, kopya bulma, silme"]
    D --> C
    A --> C

    subgraph Sunucu["Sunucu (Render üzerinde)"]
        CT["Controller katmanı<br/>REST API"]
        SV["Service katmanı<br/>iş kuralları"]
        RP["Repository katmanı<br/>Spring Data JPA"]
        CT --> SV --> RP
    end
    DB[("PostgreSQL")]
    RP --> DB

    D -- "HTTPS + JSON<br/>(sadece sayılar)" --> CT
    A -- "HTTPS + JSON" --> CT
    W -- "fetch()" --> CT
```

**Önemli tasarım kararı: dosyalar cihazdan çıkmaz.** Tarama ve silme tamamen kullanıcının cihazında yapılır.
Sunucuya yalnızca özet sayılar gönderilir (kaç dosya tarandı, kaç kopya silindi, ne kadar yer açıldı).
Bu hem gizliliği korur hem de yüzlerce GB'lık dosyayı internete yüklemek gibi imkansız bir işi ortadan kaldırır.

**Neden bir web sitesi tek başına yetmiyor?** Tarayıcılar, güvenlik nedeniyle sitelerin kullanıcının
diskini taramasına ve dosya silmesine izin vermez. Bu yüzden asıl işi kurulan uygulamalar yapar;
site ise hesap, indirme ve istatistik paneli için kullanılır. CCleaner ve Dropbox gibi ürünler de aynı modeli kullanır.

## 2. Modüller

| Modül | Bağımlılık | Sorumluluk |
|---|---|---|
| `core` | Yok (sadece Java standart kütüphanesi) | Tarama, kopya bulma, tutulacak dosyayı seçme, silme, geri alma, API istemcisi |
| `desktop` | `core`, JavaFX | Masaüstü arayüzü, Windows Geri Dönüşüm Kutusu entegrasyonu |
| `android/app` | `core`, AndroidX | Android arayüzü, depolama izinleri |
| `server` | Spring Boot (core'a bağlı değil) | Kullanıcılar, oturumlar, raporlar, web sayfaları |

`core` hiçbir dış kütüphaneye bağlı olmadığı ve Java 8 API'leriyle sınırlı kaldığı için
hem masaüstünde hem Android'de değişiklik yapılmadan çalışır.
Sunucu core'a bağlı değildir; istemcilerle sadece REST API (JSON) üzerinden konuşur.

## 3. Core modülü sınıf diyagramı

```mermaid
classDiagram
    direction LR

    class DupFileCleaner {
        <<Facade>>
        -TrashStrategy trash
        -CommandHistory history
        +scan(options, hash, keep, listener) ScanResult
        +clean(groups, selected) CleanResult
        +cancel()
        +canUndo() boolean
        +undoLast() Command
        +emptyTrash() long
    }

    class FileScanner {
        +collect() List~FileEntry~
    }

    class DuplicateFinder {
        -DuplicateFilterStep chain
        +find(files, listener, cancelled) List~DuplicateGroup~
    }

    class DuplicateFilterStep {
        <<abstract>>
        -DuplicateFilterStep next
        +then(next) DuplicateFilterStep
        +process(groups) List~CandidateGroup~
        #keyOf(file) String*
    }
    class SizeFilterStep
    class PartialHashFilterStep
    class FullHashFilterStep
    DuplicateFilterStep <|-- SizeFilterStep
    DuplicateFilterStep <|-- PartialHashFilterStep
    DuplicateFilterStep <|-- FullHashFilterStep
    DuplicateFilterStep --> DuplicateFilterStep : next

    class HashStrategy {
        <<interface>>
        +hash(file, maxBytes) String
    }
    class Sha256HashStrategy
    class Md5HashStrategy
    HashStrategy <|.. Sha256HashStrategy
    HashStrategy <|.. Md5HashStrategy
    PartialHashFilterStep --> HashStrategy
    FullHashFilterStep --> HashStrategy

    class KeepStrategy {
        <<interface>>
        +chooseKeep(files) FileEntry
    }
    KeepStrategy <|.. KeepOldestStrategy
    KeepStrategy <|.. KeepNewestStrategy
    KeepStrategy <|.. KeepShortestPathStrategy

    class TrashStrategy {
        <<interface>>
        +moveToTrash(file) Path
        +supportsUndo() boolean
        +restore(trashed, original)
        +empty() long
    }
    class AppTrash
    class RecycleBinTrash {
        desktop modülünde
    }
    TrashStrategy <|.. AppTrash
    TrashStrategy <|.. RecycleBinTrash

    class Command {
        <<interface>>
        +execute()
        +canUndo() boolean
        +undo()
    }
    class DeleteCommand
    Command <|.. DeleteCommand
    DeleteCommand --> TrashStrategy
    CommandHistory o-- Command

    class ScanListener {
        <<interface Observer>>
        +onPhaseChanged(phase)
        +onProgress(done, total)
    }

    DupFileCleaner --> FileScanner
    DupFileCleaner --> DuplicateFinder
    DupFileCleaner --> CommandHistory
    DupFileCleaner --> TrashStrategy
    DupFileCleaner ..> KeepStrategy
    DupFileCleaner ..> ScanListener
    DuplicateFinder --> DuplicateFilterStep
```

## 4. Kopya bulma algoritması

Her dosyayı tamamen okuyup karşılaştırmak, büyük bir diskte saatler sürer. Bu yüzden dosyalar,
her biri bir öncekinden **daha pahalı ama daha kesin** olan adımlarla elenir:

| Adım | Sınıf | Maliyet | Mantık |
|---|---|---|---|
| 1 | `FileScanner` | Çok düşük | Klasörler dolaşılır; sistem klasörleri, gizli dosyalar ve kısayollar atlanır |
| 2 | `SizeFilterStep` | Sıfır (disk okunmaz) | Boyutu farklı iki dosya kesinlikle farklıdır |
| 3 | `PartialHashFilterStep` | Düşük (64 KB okunur) | Başlangıcı farklı iki dosya farklıdır |
| 4 | `FullHashFilterStep` | Yüksek (tüm dosya okunur) | SHA-256 parmak izi aynıysa dosyalar birebir aynıdır |

Her adımdan sonra grubunda tek kalan dosya elenir (kopyası yoksa kopya değildir).
Sonuç olarak tamamen okunan dosya sayısı genellikle toplamın %1'inden azdır.
64 KB'tan küçük dosyalar 3. adımda zaten tamamen okunduğu için 4. adımda tekrar okunmaz.

**Hash çakışması:** İki farklı dosyanın aynı SHA-256 değerini üretme ihtimali pratikte sıfırdır
(2^256 olasılık). Git ve Bitcoin gibi sistemler de bu varsayıma dayanır.

## 5. Bir tarama ve temizlik akışı (sıralama diyagramı)

```mermaid
sequenceDiagram
    actor K as Kullanıcı
    participant UI as MainView (JavaFX)
    participant F as DupFileCleaner (Facade)
    participant Ch as Eleme zinciri
    participant T as TrashStrategy
    participant API as ApiClient
    participant S as Sunucu

    K->>UI: "Taramayı başlat"
    UI->>F: scan(options, SHA-256, KeepOldest, listener)
    activate F
    F->>Ch: process(tüm dosyalar)
    loop her adımda
        Ch-->>UI: onProgress(done, total)  [Observer]
    end
    Ch-->>F: kopya grupları
    F->>F: her grupta KeepStrategy.chooseKeep()
    F-->>UI: ScanResult
    deactivate F
    UI-->>K: kopyalar tabloda, silinecekler işaretli

    K->>UI: "Seçilenleri sil" + onay
    UI->>F: clean(groups, selected)
    F->>F: her gruptan en az 1 dosya bırak
    F->>T: moveToTrash(dosya)  [DeleteCommand içinde]
    F-->>UI: CleanResult
    UI->>API: sendReport(sayılar)
    API->>S: POST /api/reports (Bearer token)
    S-->>API: 201 Created
    Note over S: Panel 10 sn içinde yeni sonucu gösterir
```

## 6. Tasarım desenleri

| Desen | Nerede | Neden kullanıldı |
|---|---|---|
| **Facade** | `core/DupFileCleaner` | Arayüzler 15+ sınıfın ayrıntısını bilmeden tek bir sınıfla çalışır. Masaüstü ve Android kodu kısa ve aynı kalır. |
| **Chain of Responsibility** | `core/detect/DuplicateFilterStep` ve alt sınıfları | Kopya bulma adımları birbirine zincirlenir; her adım işini yapıp sonucu sonrakine iletir. Yeni bir adım eklemek (ör. "dosya türüne göre") zinciri bozmaz. |
| **Template Method** | `DuplicateFilterStep.process()` | Gruplama, eleme ve ilerleme bildirme kodu ortak; alt sınıflar sadece `keyOf()` metodunu yazar. |
| **Strategy** | `HashStrategy` (SHA-256 / MD5) | Karşılaştırma algoritması tek bir yerden değiştirilebilir. Uygulamalar SHA-256 kullanır; kullanıcıyı ilgilendirmediği için ekranda seçenek olarak gösterilmez. |
| **Strategy** | `KeepStrategy` (en eski / en yeni / en kısa yol) | Hangi kopyanın kalacağı kuralı kullanıcıya bırakılır, kod değişmez. |
| **Strategy** | `TrashStrategy` (`AppTrash` / `RecycleBinTrash`) | Silinen dosyanın gideceği yer platforma göre değişir: Windows'ta Geri Dönüşüm Kutusu, Android'de uygulama çöp kutusu. |
| **Factory** | `HashStrategyFactory`, `KeepStrategyFactory` | Arayüz sadece ismi verir ("SHA-256"); doğru nesneyi fabrika üretir. |
| **Command** | `DeleteCommand`, `CommandHistory` | Silme işlemi nesne olarak saklanır; çöp kutusu destekliyorsa "Geri al" ile tersine çevrilir. |
| **Observer** | `ScanListener`, `DeleteListener` | Core tarama ve silme ilerlemesini bildirir, arayüz dinler (ilerleme çubukları, tablodaki satırın anında "Silindi" olması). Core, JavaFX veya Android hakkında hiçbir şey bilmez. |
| **Builder** | `ScanOptions.builder()` | Çok sayıda isteğe bağlı ayar okunaklı biçimde kurulur ve geçersiz ayar (klasör yok) baştan engellenir. |
| **Adapter** | Android `FileAdapter` | Dosya listesini RecyclerView'ın beklediği arayüze uyarlar. |
| **Repository** | `server/repository/*` | Veritabanı erişimi soyutlanır; SQL yazılmaz. H2'den PostgreSQL'e geçmek kod değiştirmez. |
| **DTO** | `server/dto/*` | Veritabanı nesneleri (şifre hash'i gibi) doğrudan dışarı verilmez. |
| **Dependency Injection** | Tüm Spring servisleri | Bağımlılıklar kurucu (constructor) ile verilir; sınıflar test edilebilir kalır. |

## 7. SOLID prensipleri

- **S: Tek sorumluluk.** `FileScanner` sadece dosya listeler, `DuplicateFinder` sadece kopya bulur, `DeleteCommand` sadece siler.
  Sunucuda Controller istek alır, Service karar verir, Repository veriye erişir.
- **O: Genişlemeye açık, değişikliğe kapalı.** Masaüstüne Geri Dönüşüm Kutusu desteği eklerken core'da
  tek satır değiştirmedik: `RecycleBinTrash` sınıfı `TrashStrategy`'yi uyguladı ve masaüstü modülüne eklendi.
- **L: Yerine geçebilme.** `AppTrash` ve `RecycleBinTrash` birbirinin yerine kullanılabilir; `DeleteCommand` farkı bilmez.
  Geri almayı desteklemeyen çöp kutusu bunu `supportsUndo()` ile açıkça bildirir.
- **I: Arayüz ayrımı.** `ScanListener` sadece iki metod içerir; arayüzler sadece ihtiyaç duydukları bildirimi alır.
- **D: Bağımlılığın tersine çevrilmesi.** `DupFileCleaner` somut sınıflara değil arayüzlere (`TrashStrategy`,
  `HashStrategy`, `KeepStrategy`, `ScanListener`) bağlıdır. Somut sınıfı dışarıdaki uygulama seçer.

## 8. Sunucu tasarımı

### Katmanlar

```mermaid
flowchart LR
    R["HTTP isteği"] --> I["AuthInterceptor<br/>token kontrolü"]
    I --> C["Controller<br/>AuthController, ReportController"]
    C --> S["Service<br/>AuthService, ReportService"]
    S --> Rp["Repository<br/>UserRepository, ..."]
    Rp --> DB[("Veritabanı")]
    C -. hata .-> E["GlobalExceptionHandler<br/>{ error: mesaj }"]
```

### Veritabanı (ER diyagramı)

```mermaid
erDiagram
    APP_USER ||--o{ AUTH_TOKEN : "oturumları"
    APP_USER ||--o{ SCAN_REPORT : "raporları"
    APP_USER ||--o{ PASSWORD_RESET_TOKEN : "sıfırlama bağlantıları"
    APP_USER {
        long id PK
        string username UK
        string email UK "eski hesaplarda boş olabilir"
        string password_hash "BCrypt"
        datetime created_at
    }
    PASSWORD_RESET_TOKEN {
        string token_hash PK "bağlantıdaki anahtarın SHA-256 özeti"
        long user_id FK
        datetime created_at
        datetime expires_at "30 dakika"
        boolean used
    }
    AUTH_TOKEN {
        string token PK "64 karakter rastgele"
        long user_id FK
        datetime created_at
    }
    SCAN_REPORT {
        long id PK
        long user_id FK
        string device_name
        string platform "WINDOWS, ANDROID..."
        int scanned_files
        int duplicate_groups
        int duplicate_files
        int deleted_files
        long freed_bytes
        long duration_ms
        datetime created_at
    }
```

### REST API

| Metod | Adres | Oturum | Açıklama |
|---|---|---|---|
| POST | `/api/auth/register` | Hayır | Kayıt (kullanıcı adı, e-posta, şifre); token döner |
| POST | `/api/auth/login` | Hayır | Kullanıcı adı ya da e-postayla giriş; token döner |
| POST | `/api/auth/forgot-password` | Hayır | Şifre sıfırlama bağlantısını e-postayla gönderir |
| POST | `/api/auth/reset-password` | Hayır | Bağlantıdaki anahtarla yeni şifre belirler |
| POST | `/api/auth/logout` | Evet | Token'ı geçersiz kılar |
| GET | `/api/me` | Evet | Giriş yapan kullanıcı |
| PUT | `/api/me/email` | Evet | Hesaba e-posta ekler/değiştirir (eski hesaplar için) |
| POST | `/api/reports` | Evet | Uygulamadan temizlik raporu |
| GET | `/api/reports` | Evet | Rapor geçmişi |
| GET | `/api/stats` | Evet | Toplamlar ve cihaz bazında özet |
| GET | `/api/downloads` | Hayır | İndirme bağlantıları |
| GET | `/api/health` | Hayır | Sunucu ayakta mı (Render kullanır) |

Hatalar her zaman aynı biçimde döner: `{"error": "Kullanıcı adı veya şifre hatalı"}`.

### Güvenlik

- Şifreler **BCrypt** ile tuzlanarak hash'lenir; veritabanı çalınsa bile şifreler okunamaz.
- Oturum anahtarı `SecureRandom` ile üretilen 256 bitlik rastgele değerdir.
- Korumalı adreslere token olmadan gelen istekler `AuthInterceptor` tarafından 401 ile reddedilir.
- Girdi doğrulama `@Valid` anotasyonlarıyla yapılır (kullanıcı adı uzunluğu, negatif sayı vb.).
- Panelde kullanıcıdan gelen metinler (cihaz adı) HTML'e yazılmadan önce kaçışlanır (XSS önlemi).
- **Şifre sıfırlama:** "Şifremi unuttum" formu, e-posta kayıtlı olsun olmasın aynı cevabı verir; böylece hangi
  adreslerin kayıtlı olduğu öğrenilemez. Bağlantıdaki anahtar 256 bit rastgeledir, veritabanında sadece SHA-256
  özeti tutulur, 30 dakika geçerlidir ve bir kez kullanılabilir. Aynı hesaba 2 dakikada en fazla bir e-posta gider.
  Şifre değişince hesabın bütün oturumları kapanır.
- **E-posta gönderimi:** Render'ın ücretsiz planı SMTP portlarını engellediği için e-postalar Brevo'nun HTTPS API'siyle
  gönderilir (`EmailService`). API anahtarı sadece Render'daki `BREVO_API_KEY` ortam değişkeninde durur.

## 9. Uygulamalardaki güvenlik kuralları

1. Varsayılan olarak sadece kişisel dosya türleri (fotoğraf, video, müzik, belge, arşiv) taranır (`FileTypes.PERSONAL`).
   Programlar ve oyunlar aynı dosyanın kopyalarına bilerek ihtiyaç duyar (.dll, .exe, veri paketleri); bunlar silinirse
   program bozulur. Kullanıcı isterse uyarıyı onaylayarak "Tüm dosya türleri" seçeneğini açabilir.
2. Sistem, oyun ve yedekleme klasörleri (Windows, Program Files, AppData, Steam, Epic Games, Dosya Geçmişi, Time Machine,
   Android/data...) hiç taranmaz.
   Ayrıca `ProtectedFolders` her klasöre girerken içine bakar: program dosyası (.exe, .dll), yazılım projesi
   (build.gradle, package.json, .git...), montaj/tasarım projesi (.prproj, .aep...) varsa ya da klasör bir uygulama
   paketi/kütüphanesi ise (.app, .photoslibrary...) o klasör ve altı taranmaz. Bu kopyalar bilerek tutulur; silinirse
   program, oyun ya da proje bozulur. İndirilenler ve Masaüstü klasörleri .exe kuralından muaftır.
   Ana klasöründe .exe olmayan oyunlar da tanınır: oyun motoru veri paketleri (.pak, .vpk, .assets, .bsa...),
   Unreal'ın Engine klasörü, Unity'nin "Oyun_Data" klasörü ve bin/Binaries/Win64 gibi alt klasörlerdeki .exe/.dll.
   Sürücü kökleri (C:\, D:\) bu kuraldan muaftır: Windows kökte pagefile.sys tuttuğu için "Tüm bilgisayar"
   taramasında sürücünün tamamı atlanmasın; altındaki klasörler yine tek tek kontrol edilir.
   1 KB'tan küçük dosyalar varsayılan olarak taranmaz: bunlar çoğunlukla programların ayar/işaret dosyalarıdır,
   silinmeleri yer açmaz ama programı bozabilir. Roaming, ASUS, Realtek gibi uygulama ayar ve donanım
   yardımcı programı klasörleri de atlanır.
   İçinde program ayar/kayıt dosyası (.ini, .cfg, .log, .db, .sqlite...) olan klasörler de program klasörü sayılır;
   Windows'un kişisel klasörlere koyduğu desktop.ini ve Thumbs.db bu kurala girmez. Kullanıcının ana klasörü
   ve Belgeler, Resimler gibi kişisel klasörler bu kurallardan muaftır, içlerindeki klasörler tek tek kontrol edilir.
3. Bir gruptaki tüm dosyalar seçilse bile en az biri yerinde bırakılır (`DupFileCleaner.clean`).
4. Tarama ile silme arasında değişen dosyaya dokunulmaz (boyut tekrar kontrol edilir).
5. Silinenler kalıcı olarak silinmez, çöp kutusuna gider. Android'de menüdeki "Çöp kutusu" ekranında silinen dosyalar
   listelenir; her biri tek tek eski yerine geri yüklenebilir ya da kalıcı silinebilir (eski yeri çöp kutusundaki
   `.meta` klasöründe saklanır, uygulama kapatılıp açılsa da kaybolmaz).
6. C: dışındaki sürücülerde (USB bellek gibi) Windows çöp kutusu olmayabileceği için kullanıcı ayrıca uyarılır.
7. Arayüz donmasın diye tarama, silme ve ağ istekleri arka plan thread'lerinde yapılır.

## 10. Güncelleme bildirimi

Uygulamalar açılırken arka planda siteye en son sürümü sorar (`GET /api/downloads` cevabındaki `version`).
Kendi sürümleri (`Version.CURRENT`) daha eskiyse masaüstünde üstte bir şerit, Android'de bir pencere çıkar.
Siteye ulaşılamazsa uygulama hiçbir şey göstermeden çalışmaya devam eder.

Güncelleme uygulamanın içinden yapılır (`UpdateDownloader`):
- **Windows:** "Güncelle"ye basınca yeni kurulum dosyası arka planda indirilir (ilerleme şeritte görünür), sessiz
  kurulum (`/VERYSILENT`) başlatılır ve program kapanır. Kurulum eski sürümün dosyalarını silip yenilerini koyar,
  bitince programı yeniden açar. Kullanıcı kurulum sihirbazı görmez; ayarlar ve çöp kutusu kullanıcı klasöründe
  durduğu için korunur.
- **Mac:** Yeni disk görüntüsü (.dmg) indirilir ve program kapanır. Küçük bir betik (`MacUpdater`) disk görüntüsünü
  açar, yeni `DupFileCleaner.app`'i önce eskisinin yanına kopyalar, sonra yer değiştirir (yarıda kalırsa eski sürüm
  bozulmaz) ve programı yeniden açar. Program kendi klasörüne yazamıyorsa disk görüntüsü Finder'da açılır,
  kullanıcı uygulamayı Uygulamalar klasörüne sürükler. Apple işlemcili (M1, M2...) ve Intel işlemcili Mac'ler için
  ayrı paket vardır; uygulama işlemcisine uygun olanı ister (`macUrl` / `macIntelUrl`).
- **Android:** Yeni .apk indirilir ve Android'in kurulum ekranı açılır (Android güvenlik gereği bu onayı her zaman
  kullanıcıya sorar). Uygulama aynı anahtarla imzalandığı için veriler korunur.
- İndirme olmazsa kullanıcıya tarayıcıdan indirme seçeneği sunulur.

Kurulum dosyaları GitHub Actions'ta üretilir: Android APK'sı Linux'ta, Mac paketleri Apple ve Intel işlemcili
Mac sunucularında. Sürüme ait release (ör. `v1.1.5`) yayınlanınca dosyalar ona otomatik eklenir; Windows kurulum
dosyası (`DupFileCleaner-Setup.exe`) Windows'ta `scripts/package-windows.bat` ile üretilip elle eklenir.

Sadece değişen kısmın indirildiği "fark güncellemesi" değerlendirildi; ancak uygulama kodu 1 MB'tan küçük,
paketin geri kalanı Java çalışma ortamı olduğu için getireceği karmaşıklığa değmeyeceğine karar verildi.

## 11. Testler

| Test | Ne doğrulanıyor |
|---|---|
| `findsExactDuplicatesOnly` | Sadece son byte'ı farklı olan dosya kopya sayılmıyor; gruplar ve boyutlar doğru |
| `keepStrategiesChooseCorrectFile` | Üç tutma stratejisi doğru dosyayı seçiyor |
| `cleanMovesToTrashAndUndoRestores` | Silinen dosya çöpe gidiyor, "Geri al" ile geri geliyor |
| `neverRemovesAllCopiesOfAFile` | Hepsi seçilse bile bir dosya kalıyor |
| `skipsSystemAndHiddenFolders` | Windows, node_modules, gizli klasörler taranmıyor |
| `scansOnlyPersonalFilesByDefault` | Program klasöründeki iki aynı .dll'ye dokunulmuyor, fotoğraf kopyası bulunuyor |
| `skipsGameFolders` | Steam, Riot Games, Epic Games klasörleri hiç taranmıyor |
| `skipsProgramAndProjectFolders` | Adı bilinmeyen oyun klasörü (.exe), kod projesi (build.gradle) ve Mac uygulaması korunuyor; İndirilenler'deki fotoğraf kopyası bulunuyor |
| `skipsGamesWithoutExeInMainFolder` | .exe'si alt klasörde olan (Unreal, bin/x64), Unity ve veri paketi kullanan oyunlar korunuyor; fotoğraf kopyası bulunuyor |
| `skipsFoldersWithProgramSettings` | .ini/.log bulunan program ayar klasörleri atlanıyor; desktop.ini ve Thumbs.db olan fotoğraf klasörü taranıyor |
| `trashListsFilesAndRestoresThemOneByOne` | Uygulama yeniden açılsa bile çöp kutusu dosyaları ve eski yerlerini listeliyor; dosyalar tek tek geri yükleniyor ya da kalıcı siliniyor |
| `emptyTrashFreesSpace` | Çöp boşaltılınca yer açılıyor ve geri alma kapanıyor |
| `trashWithoutUndoDisablesUndo` | Geri Dönüşüm Kutusu gibi geri alınamayan çöpte "Geri al" kapalı |
| `reportsProgressForEveryDeletedFile` | Silme sırasında her dosya için ilerleme bildirimi geliyor (1/3, 2/3, 3/3) |
| `UnitTests` | Bilinen SHA-256/MD5 değerleri, fabrikalar, JSON, biçimlendirme |
| `UpdateCheckerTest` | Sürüm karşılaştırma (1.10.0 > 1.9.2), yeni sürüm varsa doğru indirme bağlantısı, dosya yoksa uyarı çıkmaması, Mac'te işlemciye uygun paket |
| `ApiFlowTest` (sunucu) | Kayıt, rapor gönderme, istatistik; token'sız erişimin ve hatalı şifrenin reddi; girdi doğrulama |

Çalıştırmak için: `gradlew.bat test`
