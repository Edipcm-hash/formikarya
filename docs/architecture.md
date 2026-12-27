# Formikarya (Formicarium) — Mimari (v1.1)

## 1. Amaç ve sınırlar

**Formikarya**, kullanıcının hiçbir biyolojik değişkeni değiştirmediği bir gözlem simülasyonudur. Kullanıcı yalnızca izler, dil seçer, zaman hızını (1× / 60× / 3600×) değiştirir, yuva kesitini yakınlaştırır ve kayıtları inceler. Besin ekleme, koloni kurma, savaş başlatma gibi bir kural yoktur.

Simülasyon zamanı duvar saatinden bağımsız bir **simülasyon saati** ile ilerler. Uygulama veya süreç kapalıyken geçen gerçek süre, açılışta `BatchCatchUp` ile aynı motor üzerinde ileri sarılır. İlerleme ekranda olmaya ya da servisin kesintisiz çalışmasına bağlı değildir.

> **Doğruluk notu:** “%90 gerçekçilik” doğrulanmış bir bilimsel iddia değil, hedeftir. Tür parametreleri yayımlanmış tür kayıtlarına ve açıkça işaretlenmiş model varsayımlarına dayanır. Saha/ölçüm verisiyle kalibrasyon hâlâ gerekir.

## 2. Modül yapısı (uygulanmış)

```
                   ┌──────────────────────────────┐
                   │            :app              │
                   │ Compose · ViewModel · Service │
                   │ WorkManager · bildirim · i18n │
                   └──────────────┬───────────────┘
                                  │ StateFlow / use case
                   ┌──────────────▼───────────────┐
                   │         :core:data           │
                   │ Room · Repository · codec    │
                   └──────────────┬───────────────┘
                                  │ domain ↔ persistence
        ┌─────────────────────────┴──────────────────────────┐
        │                                                    │
┌───────▼────────────────────┐                  ┌────────────▼──────────────┐
│      :core:simulation      │  depends on      │        :core:domain       │
│ SplitMix64 · SimulationState│ ───────────────▶ │ Entities · SpeciesCatalog │
│ SimulationEngine · Builder   │                  │ Calendar · Biology · Rules│
│ OfflineCatchUp · Fingerprint│                  │ NestGrid · Pheromone …   │
└────────────────────────────┘                  └───────────────────────────┘
```

| Modül | İçerik | Durum |
|:--|:--|:--|
| `:core:domain` | Saf Kotlin entity'ler, altı tür, takvim, çevre, fizyoloji, yuva, feromon, hastalık, savaş kuralları | v1.1 |
| `:core:simulation` | SplitMix64, motor, günlük döngü, dünyayı kuran `WorldInitializer`, batch/offline, gözlem örneklemi, SHA-256 parmak izi | v1.1 |
| `:core:data` | Android kütüphanesi; Room veritabanı, eylem/tarihçe jurnali, sıkıştırılmış ikili durum kodeği, repository | v1.1 |
| `:app` | Jetpack Compose Material 3 UI, 20 Hz motor sürücüsü, canlı tam ekran gözlem, foreground service, WorkManager, bildirimler, TR/EN i18n | v1.1 |

Bağımlılık yönü: `app → data → simulation → domain`; `app` ayrıca `domain` ve `simulation` tiplerini doğrudan okur. Domain hiçbir Android sınıfına bağlı değildir.

## 3. Domain kararları

### 3.1 İki katmanlı nüfus: kesin kohortlar + izlenen bireyler

Olgun bir *Formica rufa* kolonisi 100.000–400.000 işçiye ulaşabilir. Her bireyi 20 Hz'de hareket ettiren bir model mobilde pil dostu olmaz ve yıllık offline ilerlemeyi makul sürede tamamlayamaz. Bu yüzden:

* **Gerçek nüfus** `CasteCounts` (kraliçe, işçi, asker, kaşif, bakıcı) ve `BroodCohort` (yumurta/larva/pupa) üzerinde kesin tutulur. Doğum, ölüm, hastalık ve savaş kayıpları bu sayılara işler.
* **Kraliçeler** her zaman gerçek bireydir (`Ant.representative=false`): yaş, sağlık, ölüm, kraliçe düellosu birey üzerinden yürür.
* **İşçi sınıfı örneklemi** (`Ant.representative=true`): koloninin gerçek sayımlarına orantılı, tohumlu RNG ile seçilmiş en fazla 48 birey. Yaş, enerji, sağlık, görev, yuva konumu ve taşınan yük taşır. Örnek birey ömrünü tamamlayınca yerine aynı rolden yenisi atanır. UI bunu “izlenen örnek” olarak etiketler; nüfus toplamına ikinci kez eklenmez.

### 3.2 Yuva

`NestGrid` varsayılan 200×120 hücredir. Hücre türleri: `ROCK, TUNNEL, ENTRANCE, QUEEN_CHAMBER, EGG_CHAMBER, LARVA_CHAMBER, PUPA_CHAMBER, FOOD_STORE, MIDDEN, FUNGUS_GARDEN`.

* `NestArchitect` türe göre derinlik ve odaları kurar: giriş ağzı, ana şaft, kraliçe/yumurta/larva/pupa odaları, besin deposu, çöp odası; fungusçul türler için bahçe.
* Odaların bir çekirdeği ve tüneller açık başlar; kalan hücreler öncelikli `expansionQueue` kuyruğundadır. İşçiler kazı birimi ürettikçe `excavateNext()` yeni hücre açar.
* Her hücre için `humidity` ve `temperatureC` FloatArray'leri tutulur. Gün başında `refreshMicroclimate` yüzey/derin değerler arasında geçiş yapar; kuluçka odaları daha ılık/nemli, depo daha kuru, çöp odası farklıdır.

### 3.3 Dış alan ve besin

`ForagingGround` altı koloninin paylaştığı 60×40 alandır. Üç aktif besin türü vardır: `SEEDS, HONEYDEW, PREY` (fungus kodu hazır). Her yamanın sınırlı stoğu, kapasitesi ve günlük yenilenmesi vardır; tüketilen yama diğer koloniler için de azalır → gerçek rekabet.

Her koloninin iki kanallı `PheromoneMap`'i vardır: `trail` ve `alarm`. Toplayıcılar başarıyla döndükçe güzergâha iz bırakır; iz güçlü olduğu yamanın çekiciliği artar. Harita günde bir kez difüzyon + buharlaşma ile güncellenir. Birim **WDE (işçi-günü eşdeğeri)**'dir; göreli metabolik enerji ölçeğidir, doğrudan kalori değildir.

### 3.4 Uygulanan biyotik/abiyotik süreçler

| Faktör | Uygulama |
|:--|:--|
| Sıcaklık | Mevsimsel ortalama + günlük salınım + hava olayı düzeltmesi. Türün `temperatureRangeC` aralığına göre aktivite, `developmentBaseTempC`/referans sıcaklığa göre kuluçka gelişimi. |
| Nem/yağış | Nem türün üst toleransını aşarsa mantar riski; yağış toplayıcılığı ve besin yenilenmesini değiştirir. Akar riski kalabalık + kirli yuva ile artar. |
| Diapause | Sonbahar sonu/kış: üreme neredeyse durur, kuluçka gelişimi %10'a düşer, metabolik tüketim %8–17'ye iner. |
| Açlık | Enerji açığı `hungerDays`, protein açığı `proteinStress` biriktirir; ölüm hazard'ı ve kuluçka kaybı artar. |
| Hastalık | `DiseaseRules`: nem, yoğunluk, çöp yükü ve stresle salgın olasılığı; taşıma kapasitesine lojistik yaklaşım; bağışıklık/iyileşme. |
| Savaş | `CombatRules`: asker/işçi ağırlığı, saldırganlık, moral, sağlık, yuva avantajı, son saldırı deneyimi; RNG jitter'ı. Kayıplar gönderilen kuvveti aşmaz. |
| Kraliçe ölümü | Yaşlılık, stres, açlık, hastalık veya nadir kraliçe düellosu. Kraliçesiz koloni `ORPHANED`, yeni işçi üretemez; tükenince `COLLAPSED`. |
| Adaptif savunma | `recentAttackPressure` asker hedef oranını yükseltir; yeni yetişkinlerin rol dağılımı buna göre yapılır. |
| Çöp odası | Her ölüm `middenLoad` ekler, işçiler/bakıcılar kaldırır; yük birikimi hastalık riski ve stresi artırır. |
| Yuva kazısı | Gerekli hücre sayısı nüfusla artar; işçiler günlük kazı birimi üretir, her 25 birimde kuyruktan bir hücre açılır. |

**Kraliçe düellosu** gerçek karıncalarda günlük bir olay değildir. Model, bunu yalnızca bir tarafın ezici üstünlüğünde ve düşük olasılıkla tetiklenen bir “yuva baskını” soyutlaması olarak kullanır. Bu, dokümanlarda ve README'de açıkça belirtilir.

## 4. Determinizm

* Tüm rastgelelik `SplitMix64`'ten gelir. `SimulationState.rngState` tek `Long`'dur ve kayda girer.
* Motor `System.currentTimeMillis`, `Random`, `Instant.now` kullanmaz; duvar saati yalnızca uygulama/veri katmanındadır.
* Aynı tohum + aynı tick sayısı = aynı `SimulationFingerprint.digest` (SHA-256).
* `WorldInitializer` başlangıç kohortlarını ve yama değerlerini tohumlu RNG ile tür aralıklarından örnekler.
* Kodlayıcı (`SimulationStateCodec`) tüm yuva hücrelerini, kuyruğu, feromonları, etki haritalarını, günlük hasatçı kümelerini, RNG durumunu ve artığı kapsar; geri yükleme + ilerletme aynı geleceği üretir (testli).

## 5. Zaman ve sürücü

* Motor tick'i: **180 sim saniyesi = 3 sim dakikası**. Günde **480 tick**.
* 3600×'te bir gerçek saniye = bir sim saati = 20 motor tick'i. 20 Hz dış sürücüde her çağrı tam bir tick'e denk gelir.
* 60×'te 1 saniye = 60 sim saniyesi; tick 3 gerçek saniyede birikir.
* 1×'te tick 3 gerçek dakikada bir birikir; render 60 FPS'te ayrı kalır.
* Uygulamadaki `SimulationController` `CoroutineScope(SupervisorJob()+Dispatchers.Default)` üzerinde 20 Hz uyuyup uyanır, `BatchCatchUp.plan(elapsedMillis, rate, carry)` ile tick ve artığı hesaplar, `SimulationEngine.advance` çağırır. UI, `StateFlow<AppUiState>`'i `revision` sayacıyla okur; dünya nesnesi mutable olduğu için aynı referansın yeni hâli ayrı bir revizyon olarak yayınlanır.

Ayrıntılı tek tick, günlük döngü ve batch formülleri: [tick-algorithm.md](tick-algorithm.md).

## 6. Veri katmanı — uygulanan model (Room)

Room veritabanı `formikarya.db` üç tabloya sahiptir:

| Tablo | İçerik | Anahtar |
|:--|:--|:--|
| `simulation_snapshot` | Tek satır: sıkıştırılmış tam `SimulationState` BLOB'u, tick, tohum, `savedAtEpochMs`, format sürümü, CRC32 | PK id=1 |
| `event_journal` | Olayların kalıcı jurnali: id, tick, tür, önem, koloni id'leri, JSON veri, kayıt zamanı | PK olay id |
| `history_journal` | Gün başına nüfus/besin/moral/sağlık/bölge satırları | PK (colonyId, dayIndex) |

**Yazma stratejisi (delta-benzeri checkpoint + jurnal):**
1. Tick başına veritabanına yazılmaz. Motor durumu bellek içinde ilerler.
2. I. yeni olaylar ve günlük örnekler yalnızca **yeni satırlar olarak** jurnale eklenir (`IGNORE` / `REPLACE`), böylece jurnal append-only bir delta akışıdır.
3. Tam durum (`SimulationSnapshotEntity`) 20 saniyede bir veya en az 480 tick'te bir tek transaction içinde yeni checkpoint olarak yazılır. Eski checkpoint BLOB'u değiştirilir; olay/tarihçe satırları birikir.
4. `SimulationStateCodec` GZIP'li, sürümlü, elle yazılmış ikili formattır. Sürüm/imza yanlışsa veya veri kesikse sessizce kabul edilmez; repository yeni dünya başlatır ve `recoveredFromCorruption` işaretini UI'da gösterilecek şekilde döndürür.
5. Süreç kapanıp açıldığında `elapsed = now - savedAtEpochMs` alınır; `BatchCatchUp.plan(elapsed, rate, carry)` ile hesaplanan tick'ler `SimulationEngine.advance` ile işlenir. UI ipliğini boğmamak için 4.000 tick'lik parçalara bölünür ve `CatchUpOverlay` ilerleme gösterir. Ardından yeni checkpoint yazılır.

Bu bir tam delta motoru değildir: olay/tarihçe jurnali delta akışıdır, ana durum ise periyodik tam checkpoint'tir. Tick başına tam yazma yapılmaz. Tam normalize edilmiş delta şeması v1.0'ın kapsamı dışında bırakılmıştır; ileride checkpoint'ler arası fark kaydı eklenebilir.

## 7. Arka plan

* **`SimulationService`**: `foregroundServiceType="specialUse"`, `START_STICKY`. İki yerelleştirilmiş kanal (`observer_live` düşük öncelik, `ant_notes` varsayılan) ve sürekli “Formikarya sessizce gözlüyor” bildirimi. Servis, süreç yaşadıkça motorun 20 Hz döngüsüne ek süreklilik sağlar; servis ölürse açılıştaki zaman-farkı hesabı devrededir.
* **WorkManager**: `CheckpointWorker` 15 dakikada bir güvenlik ağı checkpoint'i; `TriviaWorker` 4 saatte bir, en az 3 saat arayla, izin ve tercih varsa çevrimdışı bilgi kümesinden bir not gönderir. İlk not 25 dakika gecikmeli planlanır. Ayarlarda “Örnek bir not gönder” eylemi aynı yolu anında test eder.
* **RNG/artık**: Motor ilerledikçe `rngState` ve `carrySimSeconds` snapshot'a girer; böylece offline yeniden üretim birebir aynı sonucu verir.
* **Pil**: Foreground servis 20 Hz döngüsünü sürdürür; ancak WorkManager tetiklemeleri düşük frekanslıdır. Doze/Android 15 kısıtları gerçek cihazda pil ölçümüyle doğrulanmalıdır.

## 8. UI (Compose, uygulanmış)

* Tek Activity (`MainActivity`), `FormikaryaTheme`: koyu toprak başlık, kâğıt yüzey, kehribar/kiremit vurgu, serif başlıklar; sistem koyu teması için ayrı renk şeması.
* **Bahçe**: markalı hero, tarih/saat/hava, 1×/60×/3600× hız seçici; `FieldCanvas` (besin yamaları, feromon izleri, girişler, etki halkaları); altı koloni kartı (Latince ad italik, popülasyon/kuluçka/besin günü/bölge, olgunluğa ilerleme).
* **Koloni detayı**: `NestViewer` gerçek `NestGrid` hücrelerini çizer; `detectTransformGestures` ile sürükleme, 1–7× iki parmak yakınlaştırma, sığdır düğmesi. Altında yaşamsal göstergeler, rol/kohort sayıları, nüfus grafiği, izlenen bireyler ve son olaylar. Nest'e dokunmak yalnızca kamerayı değiştirir.
* **Canlı tam ekran gözlem (v1.1) — `LiveObserverScreen`**: Bahçe'deki alan kartından veya koloni detayından açılır. Bahçe ve detayda `live_open_button`; ekran tam ekran (sistem çubukları gizli, çıkışta geri gelir), geri tuşu çıkıştır. `LiveObserverScreen` gökyüzünü simülasyon saatine/hava olayına göre çizer (gece yıldızları ve ay, şafak, gündüz güneşi, tepeler, salınan otlar). `NestGrid` hücreleri bir kez bitmap'e çizilir; yatay sürükleme kamerayı `NestGrid` genişliği boyunca kaydırır. Yüzeyde toplayıcılar yuva girişinin çevresinde dolaşır; aşağıda kraliçe ve örnek bireyler odalar arasında yürür. Alt şerit altı koloniyi değiştirir (`live_chip_0..5`), üstte X (`live_exit`), tür adı ve canlı gün/saat/hava vardır.
* **Canlı rota katmanı**: `ui/live/LiveRoutePlanner` saf Kotlin'dir. Her örnek birey için gerçek `NestGrid` kazılmış hücrelerinde BFS ile rota üretir; rol/görev hedef oda tipini seçer (kraliçe → kraliçe odası, bakıcı → kuluçka odaları, toplayıcı → besin deposu/çöp/giriş, kaşif ve asker → giriş/savunma). `fieldPosition` taşıyan işçi/kaşif/asker görselde yüzeyde dolaşır. Rotalar ve animasyon **render katmanıdır**; motorun sayısal durumunu değiştirmez. `LiveRoutePlannerTest` bu rotaların yalnız kazılmış hücrelerden geçtiğini ve doğru rollerin yüzey/yeraltı ayrımını doğrular.
* **Zaman Çizelgesi**: tüm `SimEvent` türleri için TR/EN başlık ve açıklama; önem renkleri; en yeni üstte.
* **Türler**: altı tür sayfası (tüm parametreler, güven işaretleri, kaynak anahtarları) ve çevrimdışı bilgi kartı (“Başka bir not”). Bilgi kümesi 2.214 kayıttır (14 özenle seçilmiş tür notu + 1100 GBIF türünden 2.200 taksonomi/authorship kaydı).
* **Ayarlar**: dil (Sistem/Türkçe/English, anında), hız, minik notlar anahtarı, izin akışı, örnek not, veri saklama açıklaması, tohum/tick, sürüm, lisans/kaynak notu.
* **i18n**: `values/strings.xml` (İngilizce) ve `values-tr/strings.xml` (Türkçe). Dil tercihi DataStore'da; `MainActivity` uygun `Configuration`/`Context` sağlar. Domain metin içermez; `SimEvent.type` + veri taşır. Renk/rol vb. enum etiketleri `UiText.kt` içinde iki dilli eşlenir.
* **Dokunma hedefleri/erişilebilirlik**: Material 3 bileşenleri, 44–48 dp ikon düğmeleri, `contentDescription`'lar; pinch-zoom için ekran okuyucuya alternatif “Ekrana sığdır” düğmesi.
* **Widget/fotoğraf modu**: v1.1 kapsamına alınmadı; yol haritasında.

## 9. Test ve cihaz doğrulaması

* **81 otomatik test, 0 hata**: 71 JVM (44 domain + 20 simülasyon + 3 veri kodeği + 4 canlı rota planlayıcı) + 10 Android instrumentasyon testi (6 Compose UI + 4 Room/Repository). Komutlar: `.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest`; `.\gradlew.bat :app:connectedDebugAndroidTest :core:data:connectedDebugAndroidTest`. Android lint (app debug/release + core:data): **0 hata** (26 + 8 uyarı; bağımlılık/çoğul/ikon notu).
* Kapsam: tür kataloğu, takvim/mevsim/hava, fizyoloji, kuluçka, besin, feromon, yuva mikroiklimi/kazı, hastalık, savaş, adaptif roller, kraliçe ölümü/çöküş, 180 günlük uzun koşu, determinizm, offline batch eşdeğerliği, taşınan `carry`, ikili kodeğin tam tur ve “aynı gelecek” testi, kesik/bozuk kayıt reddi.
* **Emülatör (Android 16, 1080×2340, x86_64)**: v1.0 doğrulamasına ek olarak v1.1'de canlı tam ekran, Bahçe'den açıldı; gündüz, şafak ve gece görünümleri, yüzeyde yürüyen toplayıcılar, yeraltında hareket eden bireyler, yatay sürükleme, Camponotus'a geçiş ve X ile çıkışta sistem çubuklarının dönmesi ekran görüntüleriyle kontrol edildi. `liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden` UI testi, canlı görünümdeki sonsuz 60 FPS frame döngüsü nedeniyle Compose test saatini elle ilerleterek bu akışı otomatik olarak doğruluyor.
* **Doğrulanmayanlar (dürüstçe)**: Pixel 10 Pro XL'de 60 FPS render ve pil tüketimi ölçülmedi; emülatörde pinch-zoom jesti otomatik sürücüyle test edilmedi (kod derleniyor, sıfırlama düğmesi mevcut); 8 saatlik 3600× çevrimdışı yakalamanın cihaz süresi ölçülmedi; widget/fotoğraf modu yok; bilimsel kalibrasyon tamamlanmadı. Canlı görünümdeki hareket, sayısal motoru değil render katmanını temsil eder.

## 10. Açık riskler

1. **Ekolojik kalibrasyon:** Besin bolluğu ve büyüme geri bildirimleri model varsayımlarıyla ayarlıdır; uzun koşuda taşma/çöküş dönemleri görülebilir. Bu, bilimsel doğrulama değil kalibre edilmesi gereken bir simülasyondur.
2. **Düşük güvenli tür alanları:** Yuva derinliği, nem, günlük yumurta ve bazı işçi ömürleri ikincil kaynak veya çıkarımdır; `species-parameters.md` her hücreyi `[D]/[T]/[M]` işaretler.
3. **Kraliçe düellosu:** Nadir bir yuva baskını soyutlamasıdır; tür doğruluğu için saha literatürüyle yeniden değerlendirilmelidir.
4. **Kalıcılık modeli:** v1.1 checkpoint + append-only jurnaldir; tam delta şeması değildir. Büyük çevrimdışı aralıklar motor hızına bağlıdır; 8 saatlik 3600× = 576.000 tick'tir.
5. **Bildirim güvenilirliği:** WorkManager periyodik çalışmayı garanti etmez; bu yüzden yalnızca “minik not” için kullanılır, simülasyonun doğruluk kaynağı değildir.
