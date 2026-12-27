# Formikarya 2.0 yapay zekâ promptu — bağımsız inceleme

> İncelenen: kullanıcının verdiği “Formikarya v2.0 — Tek Parça Yapay Zekâ Promptu (Sinematik Mod Dahil)”  
> Baz: Formikarya **v1.4.0**, commit `0c49406`; plan: [`formikarya-2.0-plan.md`](formikarya-2.0-plan.md)  
> Hüküm: **Değerli bir özellik fikri listesi; ancak olduğu gibi uygulanabilir bir 2.0 sözleşmesi değil.** Önce düzeltilmeli, sonra fazlara ayrılmalı.

---

## 0. Kısa hüküm

Promptun güçlü yanı, tek başına yazılmış bir “yapay zekâya iş ver” metni olması ve birçok gerçek ürün fikrini somut kurallara bağlaması: hava/diapause, nuptial flight, yaprak biti çiftliği, kraliçe veraseti, yem bozulması, codec v3, catch-up ilerlemesi, takip kamerası, fotoğraf modu, widget, filtreler, sinematik yönetmen, feromon ısı haritası ve katmanlı ses.

Ancak dört ciddi problem var:

1. **Kod tabanının gerçekleriyle çelişiyor.** `ColonyState`, `EventJournal` gibi olmayan sınıflar; ters dil klasörleri; yanlış pheromone ızgara boyutu; v1.4'te değişmiş `TriviaWorker`; `state.copy()` ile “snapshot” sanılması.
2. **“2.0” için fazla dar.** 1 km² / 24 koloni, gerçek 3B yuva, yeni bilgi mimarisi, doğal hareketin motor görevine bağlanması ve görsel kimlik dönüşümü yok. Bu haliyle çıktı, **v1.5/v1.6 “ekosistem + sinematik paketi”** olur; 2.0 değil.
3. **Bazı mekanikler mevcut sistemin kopyası ya da onunla çelişiyor.** İkinci bir hava modeli, ikinci bir nuptial flight tetikleyicisi, ikinci bir yetimlik sayacı mevcut davranışı bozar. Aynı seed + aynı tick determinizmi yeni modelde farklı bir fingerprint üretir; “v2 kaydı v3 ile aynı geleceği üretir” beklentisi gerçekçi değildir.
4. **Kabul kriterlerinin bir kısmı yanlış yöntemle test ediliyor.** `state.copy()` snapshot değil; `partialState` UI'a sızdırılmamalı; 5 dakikalık periyodik WorkManager yok; pil tasarrufu yalnız `stopSelf()` ile olmaz; FPS/ısı haritası ve 8 saatlik catch-up birim testle değil Macrobenchmark/cihaz testiyle ölçülür.

**Önerim:** Promptu çöpe atmamak. İçindeki özellikleri **A) Doğru kurallarla düzeltilmiş ekosistem paketi**, **B) sinematik/gözlem paketi** olarak 2.0 planına yerleştirmek. Bu belge hangi maddelerin alınacağını, hangilerinin değiştirileceğini ve nedenini anlatır.

---

## 1. Gerçekten iyi ve alınması gereken fikirler

| Fikir | Neden değerli | Not |
|:--|:--|:--|
| **Hava durumunun ayrı RNG alt akışıyla yönetilmesi** | Ana simülasyon rastgeleliğini kaydırmadan hava eklemek doğru mimari ilke | Ayrıştırma daha önce `worldSeed` + tick + amaç etiketiyle tanımlanmalı |
| **Diapause (kış uykusu)** | Kışın nüfusun ve enerjinin nasıl korunduğunu anlamlı gösterir | `Colony` üzerinde mevcut sıcaklık alanlarıyla birleştirilmeli |
| **Yağmur sonrası nuptial flight** | Mevcut “her yıl ayın 1'i” kuralından daha inandırıcı bir doğa olayı | Mevcut tetikleyiciyle çakışmaması için onu **değiştirmeli**, ikinci kez eklenmemeli |
| **Yaprak biti çiftliği** | Lasius/Formica’ya özgü bir simbiyoz; çevresel etkileşim derinliği | Dünya seviyesinde düğüm olmalı, `Colony` içinde değil; emek soyutlamalı |
| **Kraliçe veraseti** | Kraliçe ölümünde anında çöküş yok; alate varsa taht devri | Mevcut `orphanedTick` ve `ORPHAN_DECLINE` ile birleştirilmeli |
| **Yem bozulması** | Kışın bal özü, yazın av; mevsimsel planlamayı öğretir | Kopma süresi ve sahiplik (çöp yükü) netleşmeli |
| **Codec v3 + v1/v2 okuma** | Yeni alanlar için açık, sürümlü yol | Gerçek v1/v2 fixture’ları ile test edilmeli; varsayılanlar tek politika olmalı |
| **Catch-up ilerleme akışı + özet** | 8 saatlik 3600× yüklemede ilerleme yüzdesi ve “yokluğunuzda” özeti çok değerli | `partialState` UI'a verilmemeli; mevcut controller ile birleştirilmeli |
| **Pil tasarrufu modu kavramı** | Arka planda 20 Hz servisin pil maliyetine karşı kullanıcıya seçenek | Uygulanışı yeniden yazılmalı: sadece service durdurmak yetmez |
| **Birey takip kamerası** | “Bir karıncanın günü”nü izlemek ürünün en güçlü anlarından biri | Zaman tabanlı yumuşatma; canlı yuvaya geçişte katman sorunu çözülmeli |
| **“Yokluğunuzda neler oldu?” özeti** | Anlamlı dönüş deneyimi; bildirim yorgunluğunu da azaltır | 480 tick eşiği = 1 sim günü; doğru fikir |
| **Fotoğraf modu + PNG dışa aktarma** | Kullanıcının kendi gözlem postasını saklaması | Durum makinesi, izinler ve offscreen render eksik; bu haliyle yarım |
| **Glance widget 2×2 / 4×2** | Uygulama açmadan sakin bir “saha penceresi” | Receiver/config/worker güncellemesi planda yok |
| **Zaman çizelgesi kategorileri** | 19 mevcut olay türünü (v1.4) anlamlı filtrelerde toplamak; yeni ekosistem olaylarıyla birlikte yeni türler de eklenecek | Kategori türetilmeli; eski kayıtlar `OTHER`e düşürülmemeli |
| **Sinematik yönetmen + ilişki paneli + altyazı + belgesel şeridi + hands-free** | Dünyayı “film gibi” izleme hedefinin somut arayüz karşılığı | Reuse ve durum makinesi ile yeniden yazılmalı |
| **Feromon ısı haritası** | Mevcut pheromone verisini görünür kılmak yüksek değerli | Grid boyutu yanlış; 60×40 gerçek boyut kullanılmalı |
| **Katmanlı ses + yağmur + yuvanın içine giriş** | v1.4'teki tek WAV’dan sonra doğru evrim | Varlık, yaşam döngüsü ve audio focus tanımlanmalı |

---

## 2. Kod tabanıyla çelişen noktalar

Aşağıdaki tablo, promptun “mevcut mimari” varsayımlarıyla v1.4.0 arasındaki farkı gösterir.

| # | Prompttaki ifade | v1.4.0'daki gerçek | Sonuç / düzeltme |
|:--|:--|:--|:--|
| K1 | `ColonyState`, `EventJournal`, `Calendar` | Domain'de `Colony` (class), `SimEvent`, `SimCalendar`; veri katmanında `EventJournalEntity` | Kod isimleri gerçek tiplerle değiştirilmeli; “alan ekle” talimatı hangi sınıfın/hangi katmanın olduğu net söylenmeli |
| K2 | `values/strings.xml` (TR) ve `values-en/strings.xml` (EN) | **Varsayılan `values/strings.xml` İngilizce**, Türkçe `values-tr/strings.xml` | Klasörler ters; `values-en` yok. Aksi uygulanırsa EN varsayılan, TR ikinci dosya olur; mevcut kaynaklar karışır |
| K3 | “TriviaWorker 4 saat” | v1.4'te Worker artık 3 dakikalık **zincirleme tek seferlik** iş; `MIN_INTERVAL_MS = 3 dk` | Mevcut mimari açıklaması güncellenmeli; 4 saatlik periyot geri gelmez, geri gelirse 3 dk'lık vaat bozulur |
| K4 | `EventJournal` kaydına kalıcı `category` eklenir, eski kayıtlar `OTHER` | Olay türü `SimEvent.type: EventType` (v1.4'te 19 değer); Room `event_journal` yalnız `type` metnini saklar | Kategori **`EventType`→`EventCategory` eşlemesinden türetilmeli**. Eski türleri yeni bir `OTHER` havuzuna atmak filtreleri bozar. Kalıcı kategori isteniyorsa Room migration + mevcut satırların tipten geri doldurulması gerekir |
| K5 | “Feromon ızgarası 200×120 = 24.000 hücre; 4×4 blokla 50×30'a indir” | PheromoneMap **saha** boyutunda: `fieldWidth=60`, `fieldHeight=40` → **2.400 hücre/koloni**. 200×120 yuva grid'idir | 4×4 blok → **15×10=150 hücre**; 50×30 diye bir boyut yok. Test ve performans gerekçesi yanlış hesaba dayanıyor |
| K6 | `SimulationState.copy()` ile chunk sonu snapshot | `SimulationState` data class'ı `WorldState`'i **referans** taşır; `WorldState` mutable bir class, `copy()` yok | `state.copy()` yalnızca sığ kopyadır; aynı dünyayı paylaşir. “UI yarım tick görmez” güvencesi yanlış. Ayrı immutable `WorldFrame`/`Snapshot` gerekir veya `partialState` kaldırılır |
| K7 | `StateFlow<WorldState>` dinlenir | UI `StateFlow<AppUiState>` tüketir; dünya `AppUiState.simulation.world` içinde mutable referanstır | Sunum katmanı doğrudan mutable dünyayı dinlememeli; `WorldFrame` akışı (plan §5.3) tanımlanmalı; yönetmen değişmez frame'lerden okumalı |
| K8 | `CheckpointWorker` 15 dk → 5 dk düşer | WorkManager `PeriodicWorkRequest` **minimum 15 dk**; 5 dk periyodik mümkün değil | 5 dk için zincirleme `OneTimeWork` veya foreground service içi sayaç gerekir; ayrıca “CheckpointWorker her iki modda 15 dakikada bir değişmez” ifadesi 5 dk ile çelişir |
| K9 | Pil tasarrufu: `SimulationService.stopSelf()` yeter | `FormikaryaApplication` oluşurken `AppContainer.init` → `controller.initialize()` her zaman çağrılır; controller kendi 20 Hz `loopJob`'ını başlatır. Service yalnız süreci öncelikli tutan kabuktur | `stopSelf()` simülasyonu durdurmaz. Mod değişince controller'ı duraklatma/veri kaydetme, uygulama yaşam döngüsü, WorkManager'ın süreç başlatması, öne dönünce catch-up, bildirim davranışı yeniden tasarlanmalı |
| K10 | `WorldState`'e yeni `WeatherState` eklenir | `WorldState.environment: EnvironmentState` zaten `weather: Weather` (CLEAR, CLOUDY, RAIN, HEATWAVE, COLD_SNAP, SNOW), sıcaklık/nem, günlük geçişler ve `EnvironmentRules` çarpanları var | İki hava modeli birbirinden ayrışır. Tek doğruluk kaynağı seçilmeli: ya `EnvironmentState` genişletilir ya da yeni model onun yerine geçer; `UiText`, kış ölümleri, yenilenme, toplayıcılık çarpanları tek tek taşınmalı |
| K11 | Yeni `WeatherCondition` (CLEAR, OVERCAST, RAIN, DROUGHT, HEATWAVE) | Mevcut `Weather`’da CLOUDY, COLD_SNAP, SNOW da var; kış ölümü ve foraging faktörü bunlara bağlı | Yeni enum mevcut değerleri kaybettirir. `OVERCAST`↔`CLOUDY` eşlemesi, soğuk hava dalgası ve karın kaderi tanımlanmadan değiştirilemez |
| K12 | `Color` / `EventCategory` “olay günlüğü kaydı” olarak strings.xml'e yazılır | Simülasyon olayları yerelleştirilmiş metin taşımaz; `SimEvent.type + data` saklar, başlıklar `UiText.kt` içinde TR/EN sunulur | Domain'e metin/string eklenmemeli. Yeni olayların başlık/açıklamaları `UiText`'e, yalnız UI etiketleri `strings.xml`'e eklenmeli |
| K13 | “DEĞİŞMEZ MİMARİ” ve yalnızca mevcut dört modül | 2.0 planı `:core:snapshot`, `:designsystem`, `:feature:*`, `:render:nest` gibi ayrıştırma ve immutable frame öneriyor | Prompt, kendi başına mimari dönüşümü yasaklıyor. İki metin birlikte uygulanamaz; prompt “v1.5 dikey dilimi” olarak konumlanmalı |
| K14 | `WorldState` / `Colony` alanları mevcut gibi genişletilir; Room'a dokunulmaz | Room şema v1'de `.fallbackToDestructiveMigration(dropAllTables = true)` var | Yeni kategori/alan DB'ye yazılacaksa göç planlanmazsa kullanıcı verisi silinir. 2.0 temelinin ilk işi bu bayrak kaldırılıp v3 şemasına geçmek olmalı |

### 2.1 Promptun atladığı mevcut durum

- v1.4'te **besin bırakma** var. “Tüm yeni özellikler gözlem, kullanıcı müdahalesi yok” ilkesi mevcut ürünle çelişecek şekilde okunmamalı: yiyecek bırakma korunmalı, yeni “tanrısal” güç eklenmemeli.
- v1.4'te 32 ilginç not, 3 dakikalık kart ritmi ve zincirleme `TriviaWorker` var; prompt bunlardan hiç söz etmeden onu “4 saatlik” olarak anıyor. Bu bir regresyon riskidir.
- Mevcut testler **95** (84 JVM + 11 instrumentation). Promptun kabul kriterleri yalnız JVM test komutunu çalıştırıyor; mevcut tam doğrulama komutu ve emülatör testleri korunmuyor. Yeni davranışlar için testler en azından mevcut kapsamı bozmamalı.
- `OfflineCatchUp` gerçekte `engine, state, elapsedRealMillis, rate` alan `apply` fonksiyonu; `BatchCatchUp` yalnızca süre planlar. Promptun `OfflineCatchUp.catchUpWithProgress(initialState, fromTick, toTick, seed)` imzası yeni bir API; “mevcut mimari” değil, tasarım taslağıdır.

---

## 3. Mekaniklerde iç çelişkiler ve eksik sözleşmeler

### 3.1 WeatherEngine ve hava

- **İki model:** `EnvironmentState.weather` günlük olarak `dailyWorld` içinde değişiyor. Yeni `WeatherState` değişince hangisi doğruluk kaynağı? `airTemperatureC`, `humidityPercent`, `rainfallMm`, `dailyMeanTemperatureC`, `deepSoilTemperatureC` ile yeni alanların yönü tanımlanmalı. Öneri: **tek `WeatherState`**, `EnvironmentState` alanları ondan türetilir ya da onun içine gömülür.
- **Birim uyuşmazlığı:** `ambientTempC: Float` vs mevcut `Double`; `surfaceHumidity: Float 0..1` vs mevcut `humidityPercent: Double 0..100`. Eski codec/kayıt ve UI ile dönüşüm noktaları yazılmalı.
- **Mevsim olasılıkları:** %40/%40/%10/%5/%0 gibi sabitler **mevcut** `EnvironmentRules.transitionWeather` ile değiştirilirse kışın `COLD_SNAP/SNOW` tamamen kaybolur; kış ölüm çarpanı anlamsızlaşır. Yeni `DROUGHT` için `Weather` eşlemesi (ör. HEATWAVE ile aynı mı, ayrı mı?) tanımlanmalı.
- **Çarpan çakışması:** Yağmurda `rainRegenerationFactor` zaten 1.25. Prompt “×1.4” diyor: mevcut 1.25'in yerine mi (1.4), üstüne mi (1.75)? Aynı soru HEATWAVE’de yüzey aktivitesi −%50 (mevcut `weatherForagingFactor=0.55`) ve “işçi enerjisi +%20” için geçerli.
- **Yeni `surfaceHumidity` dinamiği:** +0.15/tick 240–720 ticklik olayda 2 tick'te 1.0'a dayanır; sıcaktan sonra 0.5'e yakınsama hızı tanımsız. Hysteresis ve clamp davranışı test edilebilir olmalı.
- **RNG alt akışı:** “worldSeed'den türetilmiş, tick'e bağlı ama ayrı” ilke doğru, fakat türetme fonksiyonu, `remainingTicks == 0` dışında RNG tüketilmemesi ve eski kayıtta `remainingTicks` varsayılanı tanımlanmalı. `SplitMix64` simülasyon içinde kalmalı; UI yönetmeni onu import etmemeli.
- **Determinizm:** Aynı seed + tick eşitliği **aynı motor sürümü/build** için geçerlidir. Yeni hava modeli v1.4 dünyasının geleceğini değiştirir; “v2 snapshot ile v3 aynı fingerprint” beklenmemeli. Fingerprint'e motor/model sürümü eklenmeli.

### 3.2 Diapause

- 240 tick eşiği 12 sim saatidir (480 tick/gün); “ardışık 240 tick” sayacının hangi sıcaklık alanına baktığı (`airTemperatureC` mi, `deepSoilTemperatureC` mi) ve günlük hava değişimlerinde nasıl davrandığı yazılmalı. Histerezis: sıcaklık `min+2`'yi geçince çıkış; `min` ile `min+2` arasında ne olur? Sayaç sıfırlanır mı, korunur mu?
- “Enerji tüketimi %80 azalsın” mevcut modelde hangi çarpanı değiştirir? `consumeTick` doğrudan çağrılmıyorsa yumurta/bakım maliyeti sıfırlanırken işçi bazal tüketimi tanımlı olmalı; ayrı test için yem bağımsız iki senaryo gerekir.
- **Savaşın TRUCE'a soğuması:** `Rivalry.phaseAt` önce `activeWar`a bakar; yalnız `truceUntilTick` yazmak yetmez, `activeWar=false` yapılmazsa evre hâlâ WAR'dır. Ateşkes süresi (4–9 gün mü, bahara kadar mı?) ve taraflar arasında savaş sonu olayı (`WAR_ENDED`/`TRUCE_SIGNED`) tanımlanmalı; `lastBattleTick`/cooldown etkilenir mi?
- Diapause alanları `Colony`'ye eklenirse codec v3 zorunlu (v2 uyumu); bu promptta doğru ama `WorldState.environment` alanı ile ilişkisiz değil.

### 3.3 Nuptial flight ve alate

- **Mevcut tetikleyiciyle çakışma:** `SimulationEngine` zaten ayın 1'inde `profile.nuptialFlightMonths` içinde bir kez `NUPTIAL_FLIGHT` üretiyor (`lastNuptialFlightYear`). Yeni tetikleyici eklenirse yılda iki uçuş oluşur; mevcut `lastNuptialFlightYear` ile yeni `nuptialFlightsThisSeason` uzlaştırılmalı, eski kural kaldırılmalı ya da yeni kural onun koşulu olmalı.
- **Yağmur penceresi:** `previousCondition == RAIN && condition == CLEAR && humidity > .75 && tick - transitionTick < 24` koşulu yalnızca durum `CLEAR`'a geçtiği andan sonraki 24 tick = 72 sim dakikadır. `WeatherEngine` bir tick geçişte tüm olasılıkları değerlendirdiği için bu pencere çoğunlukla kaçırılabilir; “yağmurdan sonra 24 saat” mi, “24 tick” mi olduğu net değil. Testte tetiklenmesi için yapay hava dikte edilmeli.
- **Alate bütçesi:** “işçi sayısının %5'i kadar `alateCount` son 7 günde biriksin” toplam sayımdan mı ayrılır? `CasteCounts.adults` alanına dahil mi? Ayrılmıyorsa nüfustan düşmek negatif/çift sayım yapabilir. `AntRole`'de ALATE yok; yeni rol mü, sadece sayı mı? `alateCount` bakım maliyeti ve mortalitesi tanımlanmalı.
- **Sezon sayacı:** `nuptialFlightsThisSeason` yılbaşında sıfırlanmalı; mevsim tanımı (profildeki `nuptialFlightMonths`) kullanılmalı. Aynı mevsimde 3. uçuşun engellenmesi testi güzel, fakat ilk uçuşun alate üretimi ve kraliçe kalması korunmalı.

### 3.4 Yaprak biti çiftliği (AphidFarm)

- **Yerleşim hatası:** Öneri `aphidPatches` alanını `ColonyState` (doğrusu `Colony`) içine koyuyor. Oysa yaprak biti kolonileri **arazi düğümü**dür; sahip (owner) `Long` koloni kimliği, konum (x,y) ortak saha hücresi, durum ortak olmalı. Bir koloni çökerse/el değiştirirse listenin sahibi değişir. `WorldState` veya yeni `Landscape` seviyesinde `AphidPatch` tutulmalı.
- **`ownerColonyId: Int`** mevcut koloni kimlikleri `Long` ile uyumsuz; `guardWorkerIds` tam nüfus için yanlış soyutlama. Model yalnızca 48 odak birey tutar; tüm işçilerin kimliği yok. “İşçi atanmışsa” → `guardingWorkerCount` / `tendingEffort` sayısal alan olmalı; görsel takip gerekiyorsa focal ID'ye eşlenmeli.
- **Üretim yeri:** `honeydewPerTick=0.02` “yem yamasına eklenir” deniyor ama hangi yamaya? Aphid düğümü ayrı bir kaynak mı, bal özü yaması mı? Yeni bir `FoodPatch` mi oluşacak, yoksa değer aphid düğümü üzerinde mi depolanacak? Tükenme, hasat emeği, rakibin ele geçirmesi ve kışın ilkbaharda yeniden doğuşu yazılmalı.
- **Sınır sürtüşmesi:** Mevcut sınır sürtüşmesi ikili `Rivalry` + günlük olasılık + giriş yakınlığı ile çalışır; “rakip devriye 20 birim yaklaşırsa” cümlesi uzamsal devriye ajanları gerektirir. Modelde devriye bireyleri saha yolunda mı, temsili mi, tickte nerede tutuluyor? Bu yeni bir mekanik; `BORDER` kategorisi olay üretmek mevcut skirmish kuralıyla nasıl birleşecek, cooldown/tarafsızlık nasıl? Ayrı tasarım gerektirir.
- **Tür kapsamı:** Lasius niger ve Formica rufa doğru bir başlangıç; diğer türlerde neden yok, sadece “yok” demek yeterli değil, ileride eklenebilir olmalı.

### 3.5 Kraliçe veraseti

- Mevcut modelde yetimlik zaten `colony.orphanedTick` + `ORPHAN_DECLINE` ve günlük ölüm cezasıyla var; yeni `orphanCounter: Int` bununla senkron olmalı. `orphanedTick` ile ayrı sayaç iki doğruluk kaynağı yaratır; birini diğerinden türetin.
- “3–7 gün yetimlik” rastgele aralık RNG tüketir; ana simülasyon rastgeleliğini kaydırır → mevcut tüm olaylar değişir. Bu bir alt akış mı, mevcut günlük RNG mi? Determinizm testleri yeni fingerprint’ı referans almalı; eski kayıtlarda `orphanedTick` zaten geçmişte kaldıysa geriye dönük süre nasıl belirlenecek?
- “Tür eşiği” sayısal olarak tanımlanmamış. `maturePopulationTarget`'tan mı türetilecek? “Alate >0 ise bir ALATE yeni kraliçe olur” biyolojik olarak çiftleşmemiş dişi zaten kraliçe olabilir; modelde bu açıkça stilize bir soyutlama olduğu yazılmalı. Yeni kraliçenin `Ant` rolü/kimliği, `counts.queens`, `nuptialFlights` ve `history` ile uyumu test edilmeli.

### 3.6 Yem bozulması

- **Kategori yok:** “ÇÖP kategorisine geçer” deniyor; `EventCategory` listesinde WASTE/ÇÖP yok. `FOOD` mi, `OTHER` mi? Kirlenme/atık ayrı olay mı?
- **Sahiplik:** Yem yaması dünya kaynağıdır; hangi koloninin çöp yükünü artıracak? Bozulma **alan kaybı**dır, doğrudan bir koloninin `middenLoad`'u değildir. En yakın yuva/ondan en son beslenen mi, yoksa sadece çevresel atık mı? Mevcut `middenLoad` işçi ölüleri/atıklarla bağlantılı; ayrı bir “bozulma lekesi” tutulmadan bu iddia uygulanamaz.
- **Yaşam döngüsü:** `expiresAtTick` doğal yamalara oluşturulurken mi, yenilenirken mi güncellenecek? Mevcut yamalar süresiz yenilenir; tüm doğal yamalara 10 gün ömür vermek ekosistemi kökünden değiştirir. Yalnızca bırakılan yemek mi bozulsun? “Bal özü 3 gün, av 1 gün…” doğal yamalarında mı geçerli? Netleştirilmeli. `DROUGHT`ta ×0.7 ifadesi bir kısaltma gibi açıklanmalı (kurak hava bal özünü ne hızlandırır? Model kararı olarak yazılmalı).
- **Eski kayıtlar:** `expiresAtTick=Long.MAX_VALUE` eski yamaları sonsuz ömürlü kılar; yeni dünyadaki aynı yama ile farklı davranış olur. Bu bir göç politikası olarak test edilmeli, sessizce farklılaşmamalı.

---

## 4. Determinizm, codec ve test eleştirisi

### 4.1 Fingerprint tanımı

- “Aynı tohum + aynı tick = aynı SHA-256” cümlesi 2.0 sonrasında **motor sürümü** belirtilmeden doğru değildir. Hava, diapause, veraset eklenince v1.4 ile aynı seed'in geleceği değişir. `fingerprint = f(engineVersion, seed, tick, state)` olarak sürümlenmeli; eski sürümlerin golden fingerprint'leri regression fixture olarak saklanmalı.
- Yeni RNG alt akışları (`weather`, nüfus, veraset, afit, göç) ayrı ayrı türetilmeli; ana `rngState` yalnızca mevcut akış için ilerlesin. Testler alt akış tüketim sırasının `LOD`/catch-up chunk boyutuna bağlı olmadığını doğrulamalı.
- “10.000 tick’i iki kez hesapla” determinizm testi güzel ama **10.000 tick = ~20.8 gün**; kış, diapause, nuptial flight ve veraseti kapsamaz. En az 5.000 günlük (2.400.000 tick) veya hızlandırılmış mevsim senaryoları, ayrıca LOD terfi/düşürme, offline batch ve farklı chunk boyutları (2000/4000/10.000) aynı sonucu vermeli.

### 4.2 Codec ve göç

- **Varsayılan politikası belirsiz:** “WeatherEngine’i baştan çalıştırarak varsayılan üret” ile “sabit WeatherState(CLEAR,22,0.5,…)” aynı şey değildir. İkincisi daha basit ve eski kayıtta deterministiktir; birini seçin. Eski snapshot’ta sıcaklık/nem zaten var; onlardan türetmek daha tutarlıdır.
- **`remainingTicks`/`transitionTick` eksiği:** Eski kayıtta geçerli olay kalmadığından `remainingTicks=0` seçilirse bir sonraki tick'te hemen yeni hava üretilir; bu da eski kaydın uyandığı ilk günde beklenmeyen değişim yaratır. Belgelenmeli ve test edilmeli.
- **Yalnız v2→v3 testi var:** Kural 3 “v1 ve v2” diyor; kabul kriteri yalnız v1/v2/v3 okunabilirliğini genel söylüyor. Gerçek v1.0, v1.2, v1.3, v1.4 snapshot dosyalarını içeren fixture testleri gerekli. Test `v1 → decode → step` ve `v2 → decode → step`; `v3 encode→decode` aynı fingerprint; bozuk/kesik veri reddi.
- **“Aynı snapshot’ı üretiyor mu?”** ifadesi belirsiz: v2'den yükseltilen dünya, sıfırdan v3 ile kurulan dünyayla aynı geleceğe sahip olmak zorunda değildir. Doğru kabul: “v2 yüklenir, v3 olarak kaydedilir, iki kez yüklendiğinde aynı sonucu verir; boşluk/bozulma yok.”
- EventCategory Room'a kalıcı yazılacaksa **Room migration** testi yok; mevcut fallbackToDestructiveMigration kabul edilemez. Veritabanı şemasına yalnız `EventJournalEntity` değil; `SimEvent` codec ve `event_journal` eşlemeleri de güncellenmeli.

### 4.3 Catch-up API’si

- `partialState: WorldState?` **UI'a verilmemeli**: devasa, mutable, iş parçacığı güvenli değil ve `copy()` snapshot değil. Öneri: `CatchUpProgress(percent, processedTicks, totalTicks)` + tamamlanınca immutable `CatchUpSummary`. Ara UI'ya yalnız `total/remaining` yüzdesi gider; son `SimulationState` atomik teslim edilir.
- Akış `flowOn(Dispatchers.Default)`, iptal (kullanıcı hız değiştirdiyse/çıktıysa), mutex sahipliği düşünülmeli. Mevcut `SimulationController.loadAndCatchUp()` zaten 4.000 tick parçalı `yield` ediyor; yeni Flow bunu **değiştirmeli**, paralel ikinci bir catch-up yolu doğurmamalı. `BatchCatchUp.plan` tarihsel API'dir; `fromTick/toTick` imzası planla karıştırılmamalı.
- 576.000 tick = 8 saatlik 3600×; 2.000 ticklik 288 chunk. Her chunk `emit` edilecekse UI güncellemelerini ~6–10 Hz ile sınırlayın (StateFlow zaten sıkıştırır). “2.000'lik chunk” mevcut `CATCH_UP_CHUNK_TICKS=4000` ile değiştirilirken benchmark farkı ölçülmeli.
- Summary’nin “geçen gün” hesabı, koloni başına net nüfus, diapause giriş/çıkış sayısı için **önce/sonra snapshot** gerekir; kalıcı sayaçlar (stats) yoksa geçici farklardan türetileceği belirtilmeli.

### 4.4 Pil tasarrufu / akıllı hız profili

- K9’daki gibi `stopSelf` yalnız servisi durdurur; controller 20 Hz döngüsü süreç yaşadıkça devam eder. Ayrıca `AppContainer.init` uygulama her oluştuğunda `initialize()` çağırır; WorkManager işi uygulamayı uyandırdığında da controller çalışır. Yeni mod: `controller.pauseLoop()` / `resumeFromForeground()` / `persistAndStop()` gibi açık yaşam döngüsü, DataStore dinleyicisi, MainActivity onStart/onStop entegrasyonu, widget/worker süreçlerinin yan etkisi olmadan çalışması gerekir.
- `CheckpointWorker` pil tasarrufu modunda dünyayı ilerletmez; yalnız son checkpoint'i yazar. Uygulama açılışında offline catch-up yapılır; bildirim/özet bu farkı anlatmalı. “Her iki modda 15 dk güvenlik ağı” doğru olsa da pil tasarrufunun sağladığı tasarruf WorkManager uyandırmalarıyla sınırlıdır.
- **5 dakikalık periyodik iş yok.** Uzun gözlem modu için: ya WorkManager zincirleme one-time iş (mevcut Trivia deseni), ya da foreground service içi `lastCheckpoint` eşiği. Ayarın “10 dakika 3600×” ölçümü sim süresi mi gerçek süre mi? Ekranda/uygulama açıkken ölçülmeli; uygulama kapanınca kapanmalı.
- Pil tasarrufu ve sinematik/hands-free otomatik mod etkileşimi (servis durunca otomatik başlama) tanımsız.

### 4.5 Performans testi yanılgıları

- `FeromonHeatmapTest` determinizmi test edebilir; “60 FPS takılmıyor” iddiası birim testle kanıtlanamaz → Macrobenchmark/FrameMetrics/JankStats veya emülatör profili.
- `WidgetTest` Glance bileşenini doğrudan birim test edemez; instrumentation veya screenshot testi gerekir. 2×2/4×2 ayrı ölçü ve güncelleme gecikmesi test edilmeli.
- `AutoplayTest` gerçek Activity/Compose testi ister; `StateFlow<WorldState>` yok. `CameraDirectorTest` lerp sabitinin kare-hızına bağlılığını ölçmeli; dt bazlı formül istenmeli.
- 8 saatlik catch-up kabul kriteri doğru, fakat “instrumentasyon veya manuel emülatör” yeterli değil; gerçek cihazda süre + bellek + pil kaydı gerekir.

---

## 5. Arayüz, sinematik ve ürün eleştirisi

### 5.1 24 koloniyle uyumsuz varsayımlar

Prompt 6 koloniyi (15 çift) varsayıyor: “her koloni çifti için ilişki kartı” 15 kart eder. 2.0 hedefi 24 kolonide bu **276 çift** olur; panel kullanılamaz hale gelir. Çözüm: panel yalnız seçili mahalle + aktif savaş/ateşkes/sürtüşme çiftlerini göstersin; “tümü” gerektiğinde arama/filtre ve en çok etkileşenlerle sınırlanmalı. Ayrıca mevcut `RelationsPanel`/`RelationsCard` tekrar yazılmamalı; bileşen yeniden kullanılmalı.

### 5.2 Kamera ve jest durum makinesi eksik

- `FREE`, `FOLLOW`, `CINEMATIC` iyi bir başlangıç; fakat `Photo Mode`, `Feed Tray`, `Long-press Nest Lens`, `drag to release camera lock`, “dokununca normal moda dön, 30 sn sonra tekrar sinematik” aynı ekranda çakışan niyetlerdir. Tek bir öncelikli durum makinesi yazılmalı:
  `interaction = Free | Follow(antId) | Cinematic | Photo | Feed | NestLens`. Aynı anda yalnız biri; `tap`ın ne yapacağı moda göre açık. “Herhangi bir yere dokunma” besin bırakmayı, karınca seçmeyi veya altyazıyı kapatmayı da tetikleyebilir; hedefli bir “HUD'u geri getir” bölgesi ya da ilk anlamlı jest seçilmeli.
- `lerp(current, target, 0.15f)` her karede sabit → 30 FPS'te 60 FPS'ten farklı hız demektir. Zaman tabanlı yumuşatma kullanılmalı: `alpha = 1 - exp(-dt / tau)` (ör. `tau` 0.25 sn). Directör “sahne süresi 15 sn” da sim tick / gerçek saniye karışımı taşımamalı; süre gerçek zamanlı UI saniyesi mi?
- “breathing” zoom ve vinyet “hareketi azalt”ta kapanmalı. Fotoğraf modunda `AnimatedVisibility` HUD gizlenince oyun kare akışı durmamalı; screenshot paylaşımında UI overlay'leri mi yoksa yalnız dünya mı olacak, belirtilmeli.
- “Belgesel zaman çizelgesi” **geri sarma değildir**; olayın olduğu yere kamera odaklanır, o anı yeniden oynatamaz. UI bunu “olaya git” olarak etiketlemeli; gerçek replay saklanan kareler/deltalar gerektirir.

### 5.3 Olay altyazısı ve yönetmen

- Altyazılar `EventJournal`dan değil, canlı `world.events` halka tamponundan gelen **yeni** olaylardan beslenmeli; Room'a her tick yazılmaz. Event ID/tick bazlı tekrar önleme, tier reset, uygulama açılışında geçmiş olayları altyazı olarak basmama tanımlanmalı.
- Prompt “aynı anda en fazla 2 altyazı, 4 saniye kalır, fade-out” der; kuyruk davranışı (biri gelirse diğerini kısaltma, kritik olay önceliği, ekran okuyucu bildirimi) eksik. Altyazılar tek belge dili değil; `UiText`/strings ve %1$s koloni adı yerlileştirmesi gerekir.
- “SplitMix64 ile deterministik tie-break” UI'da gereksiz bir simülasyon bağımlılığıdır; `hash(eventId, tick, seed)` yeterlidir. Puanlama aynı olaylar için deterministik olabilir; kamera animasyonunun gerçek zamanlı FPS'e bağlı olması kaçınılmazdır; test yalnız hedef sırasını doğrular.
- `cinematic_autoplay` açılışta cihazı otomatik sinematik moda alır; Ayarlar'da açık/kapalı, ilk kurulumda varsayılan kapalı, “dokununca çık” ve 30 sn geri dönüş gibi kararlar kullanıcı testiyle doğrulanmalı. Aksi halde kullanıcı bir karıncaya dokunmak istediğinde sürekli filmden çıkıp tekrar filme girme hissi yaşar.

### 5.4 Fotoğraf modu, PNG export, widget

- **PNG export:** Canvas'ı PNG'ye çevirmek için ekran görüntüsü almak yerine dünya içeriğini hedef çözünürlüklü offscreen `Bitmap`'e yeniden çizmek gerekir; overlay (seed, fingerprint, tick, tarih) ayrı çizilir. Android 29+ `MediaStore.Images` kullanılabilir; API 26–28 için `WRITE_EXTERNAL_STORAGE` izni veya uygulama özel dizini/SAF gerekir. Prompt hiçbirini söylemiyor. Ayrıca WorldWidth 1400×2520 dışında seçili kamera kadrajı mı, tüm dünya mı? Netleştirilmeli.
- **Widget:** yalnız bağımlılık eklemek yetmez: `GlanceAppWidgetReceiver` manifest kaydı, `res/xml` appwidget-provider (min resize 2×2, 4×2), önizleme, güncelleme (`updateAll`), hızlı ayarlara/nasıl seçileceğine dair tercih akışı, cihaz yeniden başlatma/uygulama güncellemesi sonrası davranışı gerekir. `CheckpointWorker` yalnız 15 dk'da çalışır; widget güncelleme gecikmesi 15 dakikaya kadar çıkabilir; kullanıcı bunu beklemeli.
- Widget'ta “seçili koloni” kavramı uygulamadaki seçimle DataStore üzerinden paylaşılmalı; widget kendi seçimini yapamazsa uygulama açılmadan seçim değiştirilemez. “Kullanıcı widget'tan koloni seçebilsin” için configuration activity veya ilk açılışta tercih gerekir.

### 5.5 Erişilebilirlik

- “prefers-reduced-motion” Android'de doğrudan bir API değildir; `AccessibilityManager`/`Settings.Global.ANIMATOR_DURATION_SCALE` ve Compose `LocalMotionDurationScale` üzerinden kullanıcı ayarına bağlanmalı. Yalnız animasyon kapatma değil; sinematik kamera hareketi, zoom breathing, parçacık, subtitle geçişi de kapsanmalı.
- Renk körü paleti yalnız feromon için değil, `RivalryPhase` yayları, event kategorileri ve subtitle renkleri için de biçimsel kodlama (desen/ikon) gerektirir. Mevcut ilişki renkleri zaten biçim işaretli; bu korunmalı.
- TalkBack: photo mode, widget, subtitle, heatmap toggle, focus/tracking için içerik açıklamaları; 3B Nest Lens için tam alternatif metin/2B yedek; motion kullanıcı ayarı; 48 dp; 200% font. Promptta neredeyse yok.

### 5.6 Ses

- Mevcut v1.4 sesi: tek sentetik 6 sn'lik WAV, `MediaPlayer`, `DisposableEffect`; uygulama arka plana alınınca composable dispose olmadığı için sesin durup durmadığı ayrı yaşam döngüsü işidir. “onStop'ta tüm sesler durur, onStart'ta kaldığı yerden devam eder” için `LifecycleEventObserver`/ProcessLifecycleOwner ve `AudioFocus` tanımlanmalı.
- “Yuva zoom ≥2.5×: toprak kazı + koloni fısıltısı” bir doğa kaydı değil, stilize model; bu açıkça belirtilmeli. Yeni seslerin kaynağı/lisansı, OGG/Opus varlıkları, kanal sayısı, bellek, gapless loop, cihaz sesi azaltma davranışı yok. “Gece yarısı sessizlik” ile “gece çırcır böceği aynı kalır” cümleleri de çelişik.

### 5.7 Test edilebilirlik ve dosya yolları

- `:app/cinematic/CinematicDirector.kt` ve `:app/ui/cinematic/...` gerçek kaynak yolu değil; `app/src/main/kotlin/com/formicarium/app/...` altında paket adıyla belirtilmeli. Prompt “tam dosya yolu” istiyor ama örnekler mecazi.
- `EventJournal` DB, `UiText`, `LiveObserverScreen` (1.759 satır) gibi mevcut monolit; sinematik/ses/heatmap eklemek dosyayı daha da büyütür. Önce `:feature:*`/`render` ayrıştırması yapılmadan bu değişiklikleri aynı dosyaya yığmak bakım maliyetini artırır.

---

## 6. Promptun kapsamadığı 2.0 hedefleri

| Kullanıcının daha önce istediği | Promptta var mı? |
|:--|:--|
| 1 km² alanda galaksi kümesi gibi **daha fazla koloni** (24 hedefi) | **Yok**; motor 6 koloni, 60×40 saha varsayımında kalıyor |
| Gerçek **3 boyutlu yuva içleri** / Nest Lens | **Yok**; yalnız 2B canlı görünüm ve “zoom ≥2.5× ses” var |
| Arayüzün baştan ciddi yenilenmesi, Saha/Atlas/Defter IA'sı, tasarım sistemi | **Yok**; mevcut `LiveObserverScreen`e düğmeler ekliyor |
| Karıncaların doğal yürüyüşünün motor görevine bağlanması | Kısmen (diapause'da izlenen bireyler) ama genel hareket/davranış yok |
| Gerçek çok katmanlı **adaptif ses tasarımı** (planlı) | Kısmen; basit hava haritası; kaynak/lisans/odak yok |
| Immutable snapshot, 24 koloni LOD motoru, modül ayrıştırması, v3 göçü | Yok; codec v3 var, fakat mimari sabit ve `state.copy` hatalı |
| Erişilebilirlik, tablet/yatay, Tipografi/tasarım token'ları | Çok sınırlı (reduced motion + renk paleti) |

**Sonuç:** Promptun adı “Formikarya v2.0” olsa da kapsamı **2.0 planının sıfırıncı ve birinci katmanına (ekosistem derinliği) + sinematik moda** denk gelir. Bu çok değerli bir **v1.5 “Ekosistem + Sinematik” sürümü** olabilir; onu “2.0” diye etiketlemek kullanıcı beklentisiyle çelişir.

---

## 7. Ne yapılmalı? Birleştirme önerisi

### 7.1 Olduğu gibi kabul edilebilecekler

- `EventCategory` fikri — **fakat `EventType`'tan türetilmiş**; eski kayıtlar tipten eşlenir.
- Ayrı hava RNG alt akışı, weather engine kavramı, diapause, nuptial flight, aphid, veraset, bozulma.
- Codec v3 ve eski sürüm okuma; ancak göç fixture'ları ve net varsayılan politikasıyla.
- Catch-up yüzdesi/özeti (UI'a sadece ilerleme; `partialState` yok).
- Pil tasarrufu **kavramı**; uygulanışı yeniden tasarlanmalı.
- Takip kamerası, “yokluğunuzda” özeti, HUD gizleme, PNG dışa aktarma (izinli/offscreen), Glance widget, EventCategory filtreleri, yönetmen/senaryo paneli/altyazı/zaman şeridi fikirleri, feromon heatmap, katmanlı ses.

### 7.2 Önce düzeltilmesi zorunlu maddeler

1. Gerçek sınıf/alan adları: `Colony`, `SimEvent`, `SimCalendar`, `EventJournalEntity`, `EnvironmentState`.
2. **Tek hava modeli**: `EnvironmentState` + `WeatherState` birleştirilir; mevcut CLOUDY/COLD_SNAP/SNOW, sıcaklık/nem alanları, `UiText` ve `EnvironmentRules` faktörleri taşınır.
3. `EventCategory` olay tipinden türetilir; Room şeması ve eski kayıt eşlemesi yazılır.
4. `AphidPatch` dünya seviyesine, `Long` sahiplikle, sayısal emekle; `alateCount` nüfus muhasebesi ve mevcut nuptial kuralıyla uzlaştırılır; `orphanCounter` mevcut `orphanedTick` ile birleştirilir.
5. Ateşkesin `activeWar=false + truceUntilTick` olarak yazılması; diapause histerezisi; bozulma sahipliği/ömür politikası.
6. `CatchUpProgress.partialState` kaldırılır; `SimulationState.copy()` snapshot sanılmaz; UI’a immutable `WorldFrame`/özet gider.
7. Pil tasarrufu için controller yaşam döngüsü yazılır; 5 dk periyodik WorkManager yanılgısı düzeltilir; `AppContainer.init`/`SimulationService`/`MainActivity` akışı tanımlanır.
8. Dilde gerçek klasörler: `values` = EN, `values-tr` = TR; olay metinleri `UiText`'e.
9. Kamera zaman tabanlı yumuşatma; durum makinesi (Free/Follow/Cinematic/Photo/Feed/Lens); “replay” değil “olaya git”.
10. Heatmap gerçek 60×40 pheromone grid'inden türetilir (4×4 blokta 15×10); FPS/pil iddiaları Macrobenchmark ile doğrulanır.

### 7.3 Yeni yol haritasına yerleştirme

| Prompt parçası | Yeni rotadaki yeri | Not |
|:--|:--|:--|
| Faz 0 + Faz 1 (hava/diapause/nuptial/aphid/veraset/bozulma) | **v1.5 “Ekosistem”** — 2.0'dan önce | 2.0'ın LOD/24 koloni dünyasını besleyecek mekanikler; mevcut test tabanı ve göç altyapısıyla uygulanmalı |
| Faz 2 codec/catchup/pil | **v1.5 temel** + 2.0 motorunun ön koşulu | v3 codec, immutable snapshot, flow; `fallbackToDestructiveMigration` kaldırılması burada zorunlu |
| Faz 3 takip/özet/foto/widget/filtre/erişilebilirlik | **2.0 UI geçişiyle birlikte**; widget/foto 2.1'e ayrılabilir | Yeni Saha/Atlas/Defter IA'sıyla çakışmasın; kavramları yeniden kullan |
| Faz 3.5 sinematik | **2.0 “Yönetmen” sütunu** | Plan §3.5 ile birleştir; durum makinesi ve 24 koloni paneli revizyonu şart |
| Faz 4 feromon + ses | **2.0 görsel/duyusal katman** | 24 koloni + GPU render bütçesi içinde; gerçek pheromone grid boyutuyla |
| 1 km²/24 koloni/3B Nest Lens/yeni IA | **2.0 çekirdeği** | Promptta yok; planın P0 maddeleri olarak kalır |

### 7.4 Düzeltilmiş “Faz 0” taslağı (özet)

1. `EventCategory` enumunu `EventType.category` uzantısıyla ekle; DB'ye ayrı kolon eklemek yerine önce türet; Room migration planla.
2. `EnvironmentState`'i genişlet veya onunla değiştir: tek `WeatherState`; eski 6 hava değerini eşle; mevcut RNG akışına dokunmadan yeni alt akışı `SplitMix64` türetimiyle kur.
3. Gerçek `Colony` alanları: mevcut `orphanedTick` ile uyumlu veraset; `alateCount` nüfus dışı mı, içi mi kararlaştır; `WorldState`/`Landscape` düzeyinde aphid düğümleri.
4. Sürümlenmiş fingerprint, alt akış testleri, gerçek v1/v2 fixture'ları, `state.copy` yerine immutable snapshot sözleşmesi.
5. Test komutları: JVM + `:core:data:testDebugUnitTest` + `:app:testDebugUnitTest`; ayrıca `connectedDebugAndroidTest`, lint, Macrobenchmark hedefleri.

### 7.5 Düzeltilmiş kabul kriteri örnekleri

- “Aynı seed + aynı tick + aynı motor sürümü → aynı fingerprint; farklı chunk boyutu/Flow kullanımı aynı sonuç.”
- “v2 kaydı yüklenir, v3'e yazılır, tekrar yüklenir aynı fingerprint; sıfırdan kurulan v3 dünyasıyla aynı geleceği üretmesi beklenmez.”
- “Catch-up sırasında UI yalnız ilerleme yüzdesini ve tamamlanmış `CatchUpSummary`'yi görür; mutable `WorldState` UI'a verilmez.”
- “Pil tasarrufu modunda controller durur; uygulama açıldığında yalnız catch-up çalışır; WorkManager 15 dk güvenlik ağı yalnız son checkpoint'i yazar.”
- “Lens/heatmap/ses performansı referans cihazda Macrobenchmark göstergeleriyle ölçülür.” 

---

## 8. Sonuç

Promptun ürün hayal gücü güçlü, fakat uygulama sözleşmesi olgun değil. En iyi kullanımı:

1. **Önce bu belgedeki K1–K14 düzeltmeleriyle yeniden yazmak**;
2. Ekosistem mekaniklerini **v1.5** olarak, mevcut planın Faz 1 temel sürümüyle uygulamak;
3. Sinematik modu **2.0'ın Yönetmen sütunu** olarak plana entegre etmek;
4. 1 km² / 24 koloni / gerçek 3B Nest Lens / yeni bilgi mimarisi hedeflerini **2.0 çekirdeğinden çıkarmamak**.

> **Tek cümle:** Güzel bir fikir listesi; ama “v2.0 için tek parça, eksiksiz uygulama promptu” değil. Düzeltmelerle birlikte 2.0 planının en değerli ekosistem ve sinematik omurgası olur.
