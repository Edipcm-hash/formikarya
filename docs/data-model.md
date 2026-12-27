# Formikarya (Formicarium) — Veri modeli (v1.3)

Bu belge, **uygulanan** domain modelini ve **uygulanan** Room kalıcılığını anlatır. İlk tasarımdaki normalize edilmiş delta tabloları (`brood_cohorts`, `observed_ants`, `nest_grids`, `pheromones`, `rivalries` …) v1.0'da ayrı Room tabloları olarak açılmadı; bu veriler sürümlü ikili checkpoint BLOB'unun içinde tutulur. Gerekçe: tam durumun tek kodekle bütünlüklü geri yüklenmesi ve sınırlı geliştirme süresinde hata riskinin azalması.

**v1.3 — Rivalry alanları ve kodek sürümü:** Her `Colony.rivals[otherId]` artık `hostility`, `battles`, `lastBattleTick`, `activeWar` yanında `skirmishes`, `lastSkirmishTick`, `truceUntilTick`, `lastContactTick`, `firstContactTick`, `foodStolenWde` taşır. Evre (`RivalryPhase`) kalıcı değil, `phaseAt(tick)` ile türetilir. `SimulationStateCodec.VERSION = 2`; v1 (v1.0–v1.2) kayıtları okunabilir, eksik komşuluk alanları varsayılan (0 / -100000 / -1) başlar. `EventType` sonuna `FIRST_CONTACT`, `BORDER_SKIRMISH`, `TRUCE_SIGNED` eklendi; eski olay oridnalleri değişmedi. `Colony.stats` değişmedi; toplam yağma ilgili Rivalry yönünde tutulur.

## 1. Uygulanan domain modeli (saf Kotlin)

İlişkiler:

```
SpeciesProfile (1) ──< Colony (0..6)
Colony (1) ──< BroodCohort
Colony (1) ──< Ant (gerçek kraliçeler + sınırlı gözlem örneklemi)
Colony (1) ──< ColonySample (tarihçe halkası)
Colony (1) ──  NestGrid ──< Chamber
Colony (1) ──  PheromoneMap (trail + alarm)
Colony (1) ──< Rivalry
WorldState (1) ──< Colony (6)
WorldState (1) ──  ForagingGround ──< FoodPatch
WorldState (1) ──< SimEvent (≤600)
```

### `CasteCounts` — kesin nüfus

`queens, workers, soldiers, scouts, nurses` (Int). Türetilen: `adults`, `nonQueenWorkforce`. `add(role, n)` ve `removeUpTo(role, n)` negatif değere düşürmez.

### `Ant` — birey

`id, colonyId, role, ageDays, energy, task, position (GridPoint), health, carriedLoad?, fieldPosition?, representative`.

* Kraliçe: `representative=false`, daima gerçek birey.
* İşçi/asker/kaşif/bakıcı: `representative=true`, gerçek sayımlardan orantılı seçilen en fazla 48 bireylik gözlem örneklemi. Nüfus toplamı `CasteCounts`'tan gelir.
* Rol/görev enumları: `AntRole {QUEEN, WORKER, SOLDIER, SCOUT, NURSE}`; `AntTask {QUEEN, NURSING, FORAGING, SCAVENGING, EXCAVATING, STORING, PATROLLING, DEFENDING, MIDDEN, SCOUTING, IDLE}`.

### `BroodCohort` — kuluçka envanteri

`id, stage (EGG/LARVA/PUPA), ageDays, effectiveDevelopmentDays, count, health, ageSinceStageChangeDays`. Günlük yumurtalar gün sonunda tek `EGG` kohortunda birleşir; her yumurta ayrı nesne değildir.

### `Colony`

| Grup | Alanlar |
|:--|:--|
| Kimlik | `id, profile, entrance, foundedTick, alive, orphanedTick?, collapsedTick?` |
| Nüfus | `counts, ants, brood` |
| Kaynak | `food, middenLoad, nest, pheromones, territoryShare` |
| Fizyoloji | `morale, health, stress, hungerDays, proteinStress, pendingEggs, infection(type, load, daysActive)` |
| Üreme | `traits, soldierTargetFraction, recentAttackPressure, lastNuptialFlightYear` |
| Yuva/ilişki | `excavationUnits, rivals, lastForagedPatchId?, lastDayProcessed` |
| Kayıt | `history, stats, deathCarry` |

Türetilen: `status` (`ACTIVE`, `ORPHANED`, `COLLAPSED`), `broodCount`, `totalPopulation()`, `foodTotalWde()`, `foodCapacityWde()`.

`ColonyTraits`: `maturePopulationTarget, workerLifespanDays, soldierLifespanDays?, queenLifespanDays, eggRateCapacityPerDay, developmentDays` — her koloni için tür aralığından tohumlu RNG ile seçilir.

`ColonyStats`: `eggsLaid, births, deathsNatural, deathsStarvation, deathsDisease, deathsBattle, deathsOldAge, foodCollectedWde, foodConsumedWde, battlesWon, battlesLost, enemiesKilled, queensLost, excavationCells, maxPopulation`. `deathsNatural` doğal ölüm toplamıdır; açlık/hastalık/yaşlılık bunun alt nedenleridir, toplanırken tekrar sayılmamalıdır. `deathsBattle` ayrıdır.

### `FoodInventory` ve `FoodKind`

`FoodKind = HONEYDEW, PREY, SEEDS, FUNGUS`. `FoodInventory(honeydew, prey, seeds, fungus)` — tümü Double, **WDE** (işçi-günü eşdeğeri) birimi. `add, take, total, clampToCapacity`. Depo kapasitesi = günlük enerji talebi × türün `storageDays` politikası.

### `NestGrid`

`width=200, height=120, depthCm, cells, humidity, temperatureC, chambers, expansionQueue, initiallyCarvedCells`. Hücre türleri `ChamberType {ROCK, TUNNEL, ENTRANCE, QUEEN_CHAMBER, EGG_CHAMBER, LARVA_CHAMBER, PUPA_CHAMBER, FOOD_STORE, MIDDEN, FUNGUS_GARDEN}`. `Chamber(type, center, radiusX, radiusY)`. Odalar elips biçimlidir; tüneller Bresenham ile açılır. Kalan hücreler genişleme kuyruğundadır ve `excavateNext()` ile açılır.

Kalıcılık kodeği için `snapshotCellTypes()`, `snapshotExpansionQueue()` ve `restoreSnapshot(...)` yardımcıları vardır; bunlar simülasyon mantığını değiştirmez.

### `PheromoneMap`

`width, height, trail: FloatArray, alarm: FloatArray` (0..100). `depositTrail/ depositAlarm`, `strongestTrailAround`, `decayAndDiffuse(trailRetention, alarmRetention, diffusion)`, `totalTrail/totalAlarm`. Günlük varsayılan: trail tutunması %55, alarm %35, difüzyon %12.

### `ForagingGround`

`width, height, patches, influence`. `FoodPatch(id, kind, position, amountWde, capacityWde, regenerationPerDay)`. `Rivalry(hostility, battles, lastBattleTick, activeWar)`.

`ForagingGround` günlük hasatçı kümelerini tutar; `snapshotHarvesters/ restoreJournalState` kodek için geri yükler. `territoryShares()` etki haritasında en yüksek değere sahip kolonilerin payını döndürür (toplam 1 veya hiç etki yoksa 0).

### `WorldState`, `EnvironmentState`, `WorldConfig`

`WorldState(seed, config, environment, colonies, ground, events, tick, nextEntityId, lastDayIndex, lastSimYear)`.
`EnvironmentState(dayOfYear, year, hourOfDay, season, airTemperatureC, deepSoilTemperatureC, humidityPercent, rainfallMm, weather, daylightHours, dailyMeanTemperatureC, dailyMeanHumidityPercent)`.
`WorldConfig(nestWidth=200, nestHeight=120, fieldWidth=60, fieldHeight=40, focalAntsPerColony=48, eventLogCapacity=600, historyCapacity=400, worldWidthCells=200, worldHeightCells=120)`.

### `SimEvent` ve `ColonySample`

`SimEvent(id, tick, type, importance, colonyId?, otherColonyId?, data: Map<String,String>)` — metin yok; i18n uygulama katmanında.
`ColonySample(tick, dayIndex, queens, workers, soldiers, scouts, nurses, eggs, larvae, pupae, foodTotalWde, morale, health, territoryShare)`.

### Kural nesneleri

`SpeciesCatalog`, `CalendarRules`, `EnvironmentRules`, `ColonyBiology`, `ForagingRules`, `DiseaseRules`, `CombatRules`, `RandomSource`.

## 2. Uygulanan Room şeması (`FormicariumDatabase`, v1)

`@Database(entities = [SimulationSnapshotEntity, EventJournalEntity, HistoryJournalEntity], version = 1, exportSchema = true)`. Şema `core/data/schemas/` altına KSP tarafından dışa aktarılır.

### `simulation_snapshot`

| Sütun | Tip | Not |
|:--|:--|:--|
| `id` | Int | PK, tek satır = 1 |
| `tick` | Long | Snapshot tick'i |
| `seed` | Long | Dünya tohumu |
| `savedAtEpochMs` | Long | Offline süre hesabı için duvar saati |
| `formatVersion` | Int | Şu an 1 |
| `checksumCrc32` | String | Payload CRC32 (hex) |
| `payload` | ByteArray (BLOB) | `SimulationStateCodec.encode(state)`; GZIP'li ikili format |

Kodek biçimi: sihirli sayı `0x464D4301` (FMC\1), sürüm `1`, RNG durumu, `carrySimSeconds`, `WorldState` (config, environment, ground, colonies, events). Tüm kohortlar, gözlem bireyleri, yuva hücreleri/iklimi/kuyruğu, feromon dizileri, etki haritaları, günlük hasatçı kümeleri, ilişkiler, istatistikler, ölüm artıkları ve tarihçe kapsanır. Bozuk/kesik/yanlış sürümlü kayıt `IllegalArgumentException` ile reddedilir; repository yeni dünya başlatır.

### `event_journal`

PK `id`; index `tick`. Sütunlar: `id: Long, tick: Long, type: String, importance: String, colonyId: Long?, otherColonyId: Long?, data_json: String, savedAtEpochMs: Long`. `@Insert(IGNORE)` ile append-only. UI şu an güncel olayları doğrudan durumdan okur; jurnal kalıcı denetim/gelecekte bildirim ve geçmiş ekranları içindir.

### `history_journal`

PK `(colonyId, dayIndex)`. Sütunlar: `colonyId, dayIndex, tick, adults, brood, population, foodTotalWde, morale, health, territoryShare`. `@Insert(REPLACE)` ile gün sonu satırı güncellenir. Domain'deki `history` halkası 400 günle sınırlıdır; Room jurnali daha uzun geçmişi koruyabilir.

### Tercihler — DataStore (`formikarya_prefs`)

`language` (`system|tr|en`, varsayılan `system`), `observation_rate` (`REAL_TIME|ACCELERATED|TIME_LAPSE`, varsayılan `TIME_LAPSE` / 3600×), `notifications_enabled` (varsayılan true), `last_trivia_at`, `last_trivia_index`. Bunlar kullanıcının izleme tercihleridir; hiçbiri simülasyon kuralı değildir.

### Kaldırılan/ertelenen normalize tablolar

İlk mimari taslağındaki `colonies`, `brood_cohorts`, `observed_ants`, `chambers`, `nest_grids`, `pheromones`, `food_patches`, `rivalries`, `history_samples`, `world_deltas` tabloları v1.0'da **yoktur**. Aynı veriler checkpoint kodeği ve jurnal tablolarında tutulur. Tam normalize şema, tick başına delta yazımı ve SQL tabanlı kısmi okuma ileride ayrı bir sürümde ele alınmalıdır (şema sürümü artırılarak).

## 3. Repository sözleşmesi

`SimulationRepository`:
* `loadOrCreate(): Loaded(state, savedAtEpochMs, wasNew, saveRecoveredFromCorruption)` — snapshot varsa çözer, yoksa/bozuksa tohumlu yeni dünya kurar.
* `checkpoint(state, savedAtEpochMs)` — tek Room transaction: snapshot yaz, yeni olayları `IGNORE` ile ekle, tarihçe satırlarını `REPLACE` ile ekle.
* `recentEvents(limit)`, `history(colonyId)`, `eventCount()` — jurnali okuma (test/gelecek kullanım).
* `wipeForTests()`.

Kontrolcü tam checkpoint'i 20 saniyede bir veya ≥480 tick'te bir yazar; tick başına DB yazımı yoktur. `loadOrCreate` sırasında saat `clock()` ile enjekte edilir (test edilebilirlik).

## 4. Bilgi kümesi

`app/src/main/assets/trivia.tsv` — başlık satırlarıyla birlikte **2.216 satır (2.214 kayıt)**, 427 KB. Sütunlar: `id, text_tr, text_en, source`. Kayıtların 14'ü tür dokümanına dayanan özenli notlar, 2.200'ü GBIF Backbone Taxonomy'den (CC BY 4.0) 1.100 kabul edilmiş karınca türünün cins üyeliği ve authorship bilgisidir. Üretim betiği: `tools/build_trivia.py`. Uygulama çalışırken ağ erişimi kullanmaz; kaynak alanı her kayıtta gösterilir.
