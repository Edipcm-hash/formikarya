# Formikarya 2.0 — “Yaşayan Saha”

**Ürün, deneyim, teknik mimari ve arayüz dönüşüm planı**

> Durum: Plan önerisi · 27 Aralık 2026  
> Baz alınan sürüm: **v1.4.0**, commit `0c49406` (`main` temiz)  
> Bu belge uygulama değil, 2.0 için karar ve teslim planıdır. Tahminler üç kişilik çekirdek ekip (Android/Compose, simülasyon/motor, grafik/3B) + yarı zamanlı ürün/QA varsayımıyla verilmiştir.

> İlgili belge: [v2.0 yapay zekâ promptunun bağımsız incelemesi](formikarya-2.0-prompt-review.md). Oradaki düzeltmelerle ekosistem ve sinematik fikirleri bu planın v1.5 ve 2.0 fazlarına yerleştirilmiştir.

> Uygulama kapsamı ve fikir kaynakları: [Formikarya 2.0 kapsam sözleşmesi](formikarya-2.0-kapsam-sozlesmesi.md).

---

## 0. Yönetici özeti

Formikarya v1.4, altı tür kolonisinin birey, kuluçka, yuva, besin, hava ve diplomasi simülasyonunu gerçekten çalıştıran, iki dilde, çevrimdışı ve özgün görsel dilli bir gözlem uygulamasıdır. Bu güçlü temel üzerine 2.0, “daha çok özellik” değil **daha büyük bir dünyayı daha sakin ve daha inandırıcı hissettiren yeni bir ürün kabuğu** olmalıdır.

2.0'ın tek cümlesi:

> **1 km²'lik canlı bir orman tabanında, 24 koloninin gündelik hayatını izle; uzaktan uygarlıkları, yakından tek bir karıncanın adımını gör.**

Bunun için dört yapısal atılım gerekir:

1. **Dünya ve motor:** altı kolonili tek ölçekli modelden, 1 km² makro arazi + çok katmanlı (LOD) 24 kolonili simülasyona geçiş.
2. **Görsel motor:** canlı dünyada Compose Canvas'ın korunması, fakat yuvalar için gerçek GPU tabanlı **3B Nest Lens** (Filament) ve sinematik kamera için ayrı bir yönetmen katmanı.
3. **Arayüz:** dört sekme + ayrı tam ekran modal alışkanlığından; **sahne öncelikli, üç ana alanlı (Saha / Atlas / Defter), tek elle kullanılabilir** yeni bilgi mimarisine geçiş.
4. **Etkileşim ve anlatı:** ikili düşmanlık sayaçlarından; **bellek, ihtiyaç, niyet ve koalisyon** katmanlı ilişki zekâsına; ham olay listesinden sinematik bölümler ve kaynaklı saha defterine geçiş.

**Önerilen sürüm stratejisi:** 2.0'a kozmetik bir güncelleme gibi yaklaşmamak. Önce `v1.5` taban sağlığı sürümü (modülerleşme, navigasyon, snapshot sınırı, CI), ardından 2.0 alfa/beta/RC. Toplam **~22–26 hafta** üç kişilik ekip; tek geliştiriciyle 9–12 ay.

### “4× etkileşim zekâsı” nasıl ele alınmalı?

“4× zekâ” ölçülebilir bir büyüklük değildir. Onu pazarlama vaadi yapmak yerine **dört karar katmanı** olarak tanımlamayı öneriyorum:

| Katman | v1.3/v1.4'te | 2.0'da |
|:--|:--|:--|
| Algı | Giriş mesafesi + sabit eşikler | İzci keşfi, kaynak kokusu, komşu hareketliliği, mevsimsel görüş |
| Bellek | Son temas / son sürtüşme tick'i | Olay belleği (yağma, ihanet, yardım), zamanla çürüyen güven ve kin |
| Niyet | Eşik aşılınca olasılıkla savaş | Açlık, büyüme, güvenlik ve fırsatı tartan plan seçimi |
| Koalisyon | Yalnızca ikili çatışma | Üçlü ittifak, arabuluculuk, ortak baskın, ateşkesi reddetme |

Bu dört katman, “%400 zekâ” iddiasından daha dürüsttür; test edilebilir, gözlemlenebilir ve oyuncuya “neden böyle yaptı?” diye açıklanabilir. “4×” ifadesi ürün dilinde **kullanılmamalı**; istenirse “Dört Katmanlı Karar Modeli” denmeli.

---

## 1. v1.4 denetimi

### 1.1 Sayısal envanter

| Boyut | Bugün |
|:--|:--|
| Modüller | `:core:domain`, `:core:simulation`, `:core:data`, `:app` |
| Ana kod | ~12.000 satır Kotlin (app ~6.100, domain ~3.100, simülasyon ~2.000, veri ~850) |
| En büyük dosyalar | `LiveObserverScreen.kt` **1.759 satır**; `SimulationEngine.kt` 851; `LiveWorldArt.kt` 506; `NestGrid.kt` 487; `SimulationStateCodec.kt` 473 |
| Test | **95 / 95** (84 JVM + 11 emülatör instrumentasyonu) |
| Lint | 0 hata; app 28, data 8 uyarı |
| Android | minSdk 26, target/compileSdk 36, Kotlin 2.1, Compose BOM 2025.05, AGP 8.13 |
| Release | İmzalı APK ~12,96 MB; R8/küçültme kapalı; baseline profile yok |
| Dünya | 6 tür = 6 koloni, 60×40 saha, 200×120 yuva ızgarası, 48 odak birey/koloni |
| Görsel | Compose Canvas + önceden üretilen bitmap'ler; 4 fazlı 160 px gait sprite'ları |
| Ses | Tek sentetik 6 sn'lik çırcır böceği WAV'ı, `MediaPlayer` ile döngü |
| Veri | Tek GZIP snapshot BLOB'u + olay/tarihçe jurnali; özel ikili kodek v2; Room şema v1 |
| İçerik | 2.234 kayıt arşivi; kullanıcıya gösterilen “ilginç” havuz **32** not |
| Arayüz | Tek Activity; 4 alt sekme; detay ve canlı dünya koşullu tam ekran katmanlar |
| Platform | Ağ yok, offline-first; foreground service; WorkManager; TR/EN |

### 1.2 İyi kurulmuş temeller

- **Katman ayrımı doğru:** domain saf Kotlin, simülasyon ayrı, veri kodeği ayrı, UI ayrı. Determinizm, RNG, fingerprint ve offline batch test edilmiş.
- **Model derinliği:** birey/rol/görev, kuluçka kohortları, yuva hücreleri, feromon, hastalık, savaş, beslenme, komşuluk etkileşimi aynı dünyada.
- **Çevrimdışı ve hesapsız:** gizlilik dostu, ağ bağımlılığı yok, gerçek deterministik tohum.
- **Özgün tasarım dili:** sıcak kâğıt + koyu toprak paleti, serif başlıklar, “saha defteri” anlatısı; jenerik oyun arayüzü değil.
- **Dokümantasyon kültürü:** mimari, veri modeli, tick algoritması, sürüm notları ve QA kayıtları kodla birlikte yaşıyor.
- **Güçlü test tabanı:** saf mantık için hızlı JVM testleri, emülatörde Compose/Room testleri; bozuk kayıt reddi, aynı tohum aynı sonuç, 180 günlük koşu.
- **v1.4'ün yeni duyusal dokunuşları:** gait döngüsü, besin bırakma, yuvaya uzun basma, çırcır fonu; hepsi küçük, geri alınabilir deneyler.

### 1.3 Yapısal borç ve 2.0'ı doğrudan engelleyen noktalar

| # | Bulgu | Kanıt | 2.0'a etkisi |
|:--|:--|:--|:--|
| A1 | **Altı koloni ve tür başına tek yuva koda gömülü** | `LiveWorldGeometry.siteX/siteY` sabit 6 dizi; `WorldInitializer.starters` 6 tür anahtarlı; `SceneColony.index` hem tür hem site indeksi | Aynı türden ikinci koloni bugünkü sahnede çakışır; “24 koloni” için kimlik/yerleşim yeniden modeli zorunlu |
| A2 | **Tek ölçekli, tur-temelli motor** | 60×40 saha, 200×120 yuva, 48 odak birey; `dailyWorld` tüm koloniler; tek RNG akışı | 24 koloni × 6 tür detayı cpu'yu katlar; uzaktaki koloniler için özet/LOD yok |
| A3 | **Monolit canlı ekran** | `LiveObserverScreen` 1.759 satır; çizim, jest, panel, inspector, ilişkiler, kamera, tema renkleri aynı dosyada; 59 gömülü `Color(0x…)` | Yeni IA, tablet/erişilebilirlik ve ekip paralelliği zorlaşır; her değişiklik regresyon riski |
| A4 | **Durum yönetimi mutability'ye dayalı** | `SimulationController` aynı mutable `WorldState`'i `revision` ile yayınlıyor; ekranlar canlı nesneyi okuyor | 24 koloni, arka plan hesapları ve UI okuması arasında yarış riski; snapshot/geri alma ve test güvenilirliği zor |
| A5 | **2B bitmap renderer** | `LiveWorldArt` Canvas + önceden üretilen yuva sprite'ları; 3B veya derinlik tamponu yok | Gerçek 3B yuva için ayrı GPU hattı gerekir; Canvas'a daha fazla detay eklemek ölçeklenmez |
| A6 | **Tek snapshot + yıkıcı migration** | `simulation_snapshot` tek satır GZIP BLOB; `RoomDatabase.Builder…fallbackToDestructiveMigration(dropAllTables = true)` | 2.0'da şema değişince kullanıcı dünyası silinir; bu kabul edilemez. Parçalı snapshot ve göç testi zorunlu |
| A7 | **Ölçüm ve otomasyon açığı** | Gerçek cihazda FPS/pil yok; Macrobenchmark/baseline profile yok; repoda CI iş akışı yok | 24 koloni + 3B + ses üst üste binince performans sürprizi; her PR'da regresyon yok |
| A8 | **Bildirim/arka plan garantisi zayıf** | 3 dk'lık not zincirleme WorkManager işi; Doze geciktirebilir; foreground service özel kullanım türü | “Her 3 dakikada bildirim” vaadi tutulamaz; plan hem dürüst bir vaat hem opt-in ritim yönetimi gerektirir |
| A9 | **Besin bırakma denetimsiz** | `FoodOffering` sınırsız kuyruk; günde toplam sınır yok; UI tarafı snapshot'ı tetiklemek için 650 ms'lik dört `sceneBump` kullanıyor | Bakım/yenileme dengesi ve adalet; hızlı dokunuşlar ekosistemi bozabilir; düşük hızda geri bildirim gecikir |
| A10 | **Tema ve içerik borcu** | `Theme.kt` jenerik sistem serif/sans; canlı ekranın hard-coded renkleri; ilginç not havuzu 32, tekrarlı; kaynak bağlantısı yok | 2.0 ciddi görsel kimlik değişimi istiyor; içerik “3 dakikada bir yeni” ritmini 1 saatten sonra tekrarlar |
| A11 | **Erişilebilirlik ve form faktörü kapsamı dar** | 1080×2340 emülatör dışı doğrulama yok; TalkBack, 200% font, reduced-motion, yatay/katlanabilir testi yok | Yeni sinematik arayüz erişilebilirlik için baştan tasarlanmalı; sonradan yama pahalı |
| A12 | **Test piramidi dengesiz** | 84 JVM'ye karşılık 11 instrumentation; altın görüntü yok; fuzz/property/perf yok | UI redesign ve 3B geri dönüşleri yalnız sezgisel test edilir |

### 1.4 Zaman, bellek ve pil gerçekliği

- 3600×'te 20 Hz = saniyede 20 tam simülasyon adımı. Bu altı koloni için emülatörde çalışıyor; **gerçek cihazda pil/ısı ölçülmemiş**.
- 8 saatlik 3600× çevrimdışı yakalama 576.000 tick'tir ve cihaz süresi bilinmiyor. Koloni sayısı 4 katına çıkarsa naif yaklaşımla bu süre ve pil tüketimi de katlanır.
- Canlı ekranda 60 FPS hedefleniyor; sprite üretimi 120 × 160 px kare (~13 MB ham bitmap) ve manzara/yuva katmanları ayrı. 3B eklendiğinde bellek bütçesi yeniden çizilmeli.
- **Karar:** 2.0, performansı özellikten sonra ölçülecek bir şey değil, tasarım girdisi saymalı. Bütçeler §7.2'de.

---

## 2. Ürün vizyonu ve ilkeler

### 2.1 Deneyim ilkeleri

1. **Derinlik bir yakınlaştırma sürekliliğidir.** Uzakta bir orman tabanı ve 24 ışık noktası; orta mesafede bir koloni mahallesi; yakında yuvalar; en yakında bir karıncanın anteninin soluk alışı. Kullanıcı “mod değiştirmez”, sadece yaklaşır.
2. **Sessiz teknoloji.** Bildirim, rozet, seri, puan, görev yok. Heyecan veriden gelir; arayüz geri çekilir.
3. **Her hareket gerçek bir durumdan türer.** Dekoratif rastgele yürüyüş yalnızca “nefes alma” payı olabilir. Taşıma, bakım, kazı, devriye, çatışma ve kaçış motor durumundan okunur.
4. **Dürüst bilim.** Her iddianın güven düzeyi ve kaynağı vardır; “stilize soyutlama” etiketi görünür kalır. “4× zekâ” gibi ölçülemeyen sıfatlar kullanılmaz.
5. **Bakım isteğe bağlıdır.** Besin bırakma birinci sınıf bir araçtır ama dünya onsuz da yaşayabilmelidir. Kullanıcı “Tanrı” değil, sabırlı bir bahçıvan/saha gözlemcisidir.
6. **Dayanıklılık bir özelliktir.** Dünya, uçakta, pil tasarrufunda ve yıllar sonra da açılabilmeli.

### 2.2 Kime, hangi anlarda?

| An | Kullanıcı | 2.0 cevabı |
|:--|:--|:--|
| 30 saniyelik mola | “Ne var ne yok?” | Saha ekranı açılır; kameranın odaklandığı yuvanın bugünkü hikâyesi tek şeritte |
| 10 dakikalık oturum | “Bana bir şey göster.” | Yönetmen modu: gerçek olaylardan seçilmiş 3–5 dakikalık saha filminin canlı bölümleri |
| Uzun keşif | “Burayı anlamak istiyorum.” | Atlas, komşuluk ağı, kaynaklı defter, birey inceleme, 3B Nest Lens |
| Dönüş | “Neler kaçırdım?” | “Sen yokken” özeti: doğumlar, ilk temaslar, yeni yuvlar; bildirim değil, sabırlı bir mektup |

### 2.3 Kapsam dışı (2.0'da olmayacak)

- Rekabetçi oyunlaştırma, puan/başarımlar, günlük görevler, mağaza.
- Hesap, sosyal akış, sunucu, bulut zorunluluğu.
- Çok oyunculu dünyalar.
- Gerçekçi bilimsel simülasyon iddiası; bu bir gözlem simülasyonudur.
- Sonsuz tür ekleme; altı türü derinleştirmek, sayıyı çoğaltmaktan önce gelir.

---

## 3. 2.0 deneyim sütunları

### 3.1 “Living Ground” — 1 km²'lik saha ve koloni takımyıldızı

**Hedef:** 1 km × 1 km'lik tek bir orman tabanı; 4–6 mahalle (constellation), başlangıçta **24 olgun/yarı olgun koloni** (tür kullanımı: 6 tür × 4; her mahallede 4–6 yuva). Bir yuva çökebilir, kraliçe uçuşuyla yeni yuva kurulabilir; toplam nüfus 20–32 arasında dalgalanır.

- **Fiziksel ölçek:** dünya koordinatları metre cinsinden; 1 km = 1000 m. Saha dışı yok; yakınlaştıkça cm'ye inen bir LOD sürekliliği.
- **Arazi karakteri:** yosun sırtı, meşe kökü, taş duvar, dere kıyısı, çürük kütük, açık tohum düzlüğü. Bunlar dekor değil; nem, sıcaklık, besin ve yuva dağılımını etkileyen makro katmanlar.
- **Takımyıldızı haritası:** Uzak görünümde her koloni bir ışık düğümü; aralarındaki hatlar güven/savaş/ateşkes gösterir. Yakınlaşınca düğümler gerçek yuvalara, hatlar sınır devriyelerine açılır. “Galaksi kümesi” hissi ağın yoğunluğundan ve derinlikli hareketten gelir.
- **Anlatı:** her mahallenin doğal bir adı ve hafızası vardır (ör. “Eski Meşe Çevresi”, “Taş Duvarın Kuzeyi”); isimler tohumdan türetilir, kullanıcı yeniden adlandıramaz.
- **Kaos ≠ rastgelelik:** 24 koloni başlangıçta farklı yaş, büyüklük ve karakterde (ihtiyatlı, yayılmacı, sanatkâr gibi sıfatlar değil; sadece farklı eşik ve ihtiyaç profilleri).
- **Kabul kriterleri:** 24 koloni yüklenir; en az 4 mahalle; yakınlaştırmada birey seviyesine geçilir; 100 sim günü sonunda en az bir yuva kurulması/çökmesi gözlenir; tek kolonide tür tıkanması yok; 8 saatlik offline yakalama hedef bütçede tamamlanır.

### 3.2 Dört Katmanlı Karar Modeli — etkileşim zekâsı

**Hedef:** v1.3'ün çalışan ikili diplomasisini bozmadan dört katman eklemek.

| Katman | Temsil | Örnek davranış |
|:--|:--|:--|
| Algı | İzci yolları, koku izi, komşu girişine uzaklık, mevsim/gün | Kışın sınır devriyesi azalır; açlıktaki koloni daha cesur yiyecek arar |
| Bellek | Komşu başına son 20 olay, güven −1..+1, kin 0..1, korku 0..1 | Geçen sefer yağmalanan koloni aynı komşuya teklifinde daha temkinli |
| Niyet | İhtiyaçlar (açlık, nüfus, güvenlik) → {KEŞİF, PEKİŞTİRME, SAVUNMA, BASKIN, MÜZAKERE, GERİ ÇEKİLME} | Genç ve küçük koloni savaş değil keşif/büyüme seçer |
| Koalisyon | Mahalle içi 3+ taraflı ittifak/eş zamanlı ateşkes, arabuluculuk | İki komşusunun savaşında üçüncü koloni arabulucu olur; anlaşma tarafları için besin geçişi ya da sınır güvencesi |

- **Ölçülebilirlik:** “4×” yerine karar kalitesi göstergeleri: (a) aynı tohumda farklı strateji varyantlarının sonuçları; (b) olay çeşitliliği (en az 10 farklı diplomasi olayı türü); (c) bellek etkisi testi (yağmadan sonra saldırmama olasılığının anlamlı artışı); (d) tek yönlü istismarın engellenmesi; (e) savaş maliyetinin nüfusa yansıması.
- **Açıklanabilirlik:** İlişki kartında “Şu an neden?” satırı: “Yetersiz besin + geçen ay yağma → baskın niyeti yüksek.” Bu ekran, yapay zekâ hissini gerçek kılan en önemli arayüzdür.
- **Tuzak:** her çifti her tick pahalı bir planlayıcıyla puanlamak. Karar günlük/yönlü olay anlarında alınır; koloni başına `decisionClock` ve alt-akış RNG kullanılır; dünya determinizmi korunur.

### 3.3 Doğal hareket ve davranış

v1.4'te dört fazlı bacak döngüsü vardı. 2.0 bunu **gerçek davranışın gölgesi** yapmalı:

- **Yürüyüş:** gövde salınımı, duyargada çift taraflı otonom dalgalanma, baş yönü, hızlanma/yavaşlama, dönüş yayı; q-kraliçe gibi ağır canlılarda farklı tempo.
- **Görev eşlemesi:** taşıyan işçi daha yavaş ve yüklü; bakıcı larva odalarında; kazıcı toprak parçası taşır; izci yeni patikalar keşfeder; asker girişte yön değiştirir; alarm durumunda hızlanır.
- **Etkileşimler:** karşılaşmada anten teması, yemek paylaşımı (trofallaksi), ölü taşıma, çöp biriktirme, kazı toprağı atma; hepsi motor görevinden görsel fişe.
- **Kalabalık:** basit ayrışma/kuyruk; giriş ağzında trafik; feromon izi kullanımı; rastgele değil.
- **Sunum ve uygulama:** 2B saha için iskeletli 2.5B veya parça tabanlı alt-piksel animasyon; Nest Lens içinde GPU instancing + anatomik yürüyüş. Ortak `MotionState` (role, task, load, speed, energy, alert) arayüzü.
- **Kabul:** 10 davranış sınıfı canlı gözlemlenebilir; kayıt/inceleme rubriğinde biyolog olmayan 5 kullanıcı “canlı ve doğal” der; FPS bütçesi aşılmaz; motion sickness için “hareketi azalt” seçeneği.

### 3.4 Nest Lens — gerçek 3B yuva

**Hedef:** yuvaya uzun basınca açılan, gerçek derinliğe sahip, döndürülebilir, canlı 3B kesit. Bu bir “2.5D tiyatro dekoru” değil; `NestGrid`'in odaları ve tünelleri mesh'e dönüşür.

- **Sahne:** toprak katmanları (humus, kil, çakıl), besin rezerv odaları, kuluçka odası, kraliçe odası, giriş ağzından giren gün ışığı, nem sızıntısı, kök ve taş parçaları. Dış dünya yüzey olarak kısaltılmış gösterilir; ana odak yeraltıdır.
- **Kamera:** orbit (tek parmak sürükle), zoom (pinch), pan (iki parmak), **Kesit** kaydırıcısı (yüzeyden derine), “odaklan” (birey veya oda), “tünel takip” kamerası. Varsayılan: kitap açımı gibi hafif eğik 35° kesit. Yerçekimi yönü sabit; izleyici kaybolmaz.
- **Canlılık:** `NestGrid` kazı girdisi mesh'i büyütür; gerçek kohortlar/bireyler odalarda görünür; kraliçe, larva yığınları ve bakıcılar ayrı katmanlardadır. Dış yuva haritası ve Lens aynı durumdan okur.
- **Teknoloji önerisi:** **Filament (Google'ın PBR motoru)** Android'de Compose `AndroidView` içinde; mesh üretimi saf Kotlin + glTF/GLB; materyaller PBR, gölgelendirme için AGSL'ye gerek kalmadan standart Filament shaderleri; yoğunluk için alan derinliği/DOF yalnızca Lens'te. Alternatif: ham OpenGL ES 3.0 (daha fazla kontrol, daha yavaş geliştirme) veya Unity/Godot (motor yükü ve ARŞİV boyutu). **Önerim Filament + saf Kotlin mesh üretimi.**
- **Performans basamakları:** Focus yuva (tam 3B) / yakın yuva (azaltılmış gölge, düşük poly) / uzak (2B simge). Düşük donanımda “Derinlik: Düşük” ve Lens yerine geliştirilmiş parçacık/katman tabanlı görünüm.
- **Kabul:** altı tür için en az birer yuva prosedürel üretilir; kazı anında yeni oda belirir; orbit/zoom/kesit akıcı; referans orta seviye cihazda 30 FPS alt sınır, 60 hedef; Lens açıkken bellek tavanı aşılmaz; 20 aç/kapa sızıntısız.

### 3.5 Yönetmen modu ve “film tadında” anlatı

- **Canlı Yönetmen:** kamerayı gerçek olaylara göre yumuşak yönlendirir: doğan güneş, ilk yuva uçuşu, ilk temas, sınır sürtüşmesi, kraliçenin yumurtası, gece nöbeti. Kesme yok; yavaş pan, odak kaydırma, 24–48 saniyelik “çekimler”.
- **Bölümler:** `Sabah Işığı`, `Kuluçka Vardiyası`, `Sınırda Üç Gölge`, `Yağmurdan Önce`, `Ateşkes Gecesi`. Her bölüm gerçek `Timeline` olayından üretilir; kurgu bilgisi (ses, kamera) dekoratiftir, olay uydurulmaz.
- **Sinema dili:** opsiyonel sinema çubukları, vinyet, yavaş diyafram geçişi (alana göre), ateş böceği/bokeh, gün saati grade'i, hafif kamera nefesi. Varsayılan sakin; “Hareketi azalt”da hiç kamera çekimi yok.
- **Gelecek kaydı:** son ~60 saniyeyi düşük çözünürlüklü kareler olarak tutup “klip” olarak paylaşma (galeriye dışa aktarma, izinsiz yükleme yok). Bu P2; 2.0 çekirdeği değil.
- **Kabul:** hiçbir kullanıcı girdisi olmadan 3 dakikalık bir oturum akıcı bir bölüm sunar; kullanıcı dokununca yönetmen anında kullanıcı kontrolüne devreder; “Hareketi azalt”ta animasyon durur.

### 3.6 Duyusal tasarım: ses ve haptik

- **Ses mimarisi:** tek WAV döngüsü yerine, 48 kHz stereo, gapless **katmanlı gece yatağı**: yaprak hışırtısı, rüzgâr, uzak cırcır böcekleri, tencerede su damlası, seyrek baykuş, gündüz kuş uğultusu. 6–10 kanal, yumuşak crossfade; hava/mevsim/saat ve kamera moduna göre karışım.
- **Motor:** ön-render edilmiş 30–60 sn'lik döngüler + Media3/ExoPlayer veya düşük seviye AudioTrack mikser; listede yalnızca uygulama içi ses. Başka uygulama sesi çalıyorsa ses seviyesini kısma (`AudioFocus`), kulaklıkta daha geniş sahne.
- **İç/dış geçişi:** Nest Lens'e girince yüzey sesi boğuklaşır, yuva içi düşük uğultu ve tıklamalar öne gelir.
- **Haptik:** çok az; sadece besin bırakma onayı, lens açılışı ve kesit kaydırıcı eşiği. Titreşim kullanıcı ayarından kapatılabilir.
- **İçerik lisansı:** yalnızca özgün sentez veya CC0/ticari kullanıma açık kayıt; her varlığın `LICENSES.md` kaydı.
- **Kabul:** ses aç/kapat kalıcı; uygulama arka plana geçince/başka ses başlayınca düzgün duraklar; sessiz modda da deneyim tam; sesle bilgi taşıyan hiçbir kritik işlem yok.

### 3.7 Besin bırakma 2.0

v1.4'ün sezgisel “tür seç → haritaya dokun” akışı korunur; 2.0 onu **gerçek bir bakım aracı** yapar:

- **Tür ve miktar:** tohum (karbonhidrat+), bal özü (şeker), av (protein); miktar seçimi (fırsat / öğün / ziyafet). Her birinin kısa vadede farklı etkisi vardır (enerji, yumurta üretimi, asker gelişimi); sayısal etki kartta gösterilir.
- **Güvenlik:** günlük toplam sınır (ör. 3 öğün), aynı noktaya yığılma azaltımı, koloniye aşırı bağımlılık yaratmayan yeniden kullanım; kazara dokunmaya karşı iki adımlı seçim.
- **Görünür karşılık:** ilk izci, koku izi, yönelen işçiler, kalabalıklaşan giriş, zamanla tükenen nokta; tümü gerçek motor durumundan. v1.4'teki “hayalet toplayıcı” değil; `lastForagedPatchId` ve yönlendirilen bireyler ile senkronize.
- **Anlatı:** “Sen yokken” özetinde “bıraktığın av, Koloni #7'nin kış yavrularını %12 artırdı” gibi nedensel geri bildirim (yalnızca gerçek etki ölçümü varsa).
- **Etik:** Ayarlar'da “Bakım aracı” açıklaması; varsayılan açık, isteğe bağlı “Saf gözlem” modunda düğme gizlenir. Bu, gözlemci felsefesiyle tutarlılığı korur.

### 3.8 Saha Defteri — minik bilgi ve araştırma

- **İçerik hedefi:** 120–150 özenle seçilmiş, insan diline çevrilmiş, kaynaklı not; taksonomi/yazar satırları ile “ilginç” notları ayırmak. Kategoriler: mimari, sosyal hayat, zekâ, savunma, beslenme, tuhaf gerçekler, “bu dünyada ne görüyorum?”.
- **3 dakika ritmi — dürüst vaat:** uygulama ön planda/açıkken kart 180 saniyede yenilenir; bildirim için kullanıcı seçer: “3 dk (yalnızca uygulama açık/izinliyken)”, “15 dk (WorkManager)”, “Sadece sabah notu”. WorkManager'ın kesin 3 dk garantisi olmadığı Ayarlar'da açıkça yazılır. Uygulama kapalıyken 3 dk'lık bildirim vaadi verilmez.
- **Kaynak gösterimi:** kartta “Kaynak: Hölldobler & Wilson, The Ants (1990), s. …” gibi kaynak ve güven etiketi; bağlantı yalnızca offline notta URL, ağ yok.
- **Tekrar etmeme:** kart son gösterilen 20 notu ardışık göstermez; `interesting` havuzu cihazda karıştırılmış kuyruk (tohum + sürüm) ile tüketilir; 32 → 120 not olunca 3 dk'lık ritim ~6 saat tekrarsız olur.
- **“Neden bunu görüyorum?” köprüsü:** not, ekranda seçili olan tür/olayla ilişkiliyse öne çıkar (ör. yuva odasında bakıcı; not: trofallaksi). İlgisizse yine genel not. Bu, ansiklopedi değil rehber hissi verir.

### 3.9 Aklıma gelen ek öneriler (öncelik sırasıyla)

| Öneri | Neden | Faz |
|:--|:--|:--|
| **“Sen yokken” mektubu** | Geri dönüşte ham bildirim yerine anlamlı 5 maddelik özet; kaçırma hissini ve bildirim yükünü azaltır | 2.0 |
| **Saha Rozeti / posta kartı dışa aktarımı** | Ekran görüntüsü paylaşımı zaten var; temiz, çerçeveli bir “gözlem postası” oluşturmak için stüdyo benzeri bir mod (puan yok) | 2.1 |
| **Zaman atlama sonrası “özet bölüm”** | 8 saat offline dönüşte 15 saniyelik özet kartı; veri kaybı olmadan ne olduğunu anlatır | 2.0 |
| **Biyoakustik ipuçları** | Ses katmanları aynı zamanda ortam verisi taşır; ama görsel altyazı zorunlu | 2.1 |
| **Yatay tablet / katlanabilir iki panel** | Saha solda, defter/odak sağda; aynı içerik farklı form | 2.1 |
| **Zorluk/olay “anektodları”** | Dünyada her ay otomatik oluşan 3–4 cümlelik gerçek hikâye kartı (toplanan veriden, kurgusal değil) | 2.0 |
| **Hata bildirimi için yerel dışa aktarım .zip** | Destek olmadan hata ayıklamayı kolaylaştırır; gizlilik dostu | 1.5 |
| **Yeni tür ekleme** | 6 tür zaten güçlü; 2.0'da mevcut türlerin derinliği önce gelir | sonraki sürüm |

---

## 4. Yeni arayüz mimarisi

### 4.1 Bugünkü yapıdan neden ayrılmalı?

Bugün uygulama açılınca kullanıcı bir “kontrol paneli” görüyor: başlık, hız, saha kartı, koloni kartları, sekmeler. Gerçek ürün ise canlı dünya; o uluorta bir düğmenin arkasında saklı. Yeni yapının ana ilkesi:

> **Dünya ana ekrandır. Diğer her şey onun üzerine açılan saha gereçleridir.**

### 4.2 Hedef bilgi mimarisi

Üç birincil alan + bağlamsal araçlar:

| Alan | Rolü | İçerik |
|:--|:--|:--|
| **Saha** | Canlı dünya ve keşif | 1 km² arazi, 24 koloni, zaman/hava, kamera, yönetmen, besin aracı, birey/koloni inceleme yaprağı |
| **Atlas** | Koloniler ve türler | Takımyıldız haritası/listesi, koloni profili, ilişki ağı, tür dosyaları |
| **Defter** | Zaman ve bilgi | Zaman çizelgesi, günlük özet, ilginç notlar, “sen yokken” mektubu, arama |
| **Ayarlar** | Bağlamsal modal | Ses, bildirim ritmi, erişilebilirlik, dil, hız, veri/paylaşım/export, hakkında |

**Nest Lens** bir sekme değildir: Saha'da bir yuvanın üzerine uzun basılarak açılan tam ekran odak alanıdır. Kapatınca kamera aynı yere döner. **Koloniler** artık ayrı bir sekme değil, Atlas'ın ilk sekmesidir.

### 4.3 Telefon — Saha (varsayılan)

```text
┌──────────────────────────────┐
│ ●  SAHA   09:40 · 17°C   ⚙︎ │  ← ince, yarı saydam durum şeridi
│                              │
│      canlı 1 km² arazi       │
│   24 koloni · 6 tür ışığı    │
│   seçili koloni halkası      │
│                              │
│  ╭─ bugünün ipliği ───────╮  │
│  │ Kızıl Tepe sınıra indi │  │  ← tek satır gerçek olay
│  ╰────────────────────────╯  │
│                              │
│   [ Gez ][ İzle ][ Besin ][ İlişki ] │  ← araç rayı; seçili olan büyür
│                              │
│    1×    60×   3600×   ⏸      │  ← hız, ikincil yüzey
│  Saha      Atlas     Defter   │  ← 3 sekmeli alt navigasyon
└──────────────────────────────┘
```

- İlk açılış **kameranın son kaldığı yere** ve o koloninin son durumuna gelir; yükleme/çevrimdışı yakalama tam ekranı yalnız gerekince açılır.
- `Seçili karınca` bilgisi alttan kısa bir **inceleme yaprağı** olarak gelir; ekranın %60'ını kaplamaz. Yaprak yukarı sürüklenir; kapatmak için aşağı veya geri.
- `Komşuluk Defteri` bir tab değil, seçili koloninin yaprağındaki **İlişkiler** bölümü; haritadaki yaylar oradan odaklanır.
- Araç rayı dört niyeti ayırır: **Gez** (pan/zoom), **İzle** (yönetmen/film), **Besin** (bakım aracı), **İlişki** (yaylar + panel). “İlişki” modu ikinci bir zorunlu modal değil; yayları açar ve yaprağı aşağıda tutar.
- Alt navigasyon yalnızca üç hedef; yıkıcı bir “çıkış” yok.

### 4.4 Nest Lens — 3B yuva odak alanı

```text
┌──────────────────────────────┐
│ ‹   Kızıl Tepe               │
│     Formica rufa             │
│  ┌────────────────────────┐  │
│  │                        │  │
│  │   (gerçek 3B yuva)     │  │
│  │   odalar · tüneller    │  │
│  │   canlı larva/bakıcı   │  │
│  │                        │  │
│  └────────────────────────┘  │
│  Kesit  ─────●───────────      │  ← yüzeyden derine
│  [Orbit] [Odak] [Takip] [Kesit]│
│  Odak: Bakıcı  # 412          │
│  Yaş 38 gün · enerji %86      │
└──────────────────────────────┘
```

- Başlık ve tek satır birey kartı dışında arayüz yoktur; jestler: tek parmak orbit, pinch zoom, iki parmak pan, çift dokunma odak, uzun basma bireyi izle.
- Ölçek çubuğu ve derinlik işareti (cm) küçük, sol altta; istenirse kapatılabilir.
- Geri davranışı: önce odak/zoom geri alınır, sonra Lens kapanır. Sistem geri tuşu ve kenar jesti aynı hiyerarşiyi izler.

### 4.5 Atlas

- Üstte iki parçalı seçici: **Koloniler** / **Türler**. Altta arama ve sıralama: “yakınlık, nüfus, ilişki durumu, son değişim”.
- Koloniler görünümü: takımyıldızı haritası (küçük, etkileşimli) + kart listesi. Kart: tür ikonu, site adı, nüfus, günlük değişim, ilişki özeti, son olay.
- Bir karta dokununca **Koloni sayfası**: vitaller, nüfus grafiği, ilişkiler (neden etiketli), yuvalar (Nest Lens kısayolu), son olaylar, izlenen bireyler.
- Türler: mevcut tür dosyaları korunur; “güven etiketi” ve kaynaklar görünür; buradaki notlar artık Saha Defteri'ne bağlanır.

### 4.6 Defter

- Üç alt görünüm: **Akış** (kronolojik olaylar + günlük özet), **Sen yokken** (son oturumdan beri), **Notlar** (ilginç bilgiler, kaydedilenler, tür notları).
- Akış'ta olaylar tür ikonları/değil, anlamlı başlıklarla gruplanır: “Kızıl Tepe sınırı geçti”, “İlk yuva uçuşu”, “Üç koloni ateşkes masasında”.
- Her olay “neden” bağlantısıyla ilişki kartına/ilgili yuvaya atlar; derin bağlantı serbesttir.
- Notlar: 3 dakikalık otomatik ilerleme yalnızca **Notlar** ekranı görünürken ve kullanıcı isterse; kaydırma sırasında durur. Kaynak, kategori, “bu türle ilişkili” etiketi vardır.

### 4.7 Ayarlar

- Bölümler: **Deneyim** (dil, tema, hareketi azalt, haptik, ses yoğunluğu), **Bildirimler** (izin, ritim seçenekleri, sessiz saatler, günlük özet), **Dünya** (hız, simülasyon özeti), **Veri ve gizlilik** (otomatik kayıt sıklığı, dışa/içe aktar), **Hakkında** (kaynaklar, lisanslar, sürüm, “bu bir gözlem simülasyonudur”).
- Hız seçimi Saha'nın ikincil yüzeyinde de vardır; Ayarlar'da tekrar etmez.

### 4.8 Navigasyon ve geri yığını

Navigation Compose + type-safe hedefler kullanılmalı (2.0'da mini bir kendi router'ı yazmaya gerek yok):

```text
Field  ──longPress(nest)──▶ NestLens(colonyId)
  │
  ├──selectColony────────▶ ColonySheet / Atlas.Colony(id)
  ├──openNote────────────▶ Journal.Notes(noteId)
  └──settings────────────▶ Settings
Atlas  ──colony──────────▶ ColonyPage(id) ──openLens──▶ NestLens(id)
Journal ──event──────────▶ EventDetail(id) ──colony──▶ ColonyPage(id)
```

- Her hedef state'i `SavedStateHandle` ile korunur; süreç ölürse bile kamera, sekme, seçili koloni döner.
- Derin bağlantılar (`formikarya://colony/…`) 2.1; 2.0 için iç bağlantılar yeterli.

### 4.9 Duyusal tasarım sistemi

**Tasarım yönü: “Gece Toprağı ve Saha Defteri.”** Kâğıt üzerine not tutulan gündüz dünyası ile biyolüminesans gibi parlayan koyu canlı yüzey aynı kimliğin iki yüzü.

- **Renk:** mevcut palet korunur (`Paper #F3EDE0`, `Ink #1F211B`, `Soil #1C231A`, `Amber #E3AC56`, `Terracotta #B56243`, `Sage #8CA07D`) fakat tümü anlamlı **token**'lara taşınır: `bg/paper`, `bg/nightsoil`, `surface/field`, `text/primary`, `accent/amber`, `phase/truce` … Ekran dosyalarında ham `Color(0x…)` kalmaz. Koyu modda kâğıt ekranlar gerçekten ters çevrilmez; yalnızca krom yüzeyleri gece paletine geçer, canlı dünya her zaman gece manzarası olarak kalır.
- **Renk körlüğü:** evreler yalnız renkle değil, mevcut biçim işaretleriyle (nokta, çizgi, çapraz, yatay bar) ayrılır. Kontrast hedefi WCAG AA (metin 4.5:1, büyük metin 3:1).
- **Tipografi:** 2.0'da logo ve başlık için karakterli bir açık lisanslı serif önerilir (`Fraunces`, OFL), gövde için `IBM Plex Sans`, sayılar için `IBM Plex Mono` veya `JetBrains Mono`. Türkçe `İ/ı/ş/ğ/ü/ö/ç` glifleri ve 200% ölçek prototipte test edilir. Font eklenene kadar mevcut sistem serif/sans yedeği korunur.
- **Ölçek:** 4 dp taban; boşluklar 4/8/12/16/24/32; radius 12(small)/18(medium)/26(large)/pills; gölge neredeyse yok, ayrışma ton ve çizgiyle.
- **İkonografi:** mevcut Material ikonları yalnızca sistem işlemleri (kapat, ayar, zoom) için; doğaya ait işlemler (besin, ilişki, kesit, ses) için özel ince çizgi ikon seti (24 dp, 1.5 px).
- **Motion:** 120 ms mikro geri bildirim, 220 ms durum geçişi, 480–700 ms kamera/levha geçişi; yay eğrileri sakin (kritik sönümlemeli kamera). `LocalMotionDurationScale`/erişilebilirlik “hareketi azalt” tüm kamera ve parçacık hareketini durdurur; opsiyonel “sinematik” bileşenler gizlenir.
- **Bileşenler:** `FieldCanvas`, `FieldTopStrip`, `ToolRail`, `SpecimenSheet`, `StatDial`, `RelationArc`, `TimelineThread`, `StoryCard`, `FactCard`, `LensHUD`, `RateStepper`, `SoundMixerSheet`. Her biri screenshot testli olacak.
- **Ses tasarımı:** arayüz sesleri yok; yalnızca dünya ambiyansı ve çok hafif haptik. Kullanıcı ses seviyesini ayrıntılı ayarlayabilir.

### 4.10 Erişilebilirlik ve form faktörleri

- **Dokunma:** tüm etkileşimler en az 48×48 dp (mevcut 46 dp X düğmesi bile 2.0'da 48); sürüklenebilir panellerde alternatif düğmeler.
- **TalkBack:** Saha'da dünya özeti anlamlı bir açıklama; harita üzerinde seçili koloni/olaylar sanal düğümler; sıralama `odak → birey kartı → araç rayı → navigasyon`. 3B lens için "3B sahne; orbit için ...; alternatif: Kesit görünümü" ve tam bir 2B/azaltılmış mod.
- **Büyük yazı:** 200% font ölçeğinde tüm stat kartları, tool rail ve etiketler taşmadan; canlı dünya etiketleri gerektiğinde "sadece seçili" moduna düşer.
- **Renk ve hareket:** yukarıdaki ilkeler; ölçüm kontrast testleriyle.
- **Form:** kompakt (<600 dp), orta (600–840), geniş (≥840) için `WindowSizeClass`: telefonda alt nav, katlanabilir/tablette **navigation rail** + iki panel (Saha + seçili yan yaprak). Yatayda sinematik filim oranı (16:9) desteklenir. Sistem çubukları, kesme (cutout), katlanma menteşesi ve büyük ekran insets testleri.
- **Klavye/avuç:** 2.0'da tam dokunma; klavye kısayolları (boşluk duraklat, +/- zoom, F film) 2.1'de erişilebilirliği artırır.
- **Yerelleştirme:** TR/EN tam eşit; yeni tüm metinler `strings.xml`; canlı dünyada gömülü Türkçe metin kalmamalı; ileride RTL mimarisi (Farsça/Arapça) layout'ları simetrik olacak şekilde kurulur.
- **Onboarding:** uygulama içi günlük ipuçları; ilk açılışta 3 ekran (dünyaya bak / bir yuvaya uzan / not defterine yaz) ve atlanabilir; zorunlu izin yok.

---

## 5. Hedef teknik mimari

### 5.1 Modül haritası (öneri)

```text
:app                       — MainActivity, navigasyon ev sahibi, DI/kompozisyon
  ├─ :feature:field        — Saha ekranı, tool rail, kamera durumu, jestler
  ├─ :feature:atlas        — Koloniler, türler, ilişki ağları
  ├─ :feature:journal      — Zaman tüneli, notlar, "sen yokken"
  ├─ :feature:lens         — Nest Lens HUD + kamera niyeti (3B görsel :render3d'den)
  ├─ :feature:settings
  ├─ :designsystem         — token'lar, tema, tipografi, bileşenler
  ├─ :render:field         — Canvas saha render'ı, sprites, LOD
  ├─ :render:nest          — Filament sahnesi, mesh/material üretimi
  ├─ :platform             — service, notifications, audio, WorkManager, DataStore
  ├─ :core:sim:macro       — 1 km² arazi + LOD orkestrasyonu
  ├─ :core:sim:micro       — mevcut birey/yuva motoru (yeniden düzenlenmiş)
  ├─ :core:snapshot        — immutable WorldFrame/ColonyFrame projeksiyonları
  ├─ :core:model           — saf domain (mevcut :core:domain'in yeniden doğuşu)
  └─ :core:data            — Room, codec, migration, export
```

**Uygulama sırası:** önce `:core:snapshot`, `:designsystem`, `:feature:field` ve `:render:nest` ayrılır; tüm modülleri bir günde bölmek gereksiz. Amaç derleme süresini değil, sınır ihlallerini önlemek: UI katmanı domain iç sınıflarına erişemez; simülasyon Android API'si görmez; snapshot dışında mutable world UI'a verilmez.

### 5.2 Çok katmanlı dünya (LOD) ve 24 koloni

**Üç katman + sınırlı ayrıntı:**

| Katman | Kapsam | Güncelleme | Veri |
|:--|:--|:--|:--|
| **Focus** | Ekranda seçili/izlenen 1–3 koloni | Mevcut 3 dk tick'i; birey/kohort/yuva hücresi | Tam `Colony` + `NestGrid` |
| **Near** | Seçili mahalledeki ~6–10 koloni | Günlük/daha kaba; birey kimlikleri sadece örneklem | Kohort, oda doluluk özeti, Rivalry ayrıntısı |
| **Far** | Diğer koloniler (toplam 24–32) | Günlük stok-akış + olay temelli | Nüfus, besin, kraliçe durumu, ilişki özeti |
| **Arazi** | 1 km²; 256×256 hücre = 4 m | Sim saatinde bir seyrek güncelleme; değişen bölge | Nem, besin, sıcaklık, ayak izi (seyrek) |

- **Yükseltme/düşürme:** kameranın odakladığı koloni Focus'a terfi eder; önceki Focus, Near'a düşer ve sıkıştırılmış özeti bırakır. Geçiş deterministiktir; aynı tick ve tohum aynı özeti üretir. Invariantlar: nüfus toplamı, besin kütlesi, işçi/asker oranı sınırda kalır. Görünmeyen kolonilerde birey hesabı yapılmaz.
- **Karar sıklığı:** diplomasi/planlar günlük veya uyandırıcı olayda; Focus koloni birey içgüdüleri tick'te. 24 kolonide O(N²) ilişki = 276 çift; her tick değil, gün sonu/bölgesel komşu grafiği (en yakın k komşu) ile.
- **RNG:** `SplitMix64` ana tohumdan türetilen **koloni alt akışları** (domain separation: colonyId, tick, purpose). Böylece bir koloninin ayrıntı seviyesi değişince diğerlerinin rastgeleliği değişmez. Deterministik test: aynı seed + aynı olay komut dizisi → aynı fingerprint; LOD geçişinden sonra Near özeti Focus geçmişiyle izlenebilir olmalı.
- **Offline catchup:** gün başına far kolonileri stok-akış adımı; Focus ayrıntısı yalnızca yakın geçmiş için gerekirse simüle edilir. Hedef: 8 saatlik 3600× yakalama referans cihazda ≤15 sn, 1 saat ≤3 sn; aşarsa grafik özet + sınırlı ayrıntı. Bu bir “tam eşdeğerlik” iddiası değildir; kullanıcıya “hızlı özet” mi “tam geçmiş” mi olduğu gösterilir.
- **Performans bütçesi:** sim tick bütçesi 20 Hz için <8 ms (focus), günlük makro <20 ms; bu hedefler Macrobenchmark ile ölçülür, benchmark gate'i olur.

### 5.3 UI'ın gördüğü dünya: immutable snapshot

Bugün ekranlar mutable `WorldState` okuyor. 2.0'da:

```text
engine thread          snapshot builder            Compose
─────────────          ────────────────            ───────
WorldState (mutable) ─► WorldFrame (immutable) ───► FieldUiState
      │                        │
      │                  ColonyFrame, NestFrame,
      │                  RelationFrame, EventFrame
      ▼
  checkpoint/persist
```

- `WorldFrame` yalnızca ilkel değerler/küçük immutable data class'lar (String yok; enum ve sayı) taşır. Render, snapshot'lar arasında interpolasyon yapar; UI state'i 10–20 Hz güncellenir, animasyon 60 Hz ayrı kalır.
- Kullanıcı eylemleri (besin bırak, kamera odağı, hız değiştir) **komut kuyruğu** ile tek yazıcı motora gider: `WorldCommand.OfferFood(kind, x, y, amount)`, `SetRate`, `FocusColony`. Böylece UI yarışı ve “yarım güncellenmiş dünya” görülmesi biter.
- Besin bırakma gibi eylemler komut tamamlanınca yeni `WorldFrame` ile anında geri bildirim verir; 650 ms'lik `sceneBump` hack'i kalkar.
- Snapshot, aynı zamanda ekran görüntüsü altın testlerinin, kayıtların ve hata tekrarlarının tek girdisidir.

### 5.4 Kalıcılık ve göç (v3)

Room v1'in yıkıcı migration'ı 2.0 için kabul edilemez. Hedef şema:

| Tablo | Amaç |
|:--|:--|
| `world_meta` | id, seed, schemaVersion, codecVersion, simTick, wallTime, config, checksum, engineBuild, lastSavedAt |
| `world_chunks` | dünya durumunun parçalı BLOB'ları: tür/kategori/offset/hash; büyük veri tek satırın içinde değil |
| `colony_snapshots` | koloni başına sürüm etiketli BLOB + `lodTier` + `focusRank` + checksum; bağımsız doğrulanabilir |
| `event_journal_v2` | tick, tür, önem, koloniler, JSON data, kaynak (sim/kullanıcı), neden etiketi; indeks (tick), (colonyId) |
| `history_journal_v2` | günlük örnekler + yeni nüfus/besin/ilişki metrikleri; eski tablodan göç |
| `migration_log` | hangi sürümden hangisine, önceki checksum, sonuç; geri dönüş bilgisi |

- **Yazma:** yeni snapshot'lar önce ayrı satıra yazılır, checksum doğrulanır, sonra `world_meta.activeSnapshot` atomik işlemle güncellenir; son iki snapshot saklanır. Kayıt sırasında çökme yeni checkpoint'i bozamaz. Olay/tarihçe append-only'dir, sınırlıdır.
- **Kodek:** mevcut elle yazılmış ikili kodek performanslı ve değerlidir; 2.0'da mesaj-bazlı sürüm başlığı, alan etiketleri, uzunluk/checksum doğrulaması ve **fuzz testi** eklenir. Okuyucu v1/v2/v3'ü bilir; yazıcı v3 yazar. Büyük snapshot için gzip parça başına; zstd değerlendirmesi spike.
- **Göç:** v1.0–v1.4 dünyası → 2.0 dünyası: altı koloni korunur; bunlar 24'lük dünyada “kurucu mahalle” olur; yeni 18 koloni tohumdan makro olarak üretilir; mevcut yuva/besin/ilişki geçmişi korunur. Göç öncesi otomatik destekleyici export; başarısızlıkta eski veri korunur. Altın test: v1.2, v1.3, v1.4 kayıtları → v3; simülasyon 100 gün ilerle, invariant sağlam.
- **Yedek:** kullanıcıya `.formikarya` arşivi (manifest + snapshot + journal) dışa/içe aktarma; bulut yok. Geri yükleme aynı sürüm/doğrulama kurallarından geçer.

### 5.5 Renderer

**Saha (2D geniş alan):** Compose Canvas + önceden üretilen/önbelleğe alınan LOD bitmap'leri kalmaya devam eder. 24 koloni için:
- Küresel görünümde yalnızca arazi bitmap'i + takımyıldız ışıkları/çizgileri; yuva ve karınca çizilmez.
- Yakınlaştıkça yuvalar sprite katmanı; en sonda canlı bireyler. Bu “progressive disclosure” hem performans hem ölçek hissi verir.
- Doku/sprite önbelleği: ekran yoğunluğuna göre 1×/2×; LOD seviyesine göre atlas; üst sınır (ör. 48 MB GPU + 64 MB CPU). Bitmap'lerin yeniden üretimi frame döngüsünde değil `Dispatchers.Default` arka planda.
- Canvas üstü arayüz ayrı Compose katmanı; `drawWorld` fonksiyonu en az `FieldRenderState`, `Camera`, `Frame` parametreli saf `DrawScope` uzantılarına ayrılır ve screenshot/golden testine sokulur.

**Nest Lens (3B):** Filament sahnesi + `AndroidView`.
- Mesh üretimi `NestGrid`'ten prosedürel: her oda türü farklı form (silo, yatay galeri, yelpaze, ızgara, yumru); tüneller spline→tüp geometri; toprak katmanları kesit silueti. `NestGrid` değişince yalnızca değişen chunk yeniden mesh'lenir.
- Materyal: toprak PBR, nemli kısmı parlak, kraliçe odası sıcak; gölgeler düşük/orta/yüksek; DOF yalnızca Lens'te ve yalnızca yüksek kalite. Işıklar: gün ışığı konisi girişte, yuva içi sıcak dolaylı ışık.
- Karıncalar instanced mesh + iskelet/gait shader veya 2D kart değil gerçek 3B mesh (tür/rol varyantı; 5 rol × 6 tür ama paylaşılan iskelet). En fazla görünür ~150 birey; geri kalan kohort kümeleri olarak sembolik yığın.
- **Varlık bütçesi:** temel APK 2.0'da ≤65 MB (Filament native kütüphaneleri dahil); mesh'ler üretici kod ve/veya küçük glTF; ASTC dokular; `abiFilters` değerlendirmesi. İsteğe bağlı yüksek çözünürlüklü paket? 2.0'da hayır, offline tek APK hedefi.
- **Düşük cihaz modu:** Lens düşük kalite + 30 FPS; kritik altında 2B “derinlikli kesit” yedeği (mevcut NestCanvas'ın geliştirilmişi).

### 5.6 Ses motoru ve arka plan

- Varlıklar: 48 kHz stereo OGG/Opus, her katman 20–45 sn, kesintisiz döngü; toplam paket ≤8 MB.
- Mikser: `AudioTrack` düşük seviye veya Media3 ExoPlayer + `AudioFocus`; gün saati/hava/Nest Lens derinliğine göre volum zarfı; 300–800 ms crossfade. Birden çok uygulama sesiyle geçiş kuralları net.
- Foreground service: oyun motoru + ses yatağı için `FOREGROUND_SERVICE_SPECIAL_USE` gerekçesi korunur; Android 14+ kuralları gözden geçirilir; pil tasarrufunda 1× arka plan tick'i ve sesin durması. 
- Bildirim ritmi: Saha Defteri için 3 dk in-app timer; WorkManager minimum 15 dk; kullanıcı seçimli; “tam 3 dk arka plan” taahhüdü verilmez. Foreground servis varsa 3 dk'ya kadar in-app/service-local bildirim opsiyonu sunulabilir.

### 5.7 Araç zinciri ve kalite altyapısı

- **Gradle version catalog** (`gradle/libs.versions.toml`), convention plugin'ler; R8 release açık, resource shrink ve baseline profile.
- **CI (GitHub Actions):** her PR: `./gradlew test lintDebug`; nightly: connectedDebugAndroidTest (emülatör), screenshot golden; release etiketinde imzalı APK + hash üretimi (sırlar CI secret). Mevcut manuel PowerShell akışı `tools/release.ps1` altında standartlaştırılır.
- **Test piramidi:** JVM birim (hedef 300+, saf domain+simülasyon çoğunluğu); property/fuzz kodek; golden snapshot determinism; Robolectric/Compose bileşen; emülatörde uçtan uca kritik 15–20 senaryo; screenshot testleri TR/EN ve 3 font ölçeği.
- **Performans:** Macrobenchmark (soğuk/sıcak açılış, catchup 1h/8h, 24 koloni gün sonu, Lens açma), Baseline Profile, Frame Timing; cihaz matrisi: düşük/orta/yüksek (Android 10–16). Pil: 30 dk 3600× ekran açık ve 8 saat arka plan testi.
- **Statik:** ktlint/detekt (compose kuralları, yasak `Color(0x…)` ham kullanımı gerekçeli suppress ile), API dokümantasyonu; CI'da APK boyut raporu.
- **Çevik izleme:** kararlar `docs/adr/ADR-001…`; her faz sonunda kullanıcı testi (5–8 kişi) ve haftalık build.

---

## 6. Teslim planı

### 6.1 Aşamalar

| Faz | Süre | Ana çıktı | Çıkış kapısı (exit gate) |
|:--|:--|:--|:--|
| **0. Ölçüm ve spike** | 2 hafta | Gerçek cihaz benchmark tabanı; Filament 3B tek yuva prototipi; 24 koloni makro-sim kağıt prototipi; 5 kullanıcıyla IA kart testi | Spike'lar hedef bütçeye yakın; Filament/Canvas kararı ADR'de |
| **1. Temel (v1.5)** | 3 hafta | Modül sınırları, immutable `WorldFrame`, komut kuyruğu, yeni navigasyon + design token temeli, CI, snapshot v3 şeması | Mevcut özellikler regresyonsuz; tüm testler yeşil; CI zorunlu; ham renk yasağı |
| **2. Dünya motoru** | 5 hafta | 1 km² makro arazi, 24 koloni, LOD terfi/düşürme, alt-akış RNG, bellek/niyet/koalisyon, göç v3 | 24 koloni 100 gün koşar; determinizm ve invariant testleri; 8h catchup hedefi; v1.4→v3 göç altın testi |
| **3. Yeni arayüz** | 3 hafta | Saha/Atlas/Defter bilgi mimarisi, bottom sheet, toolbox, tema/tipografi, temel bileşenler, onboarding | Kullanıcı görevleri ≥%80 başarı; TalkBack/200% font temizliği; ekran görüntüsü altın onayı |
| **4. Nest Lens + ses + yönetmen** | 5 hafta | 6 tür için 3B yuva, canlı mesh güncelleme, orbit/kesit, katmanlı ses, yönetmen bölümleri | 3B Lens referans cihazda ≥30 FPS; bellek tavanı; ses odağı; bölümler gerçek olaydan |
| **5. Bakım, defter, cila** | 3 hafta | Besin 2.0, 120+ kaynaklı not, “sen yokken”, Atlas derinliği, ayarlar, erişilebilirlik | İçerik kaynak denetimi; tüm ekranlarda TR/EN; besin bağımlılık testi |
| **6. Sertleştirme ve yayın** | 3 hafta | Performans, 8 saatlik soak, 20 aç/kapa Lens, göç yolları, kapalı beta, mağaza/APK paketi | Tüm P0 kabul kriterleri; bilinen kritik hata yok; geri dönüş planı |

**Toplam:** ~24 hafta (üç kişilik çekirdek + yarı zamanlı ürün/QA). Paralellik: Faz 2 (motor) ile Faz 3 (UI) kısmen eş zamanlı; Faz 4 varlık üretimi Faz 2'nin son haftalarında başlar. Tek geliştirici için 9–12 ay; bu takvimde 2.0 çıkışı, önce `v1.5` temel sürümünün yayınlanmasıyla risk azaltılır.

### 6.2 İş yükü tahmini (kişi-hafta)

| İş kolu | Kişi-hafta |
|:--|:--|
| Ölçüm, spike, ADR | 4 |
| Temel/modül/snapshot/CI/veri göçü | 6 |
| Makro dünya + LOD + 24 koloni + karar modeli | 14 |
| Design system + yeni arayüz | 9 |
| 3B Nest Lens + mesh/materyal/animasyon | 12 |
| Ses + yönetmen + sinematik | 4 |
| Besin 2.0 + defter + içerik + erişilebilirlik | 4 |
| Performans, QA, göç, yayın | 5 |
| **Toplam** | **~58 kişi-hafta** |

### 6.3 Öncelik çizgisi

**P0 — 2.0'ın varlık nedeni:** 24 koloni/1 km² LOD motoru; immutable frame + v3 kalıcılık/göç; üç alanlı yeni IA ve design token'lar; 3B Nest Lens (en az tüm türler için temel orbit/kesit); doğal hareketin motor görevine bağlanması; Memory/Intent/Coalition karar katmanı; uygulama içi 3 dk'lık kaynaklı not ritmi.

**P1 — deneyimi tamamlayan:** katmanlı adaptif ses; canlı yönetmen modu; besin 2.0 ve görünür karşılık; 120–150 not; Atlas derinliği; yatay/tablet; erişilebilirlik otomasyonu; “sen yokken” mektubu.

**P2 — sonrası:** klip dışa aktarma, fotoğraf/postakart stüdyosu, widget, klavye kısayolları, ek tür.

### 6.4 İlk 10 iş günü

1. `v1.4.0` etiketini dondur; `docs/adr/` altında ADR-001 (hibrit renderer), ADR-002 (LOD), ADR-003 (immutable frame + komut kuyruğu), ADR-004 (şema v3) taslaklarını aç.
2. Gerçek/test referans cihazda mevcut sürümün soğuk açılış, FPS, PSS, 8 saat catch-up taban ölçümünü al (`benchmark` modülü + Macrobenchmark).
3. Bir yuva için Filament prototipi: statik mesh, 30° kesit, orbit, bir ışık ve 50 örnek karınca; FPS ve bellek ölçümü.
4. 24 koloni / 100 gün başsız (headless) makro-sim iskeleti: yalnızca nüfus, besin, ilişki; günlük maliyet ölçümü.
5. Kullanıcı testi: 5 kişiye kâğıt “Saha/Atlas/Defter” maketleri; “ne var ne yok”, “bir yuvayı incele”, “bir olayı bul” görevleri; takılmaları not al.
6. Kart postalları: “Saha ana ekrandır” ilkesi için 3 alternatif ilk ekran mockup'ı; seçim.
7. İçerik: 32 notu kaynak ve güven etiketiyle dene; hedef 120 için konu listesi çıkar; tekrar/doğruluk kuralı.

### 6.5 Risk ve geri dönüş planı

| Risk | Olasılık / etki | Önlem / geri dönüş |
|:--|:--|:--|
| Filament öğrenme + native boyut/kararlılık | Orta / yüksek | 2 haftalık spike; düşük seviye GLES yedeği; Filament'i yalnızca Lens'te izole et; sorun çıkarsa `render:nest` arkasındaki 2B gelişmiş kesit |
| 24 koloni + LOD bellek/CPU'yu aşar | Yüksek / yüksek | Katmanlı motor; Focus sayısı 1–2 ile sınırlı; cihaz kalite profili; 16 kolonili beta aralığına geri çekilme (kamuya 2.0 için hedef 24) |
| Gerçek cihaz performansı emülatörle uyuşmaz | Yüksek / yüksek | Faz 0'da gerçek cihaz tabanı; her PR Macrobenchmark; bütçe aşılırsa özellik değil içerik azaltılır |
| Kayıt göçü veri kaybı | Orta / kritik | Önce export+yedek; yeni tabloya yaz-sonra-aktifleştir; v1.4/v1.3/v1.2 altın dosyaları; beta'da saha testi |
| Kapsam şişer | Yüksek / yüksek | P0/P1/P2 çizgisi; Faz 4'te klip/paylaşım yok; haftalık özellik dondurma |
| 3B/animasyon “oyuncak” hissi verir, veri bağını koparır | Orta / yüksek | Her hareketi motordaki gerçek duruma bağla; “görünen davranışın kaynağı” testi; sessiz estetik ilkesi |
| İçerik hataları / kaynak zayıflığı | Orta / orta | Kaynaklı içerik; düşük güven [T]/[M] etiketi; biyolog/akademisyen okuması; yanlış anlaşılacak iddiaları çıkar |
| Arka plan bildirimi yine gecikir | Yüksek / düşük | 3 dk'yı uygulama içi vaat etmek; bildirim ritmi seçimi; WorkManager sınırını Ayarlar'da açıklama |
| Ekip/tek geliştirici kapasitesi | Belirsiz / yüksek | v1.5 temel sürüm; dikey dilimler; 3B'yi en sona değil spike'a al; dış sanat/3B desteği |

---

## 7. Ölçülebilir başarı tanımları

### 7.1 Deneyim kabul kriterleri

- **Saha:** Uygulama açılışında 2 saniye içinde canlı dünya (son kamera) görünür; 24 koloni, en az 4 mahalle, 1 km²; kullanıcı 3 jestle bir yuvaya ulaşır.
- **Keşif:** 1×–3600× hız; 10 dakikada en az 3 farklı olay türü kendiliğinden görülür; bir bireyin görevi ile görünen hareketi aynı `WorldFrame`'de tutarlı.
- **Nest Lens:** Altı türün en az altısında açılır; birey/oda odaklama, kesit, orbit; referans orta seviye cihazda ortalama ≥30 FPS ve p95 kare ≤40 ms; 20 aç/kapa sonunda bellek artışı <%10.
- **Yönetmen:** 3 dakikalık kullanıcı müdahalesiz oturumda en az 4 çekim, 2 gerçek olay odaklı bölüm; kullanıcı dokununca 0 gecikmeyle kontrol devri.
- **Defter:** 120+ kaynaklı not; açıkken 3 dk'da yeni not; son 20 not ardışık tekrar yok; TR/EN eşit; kaynak bağlantısı/kaynağı kartta.
- **Besin:** Tek dokunuşla bırakma, geri bildirim; günlük sınır; motorun gerçek tüketim/etki kaydı; görünen toplayıcılar besin noktasına yönelir.
- **Erişilebilirlik:** TalkBack ile tüm temel görevler (dünyayı aç, koloni seç, olay bul, Lens aç/kapat, besin bırak) tamamlanır; 200% fontta taşma yok; kontrast AA; hareketi azalt eksiksiz.
- **Dil:** TR/EN tüm yeni yüzeylerde eşit; çeviri eksikliği CI'da fail.

### 7.2 Teknik bütçeler (önerilen başlangıç)

| Metrik | Hedef |
|:--|:--|
| Soğuk açılış (referans, release) | ≤1.8 sn p50, ≤2.5 sn p90 |
| Saha @60 Hz 1 km² genel görünüm, 24 koloni | p95 kare <20 ms; jank <%2 |
| Nest Lens | ≥30 FPS alt sınır, 60 FPS hedef; p95 <40 ms |
| Sim tick (Focus dâhil) | <8 ms ortalama; 20 Hz'de bütçe aşılmaz |
| 8 saatlik 3600× offline catchup | ≤15 sn referans; UI bloke etmez |
| Bellek (PSS) | Saha <350 MB, Lens <500 MB; 20 döngü sızıntısız |
| APK | ≤65 MB; temel içerik çevrimdışı |
| Pil | ölçüm ve bütçe Faz 0'da belirlenir; 8 saat arka planda anormal tüketim yok |
| Determinizm | aynı tohum+tick+build → aynı SHA-256 fingerprint; LOD geçiş ihtiyatı |
| Test | kritik tüm alanlar; 0 lint hatası; screenshot golden; CI yeşil |

### 7.3 “Bitti” tarifi

2.0.0, ancak aşağıdakilerin **tamamı** doğruysa yayınlanır:

1. 24 kolonili 1 km² dünya bir hafta boyunca çökmeden/hafıza sızıntısı olmadan çalışır; offline catch-up, yükseltme ve düşürme invariant testleri geçer.
2. Yeni bilgi mimarisiyle Saha, Atlas, Defter, Ayarlar; eski arayüz kalıntısı yok; TR/EN eksiksiz.
3. Nest Lens altı tür için gerçek 3B çalışır ve düşük donanımda güvenli geri dönüşü vardır.
4. v1.2–v1.4 kayıtları veri kaybetmeden göç eder; en az 50 gerçekçi göç senaryosu geçer.
5. Ses/ambiyans, 3B ve animasyonların pil/performans bütçesi ölçülmüş ve belgelenmiştir.
6. 120+ kaynaklı not, içerik ve lisans denetiminden geçer; “3 dakika” vaadi gerçek davranışla uyumludur.
7. Erişilebilirlik testleri ve gerçek cihaz matrisi tamamlanır; en az bir bağımsız beta geri bildirimi çözülür.

---

## 8. Açık kararlar (önerilen varsayılanlarla)

| Karar | Öneri | Alternatif / not |
|:--|:--|:--|
| 2.0 başlangıç koloni sayısı | **24** (6 tür × 4; 4–6 mahalle) | 16 beta → 24 kararlı; 32 üst sınır hedefi. Kullanıcıya “daha fazla” hissi 24'te de güçlü |
| Renderer | **Hibrit:** saha Canvas, Lens Filament | Tam 3B dünyaya geçiş çok pahalı; düşük donanımda 2B gelişmiş kesit |
| 3B kapsamı | Yuva kesiti (Lens) | Bütün yüzeyin 3B'si P2; odak yeraltı |
| “4× zekâ” | Kullanıcıya **Dört Katmanlı Karar Modeli** olarak anlat | Ölçülmeyen çarpan iddiası yok; MVP: bellek + niyet, koalisyon beta'da |
| Besin bırakma | Varsayılan açık, günlük sınır, “Saf gözlem” seçeneği | Tamamen kaldırmak v1.4 vaadini bozar |
| Bildirim | Uygulama içi 3 dk hatırlatma; arka planda seçenekli 15 dk WorkManager | “Arka planda 3 dk” vaadi verilmez; exact alarm kötüye kullanılmaz |
| Tema | Işık kâğıt + karanlık gece toprağı; canlı dünya daima gece | Sistem karanlığı kromu değiştirir; haritanın görünümü değişmez |
| Erişilebilir 3B | Lens'te “2B/azaltılmış” alternatif zorunlu | 3B sağlık nedeniyle kapatılamazsa deneyim eksik kalır |
| Ekip | 3 kişi çekirdek + yarı zamanlı ürün/QA; 24 hafta | Tek geliştirici 9–12 ay; beta'da içerik/sanat desteği |
| Mağaza | 2.0 hedefi AAB + GitHub APK; Play veri güvenliği beyanı | Analytics/telemetri yok, ağ izni eklenmez |

Bu tablodaki kararlar onaylanınca §6'daki takvim ve §6.3 çizgisi güncellenebilir. Özellikle **24 koloni**, **3B Lens'in kapsamı** ve **ekip büyüklüğü** takvimi doğrudan değiştirir.

---

## 9. Kaynak ve araştırma ajandası (uygulamadan önce)

- **Biyolojik doğrulama:** Hölldobler & Wilson, *The Ants* (temel davranış); AntWiki/AntWeb tür sayfaları; yuva mimarisi ve trofallaksi için akran denetimli derleme makaleler. Ürün iddiası “bilimsel simülasyon” değil, açıkça etiketlenmiş stilize gözlem olarak kalır.
- **Hareket referansı:** tür başına 5–10 gerçek video karesi (lisanslı/özgün); yürüme hızı, durak, anten teması için kısa davranış rubriği. Animasyonların ölçümü için kare kare karşılaştırma.
- **Teknik spike'lar:** Filament + Compose interop; düşük seviye GLES yedeği; SplitMix64 alt-akışları; LOD geçişi; v3 göç; Makrobenchmark ve Baseline Profile. Her biri bir haftayı geçmeyen, çıktısı ADR olan deneyler.
- **Kullanıcı araştırması:** 5–8 kişiyle 3 tur usability testi (Faz 0 maket, Faz 3 tıklanabilir prototip, Faz 5 beta). Ölçülen: görev başarısı, ilk yüklemede “ne olduğunu anlama”, yönetmen modunu 3 dk izleme, keşif çeşitliliği, erişilebilirlik.
- **Lisanslar:** fontlar (OFL), ses (özgün/CC0), mesh/doku (özgün üretim), kütüphaneler (Apache/BSD); `docs/licenses.md` + uygulama içi “Hakkında”.

---

## 10. Tek sayfa özet

- **Vizyon:** 1 km² canlı orman tabanı; 24 koloni; yakınlaştıkça birey, uzaklaştıkça uygarlık.
- **Dört motor sütunu:** LOD çoklu-koloni simülasyonu, Dört Katmanlı Karar Modeli, Filament 3B Nest Lens, immutable snapshot + v3 kalıcılık.
- **Arayüz:** Saha (ana ekran / canlı dünya) · Atlas · Defter + bağlamsal Ayarlar; Saha'da Gez / İzle / Besin / İlişki araç rayı; yuvaya uzun bas → tam ekran 3B Lens; inceleme alttan yaprak olarak.
- **Duygu:** sakin ama sinematik; gerçek hareket, katmanlı gece sesi, yönetmen bölümleri, kâğıt defter ve gece toprağı tasarımı.
- **Dürüstlük:** “4× zekâ” yerine dört katman; “her 3 dakikada bildirim” yerine açık kartta 3 dk + seçenekli bildirim; bilimsel iddia yok.
- **Plan:** v1.5 temel (3 hafta) → motor (5) → UI (3) → Lens/ses/yönetmen (5) → bakım/defter (3) → sertleştirme (3); spike'lar 2 hafta. Toplam ~24 hafta, ~58 kişi-hafta.
- **İlk hedefler:** gerçek cihazda ölçüm, Filament prototipi, 24 koloni başsız simülasyon, kullanıcı testi ve ADR'ler.

> **Kısa vaat:** 2.0 “daha büyük harita” değil; uzaktan bir galaksi gibi parlayan, yakından karıncanın ayağına kadar inilen, sessizliğin sesle, bilginin kaynakla ve hareketin gerçek durumla beslendiği yaşayan bir saha olacak.
