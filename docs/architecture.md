# Formikarya (Formicarium) — Mimari (v1.3)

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
| `:core:domain` | Saf Kotlin entity'ler, altı tür, takvim, çevre, fizyoloji, türe özgü yuva mimarileri, feromon, hastalık, savaş ve komşuluk evreleri | v1.3 |
| `:core:simulation` | SplitMix64, motor, günlük döngü, dünyayı kuran `WorldInitializer`, barış zamanı komşuluk/sürtüşme/ateşkes kuralları, batch/offline, SHA-256 parmak izi | v1.3 |
| `:core:data` | Android kütüphanesi; Room veritabanı, eylem/tarihçe jurnali, sıkıştırılmış ikili durum kodeği (v2 komşuluk alanları, v1/v1.2 okuma), eski yuva yükseltmesi, repository | v1.3 |
| `:app` | Jetpack Compose Material 3 UI, 20 Hz motor sürücüsü, devasa canlı dünya, Komşuluk Defteri, foreground service, WorkManager, bildirimler, TR/EN i18n | v1.3 |

Bağımlılık yönü: `app → data → simulation → domain`; `app` ayrıca `domain` ve `simulation` tiplerini doğrudan okur. Domain hiçbir Android sınıfına bağlı değildir.

## 3. Domain kararları

### 3.1 İki katmanlı nüfus: kesin kohortlar + izlenen bireyler

Olgun bir *Formica rufa* kolonisi 100.000–400.000 işçiye ulaşabilir. Her bireyi 20 Hz'de hareket ettiren bir model mobilde pil dostu olmaz ve yıllık offline ilerlemeyi makul sürede tamamlayamaz. Bu yüzden:

* **Gerçek nüfus** `CasteCounts` (kraliçe, işçi, asker, kaşif, bakıcı) ve `BroodCohort` (yumurta/larva/pupa) üzerinde kesin tutulur. Doğum, ölüm, hastalık ve savaş kayıpları bu sayılara işler.
* **Kraliçeler** her zaman gerçek bireydir (`Ant.representative=false`): yaş, sağlık, ölüm, kraliçe düellosu birey üzerinden yürür.
* **İşçi sınıfı örneklemi** (`Ant.representative=true`): koloninin gerçek sayımlarına orantılı, tohumlu RNG ile seçilmiş en fazla 48 birey. Yaş, enerji, sağlık, görev, yuva konumu ve taşınan yük taşır. Örnek birey ömrünü tamamlayınca yerine aynı rolden yenisi atanır. UI bunu “izlenen örnek” olarak etiketler; nüfus toplamına ikinci kez eklenmez.

### 3.2 Yuva

`NestGrid` varsayılan 200×120 hücredir. Hücre türleri: `ROCK, TUNNEL, ENTRANCE, QUEEN_CHAMBER, EGG_CHAMBER, LARVA_CHAMBER, PUPA_CHAMBER, FOOD_STORE, MIDDEN, FUNGUS_GARDEN`.

* `NestArchitect` her türe **kendi yer altı planını** verir: farklı oda sayısı/yerleşimi/boyutu, ana şaft derinliği, kavisli tüneller ve odalar arası ek bağlantılar. Messor derin dikey bir kök + yan granaryalar; Camponotus sığ yatay galeriler; Formica geniş merkez çevresinde simetrik kuluçka odaları; Lasius kompakt yelpaze; Pheidole üç kollu satellit ağ; Tetramorium çapraz bağlantılı ızgaradır. Tünel eğrileri yoğun örnekli Bézier yayları ve köşe köprüsüyle 4-komşu bağlantıyı korur.
* `NestArchitect.upgradeLegacyGeometry(world)`: v1.1 kayıtlarındaki tek tip yuvalar, kodek çözümlemesi sırasında türe özgü planla değiştirilir; koloni istatistikleri, birey yaş/enerji/sağlıkları korunur, geçersiz kalan birey konumları yeni odaların temsilcilerine taşınır. Güncel yuvalar için no-op.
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
| Yuva kazısı | Gerekli hücre sayısı nüfusla artar; v1.2'nin daha zengin başlangıç yuvaları nedeniyle eşik `60 + işçi_kuvveti × 9` olarak kalibre edildi. İşçiler günlük kazı birimi üretir, her 25 birimde kuyruktan bir hücre açılır. |
| Komşuluk (v1.3) | Giriş yakınlığı² ve iki türün saldırganlık ortalamasıyla günlük devriye sürtünmesi; ilk temas; eşik aşıldığında küçük sınır sürtüşmeleri; büyük savaşlarda stok yağması; savaş sonunda 4–9 günlük ateşkes. Ayrıntılar §3.5. |

**Kraliçe düellosu** gerçek karıncalarda günlük bir olay değildir. Model, bunu yalnızca bir tarafın ezici üstünlüğünde ve düşük olasılıkla tetiklenen bir “yuva baskını” soyutlaması olarak kullanır. Bu, dokümanlarda ve README'de açıkça belirtilir.

### 3.5 Komşuluk ve barış zamanı etkileşimleri (v1.3)

`Rivalry` (her yön için bir kayıt, `Colony.rivals`) artık yalnızca savaş sayaçlarını değil şu alanları taşır: `skirmishes`, `lastSkirmishTick`, `truceUntilTick`, `lastContactTick`, `firstContactTick`, `foodStolenWde`. Evre depolanmaz; `Rivalry.phaseAt(tick)` türetir:

| Evre | Koşul | Anlam |
|:--|:--|:--|
| `WAR` | `activeWar` | Büyük muharebe/savaş hali; sınır sürtüşmesi kuralları devre dışı |
| `TRUCE` | `tick < truceUntilTick` | Savaştan yorulan taraflar 4–9 gün birbirine saldırmaz; gerilim `×0.965`/gün hızla yatışır |
| `SKIRMISH` | `hostility ≥ 0.24` | Sınır devriyeleri 7 günlük arayla küçük çatışmalara girebilir |
| `TENSION` | `hostility ≥ 0.08` | Devriyeler karşılaşır, ilk temas olayı üretilebilir |
| `PEACE` | diğer | Sakin komşuluk; gerilim normal `×0.992`/gün hızıyla azalır |

* **Başlangıç:** `WorldInitializer.seedInitialTensions` giriş yakınlığı^1.3 ve saldırganlıkla her çift için 0.025–0.235 arası gerilim tohumlar (RNG tüketmeden). Yakın, agresif çiftler `TENSION`, uzak sakin çiftler `PEACE` başlar; hiçbiri savaşta başlamaz.
* **Günlük devriye sürtünmesi:** `SimulationEngine.dailyNeighbourContacts` her gün `0.0004 + 0.013 × yakınlık² × (0.35 + 0.85 × saldırganlıkOrtalaması)` kadar gerilim ekler (mevsim katsayısı: ilkbahar 1.0, yaz 1.15, sonbahar 0.85, kış 0.35). Uzak çiftler neredeyse yalnızca taban kadar ısınır; yakın çiftler belirgin şekilde sürtüşür.
* **İlk temas:** Gerilim eşiği geçen ve `firstContactTick < 0` olan çiftte günlük olasılıkla `FIRST_CONTACT` (INFO) olayı; `lastContactTick` güncellenir.
* **Sınır sürtüşmesi:** Uygun evrede, 7 günlük bekleme sonrası devriye olasılığı `(0.06 + 0.12×yakınlık) × (0.55 + 0.45×saldırganlık) × mevsim`dir. `resolveBorderSkirmish` iki taraftan en fazla 2 asker + 2 işçi gönderir; `CombatRules.resolve` ile gerçek kayıplar uygulanır (`applyBattleLosses`, `addMidden`, `recentAttackPressure`, moral/stres, `transferInfluence`). `BORDER_SKIRMISH` (NOTABLE) olayı taraflar/kayıplarla yazılır; iki yönde `skirmishes`, `lastSkirmishTick` artar, gerilim `+0.030` tırmanır. Sınır sürtüşmesi `activeWar` başlatmaz.
* **Savaş yağması:** `resolveBattles` muharebe sonucu galip geldiğinde, yenilenin her besin türünden `%6`'sını gerçek `FoodInventory.take` ile alır; bunu `winner.rivalryWith(loser.id).foodStolenWde` alanına ekler. `BATTLE` verisine `foodTaken` yazılır; `UiText.eventPresentation` >0 ise yağmalı açıklamayı kullanır. Etki transferi %15→%20'ye çıkarıldı.
* **Ateşkes:** Savaş biterse `TRUCE_SIGNED` (INFO) olayı ve `ra/rb.truceUntilTick = tick + (4..9 gün)`; iki yön de aynı. Barış süresince `dailyNeighbourContacts` bu çifti atlar; gerilim daha hızlı düşer.
* **Olaylar:** `FIRST_CONTACT`, `BORDER_SKIRMISH`, `TRUCE_SIGNED` `EventType` sonuna eklendi (eski ordinal/türler korunur). `UiText` üç yeni başlık/açıklamayı TR/EN eşler; `BATTLE` başlığı “Muharebe/Battle” olarak netleştirildi.

## 4. Determinizm

* Tüm rastgelelik `SplitMix64`'ten gelir. `SimulationState.rngState` tek `Long`'dur ve kayda girer.
* Motor `System.currentTimeMillis`, `Random`, `Instant.now` kullanmaz; duvar saati yalnızca uygulama/veri katmanındadır.
* Aynı tohum + aynı tick sayısı = aynı `SimulationFingerprint.digest` (SHA-256).
* `WorldInitializer` başlangıç kohortlarını ve yama değerlerini tohumlu RNG ile tür aralıklarından örnekler.
* Kodlayıcı (`SimulationStateCodec`) tüm yuva hücrelerini, kuyruğu, feromonları, etki haritalarını, günlük hasatçı kümelerini, v1.3 komşuluk alanlarını, RNG durumunu ve artığı kapsar; geri yükleme + ilerletme aynı geleceği üretir (testli). Sabit `VERSION = 2`; çözümleyici v1 ve v2'yi okur, v1 kayıtlarında komşuluk alanları varsayılan değerlerle başlar.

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
4. `SimulationStateCodec` GZIP'li, sürümlü, elle yazılmış ikili formattır (`VERSION = 2`; v1 ve v2 okunur; v1'de yeni komşuluk alanları varsayılan başlar). Sürüm/imza yanlışsa veya veri kesikse sessizce kabul edilmez; repository yeni dünya başlatır ve `recoveredFromCorruption` işaretini UI'da gösterilecek şekilde döndürür.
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
* **Koloni detayı**: `NestViewer` gerçek `NestGrid` hücrelerini çizer; `detectTransformGestures` ile sürükleme, 1–7× iki parmak yakınlaştırma, sığdır düğmesi. Altında yaşamsal göstergeler, rol/kohort sayıları, nüfus grafiği, izlenen bireyler ve son olaylar. v1.3'te yaşamsal karttan sonra `RelationsCard` (`detail_relations_card`): beş komşunun evresi, gerilim çubuğu, sürtüşme/savaş/ateşkes/son temas özeti. Nest'e dokunmak yalnızca kamerayı değiştirir.
* **Devasa canlı dünya (v1.3) — `LiveObserverScreen`**: Bahçe'deki alan kartından veya koloni detayından açılır (`live_open_button`), tam ekran (sistem çubukları gizli, çıkışta geri gelir), geri tuşu çıkıştır. Tek bir 1400×2520 dünya haritasında altı koloni yan yana yaşar (iki sütun × üç sıra). Üstte X (`live_exit`), canlı saat/sıcaklık, eski saha defteri sloganı ve seçili türün gerçek nüfus sayımı; altta `Komşuluk defteri · N` düğmesi (`live_relations_button`), − / + / sığdır yakınlaştırma çubuğu (`live_zoom_in/out/fit`, `live_zoom_level`), altı koloni çipi (`live_chip_0..5`) ve ipucu. Seçili türün etiketi harita üzerinde vurgulanır. Karıncaya dokununca `live_inspector` kartı gerçek bireyin rolü, görevi, yaşı, enerjisi ve sağlığını gösterir; seçili bireyin çevresinde nabız gibi bir halka çizilir.
* **Dünya düzeni ve sanat katmanı**: `ui/live/LiveWorldGeometry` dünya boyutunu, altı site konumunu, yuva hücresi→dünya eşlemesini ve rol ölçeklerini taşır. Site giriş hücreleri tam olarak site koordinatına eşlenir (`LiveWorldGeometryTest`). `LiveWorldArt` bir kez üretilen bitmap/kalıcı katmanlar üretir: yosun adacıkları, toprak taneleri, çakıllar, ince kökler, eşyükselti halkaları, tür renginde iklim lekeleri (`renderWorldTerrain`); gerçek `NestGrid` hücrelerinden taşan yuvarlaklarla yumuşatılmış, türe özgü renkte parlayan oda/tünel katmanı (`renderNestLayer`); eklemli bacak, anten, abdomen/thorax/baş ve tür rengi taşıyan 192 px'lik karınca sprite'ları (`renderAntSprite`). Yer paylaşımları ağır işler `produceState`/`Dispatchers.Default` ile arka planda bir kez hesaplanır; ağır taramalar her frame'de değil `world.tick / 80` fotoğrafında yeniden yapılır.
* **Dünya çizimi**: Koyu saha zemini + çapraz koordinat dokusu; yuvarlatılmış dünya karesi; altı türün organik, tür renginde bölge halesi (seçili olan güçlü/konturlu); yuva katmanları; gerçek yem yamaları (`world.ground.patches`: tohum, bal özü, av, mantar); dünyaya dağılmış toz zerreleri; gece `nightAmount` ile karartma, ateş böcekleri ve yuva ışıkları; nefes alan giriş halkaları; tüm karıncalar. Ekran uzayında sabit boyutlu, iki satırlı tür/site etiketleri (`Hasat Yaylası`, `Marangoz Koyağı`, ...) seçili türde vurgulanır, üst/alt arayüz güvenli alanına giren etiketler kırpılır. Kamera durumu `LiveCameraState`: dünya merkezli pan/zoom, sınır kırpma, 1.0–5.5× aralık; seçili koloni çipi veya ilk `+` tıklaması `FOCUS_ZOOM=2.35` (veya 1.55) ile yuva girişine odaklanır.
* **Canlı rota ve karınca örnekleyicisi**: `ui/live/LiveRoutePlanner` saf Kotlin'dir. Her örnek birey için gerçek `NestGrid` kazılmış hücrelerinde BFS ile rota üretir; rol/görev hedef oda tipini seçer (kraliçe → kraliçe odası, bakıcı → kuluçka odaları, toplayıcı → besin deposu/çöp/giriş, kaşif ve asker → giriş/savunma). `LiveAntAnimator` yuva içi rotaları iki yönlü yürütür; `fieldPosition` taşıyan işçi/kaşif/askerler girişin çevresinde düzensiz eliptik bir yüzey devriyesi çizer. Çizim ve “karıncaya dokun” seçimi **aynı örnekleyiciyi** kullanır; seçim en yakın görsel bireyi gerçek `Ant.id`'sine eşler. Rotalar/animasyon render katmanıdır, motorun sayısal bireylerini değiştirmez; inceleme kartındaki yaş/enerji/sağlık/rol/görev alanları doğrudan gerçek bireyden gelir. `LiveRoutePlannerTest` ve `LiveWorldGeometryTest` kazılmış hücrelerde yürüyüş, yüzey/yeraltı ayrımı, giriş hizası ve yüzey devriyesini doğrular.
* **Etkileşim**: `detectTransformGestures` tek/iki parmakla pan ve pinch zoom uygular (parmak altındaki dünya noktası sabit kalır); `detectTapGestures` görünür bir tür etiketine dokunmayı odaklanma, karıncaya dokunmayı seçme, boş alana dokunmayı seçimi bırakma olarak yorumlar. `liveViewAcceptsPinchZoomOnTheWorldCanvas` UI testi iki parmak pinch jestini; `liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden` ise odaklanma, zoom düğmeleri, koloni çipiyle başlık değiştirme ve çıkışı otomatik doğrular. Canlı görünümdeki sonsuz 60 FPS `withFrameNanos` döngüsü nedeniyle bu testler Compose test saatini `mainClock.autoAdvance = false` + elle ilerletme ile sürer.
* **Kod tabanı**: `ui/live/{LiveRoutePlanner,LiveWorldGeometry,LiveWorldStyle,LiveWorldArt}.kt`; ekran `ui/screens/LiveObserverScreen.kt`. `LiveWorldArt` Android Canvas API'siyle çalışır (`@SuppressLint("UseKtx")` bilinçli: bitmap üretimi sıcak yollarda değil; `save/restore` kısa çizim blokları için doğrudan kullanılır).
* **Komşuluk Defteri (v1.3) — `RelationsPanel`**: `SceneSnapshot.relations` her çift için gerçek `Rivalry` alanlarını (evre, gerilim, savaş, sürtüşme, ateşkes günü, son temas günü, toplam yağma) taşır; `snapshotKey = tick/80` ile ~4 saniyede yenilenir. `showRelations` açıldığında kararan zeminin üstünde %88 yüksekliğinde bir alt panel: başlık, altı komşu çipi (`live_relations_chip_0..5`), satırlar (`live_relation_row_<otherId>`, evre etiketi `live_relation_phase_<otherId>`) ve kapatma (`live_relations_close`). Satırlar `WAR > SKIRMISH > TRUCE > TENSION > PEACE` sırası, eşitlikte gerilime göre sıralanır; `MiniBar` benzeri dolan gerilim çubuğu, savaş/sürtüşme/ateşkes/yağma/son temas metni. Satıra dokunmak `focusedRelationKey`'i seçer, paneli kapatır ve iki girişin orta noktasına 1.65× odaklanır. Panel geri tuşu önce paneli kapatır; `BackHandler(enabled = !showRelations)` ana çıkışı yönetir. 
* **Harita üstü komşuluk yayları**: `drawRelationLines` her ilişki için iki giriş arasında kavisli Bézier yayı çizer. Görünürlük: odaklanan satır; tüm `WAR`/`TRUCE`; seçili koloninin `TENSION`/`SKIRMISH` bağları. Renkler evreye göre (gergin krem, sürtüşme amber, savaş koral, ateşkes nane yeşili); kesikli çizgiler animasyonlu; `SKIRMISH`/`WAR` orta noktasında nabız gibi atan çapraz işaret, savaşta yörüngede dönen kıvılcımlar; odaklanan yayda açık renk halka. `SceneRelation.sortRank` panel ve yay önceliğini paylaşır.
* **Zaman Çizelgesi**: tüm `SimEvent` türleri için TR/EN başlık ve açıklama; önem renkleri; en yeni üstte. v1.3'te `FIRST_CONTACT`, `BORDER_SKIRMISH`, `TRUCE_SIGNED` ve yağma bilgisi (`event_battle_desc_raid`) de gösterilir.
* **Türler**: altı tür sayfası (tüm parametreler, güven işaretleri, kaynak anahtarları) ve çevrimdışı bilgi kartı (“Başka bir not”). Bilgi kümesi 2.214 kayıttır (14 özenle seçilmiş tür notu + 1100 GBIF türünden 2.200 taksonomi/authorship kaydı).
* **Ayarlar**: dil (Sistem/Türkçe/English, anında), hız, minik notlar anahtarı, izin akışı, örnek not, veri saklama açıklaması, tohum/tick, sürüm, lisans/kaynak notu.
* **i18n**: `values/strings.xml` (İngilizce) ve `values-tr/strings.xml` (Türkçe). Dil tercihi DataStore'da; `MainActivity` uygun `Configuration`/`Context` sağlar. Domain metin içermez; `SimEvent.type` + veri taşır. Renk/rol vb. enum etiketleri `UiText.kt` içinde iki dilli eşlenir.
* **Dokunma hedefleri/erişilebilirlik**: Material 3 bileşenleri, 44–48 dp ikon düğmeleri, `contentDescription`'lar; pinch-zoom için ekran okuyucuya alternatif “Ekrana sığdır” düğmesi.
* **Widget/fotoğraf modu**: v1.3 kapsamına alınmadı; yol haritasında.

## 9. Test ve cihaz doğrulaması

* **94 otomatik test, 0 hata**: 83 JVM (49 domain + 23 simülasyon + 3 veri kodeği + 8 app canlı rota/dünya geometrisi) + 11 Android instrumentasyon testi (7 Compose UI + 4 Room/Repository). Komutlar: `.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest`; `.\gradlew.bat :app:connectedDebugAndroidTest :core:data:connectedDebugAndroidTest`. Android lint (app debug/release + core:data): **0 hata** (28 + 8 uyarı; bağımlılık/çoğul/ikon notu).
* Kapsam: tür kataloğu, takvim/mevsim/hava, fizyoloji, kuluçka, besin, feromon, yuva mikroiklimi/kazı, **altı türün farklı yuva siluetleri, tüm odaların girişten erişilebilirliği, eski yuva yükseltmesinin bir kez çalışması**, hastalık, savaş, adaptif roller, kraliçe ölümü/çöküş, 180 günlük uzun koşu, determinizm, offline batch eşdeğerliği, taşınan `carry`, ikili kodeğin tam tur ve “aynı gelecek” testi, kesik/bozuk kayıt reddi; canlı rota planlayıcı ve dünya geometrisi testleri. **v1.3:** `Rivalry.phaseAt` eşikleri ve `truceDaysRemaining` yuvarlaması; başlangıçta en az iki farklı evre ve savaşsız 15 çift; 30 gün içinde ilk temas + sınır sürtüşmesi; 90 gün içinde muharebe, yağma ve ateşkes; sürtüşmelerin sayı/iyileşme değişmezlerini bozmaması.
* **Emülatör (Android 16, 1080×2340, x86_64)**: v1.2'de devasa dünya Bahçe'den açıldı; altı farklı yuva, gündüz/şafak/gece, ateş böcekleri, gerçek yem yamaları, + düğmesiyle seçili koloniye odaklanma, 2.2×–3.3× yakın çekim, tek parmak sürükleme, bir karıncaya dokunup `İşçi · Çöp taşıyor` / `Formica rufa · Kızıl Tepe` / `423 günlük · enerji 92% · sağlık 98%` gerçek birey kartını görme, TR↔EN geçişi ve X/geri ile çıkışta sistem çubuklarının dönmesi ekran görüntüleriyle kontrol edildi. v1.3'te `Komşuluk defteri · N` düğmesi, panelin açılması/kapatılması, panelde başka koloniye geçiş, `last contact` satırları, evre/gerilim çubukları; koloni detayındaki `RelationsCard`; TR ve EN ekran görüntüleriyle doğrulandı. Offline yakalama sonrası (~gün 10→47) panelde ilk temas, `Sürtüşme: 2` ve evre değişimleri görüldü; savaş yağması ve ateşkes deterministik simülasyon testleriyle doğrulandı. `liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden` (artık Komşuluk Defteri'ni de açar/kapatır), `liveViewAcceptsPinchZoomOnTheWorldCanvas`, `colonyDetailDrawsNestViewerAndBackReturnsToGarden` (artık `detail_relations_card`'ı da doğrular) otomatik geçti.
* **Doğrulanmayanlar (dürüstçe)**: Pixel 10 Pro XL'de 60 FPS render ve pil tüketimi ölçülmedi; yalnızca emülatörde 60 FPS frame döngüsü gözlendi, sayısal jank/pil profili çıkarılmadı. 8 saatlik 3600× çevrimdışı yakalamanın cihaz süresi ölçülmedi; koloni detayındaki `NestViewer` pinch jesti otomatik test edilmedi (canlı dünya pinch zoom'u test edildi); widget/fotoğraf modu yok; bilimsel kalibrasyon ve komşuluk parametrelerinin saha verisiyle ayrıntılı kalibrasyonu tamamlanmadı. v1.2→v1.3 kayıt uyumluluğu kod yolu ve birim testleriyle desteklenir; gerçek bir eski veritabanı dosyasıyla cihaz üstü göç otomatik test edilmedi. Dünyadaki yürüyüş, sayısal motoru değil render katmanını temsil eder; komşuluk sayıları ise gerçek `Rivalry` durumundan gelir.

## 10. Açık riskler

1. **Ekolojik kalibrasyon:** Besin bolluğu ve büyüme geri bildirimleri model varsayımlarıyla ayarlıdır; uzun koşuda taşma/çöküş dönemleri görülebilir. Bu, bilimsel doğrulama değil kalibre edilmesi gereken bir simülasyondur.
2. **Düşük güvenli tür alanları:** Yuva derinliği, nem, günlük yumurta ve bazı işçi ömürleri ikincil kaynak veya çıkarımdır; `species-parameters.md` her hücreyi `[D]/[T]/[M]` işaretler.
3. **Kraliçe düellosu:** Nadir bir yuva baskını soyutlamasıdır; tür doğruluğu için saha literatürüyle yeniden değerlendirilmelidir.
4. **Kalıcılık modeli:** v1.3 checkpoint + append-only jurnaldir; tam delta şeması değildir. Büyük çevrimdışı aralıklar motor hızına bağlıdır; 8 saatlik 3600× = 576.000 tick'tir.
5. **Bildirim güvenilirliği:** WorkManager periyodik çalışmayı garanti etmez; bu yüzden yalnızca “minik not” için kullanılır, simülasyonun doğruluk kaynağı değildir.
