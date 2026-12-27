# Formikarya v2.0.6 — İlk ölçüm: Macrobenchmark

2.0.5’in uygulama davranışı korunur; bu bakım sürümü depoya **Macrobenchmark** modülünü ve ilk soğuk açılış ölçümünü ekler.

## Eklenenler

- **`:macrobenchmark` modülü**: `com.android.test`, `targetProjectPath = ":app"`, self-instrumenting; app tarafında release tabanlı, debug imzalı `benchmark` build type.
- **StartupBenchmark.coldStartup**: `StartupTimingMetric`, `StartupMode.COLD`, `CompilationMode.Partial()`, 5 yineleme.
- **İlk sonuç (wyrm36 AVD, API 36, 4 çekirdek, 2 GB RAM, yazılım GPU, emülatör uyarıları bastırılmış):**
  - `timeToInitialDisplayMs` medyanı **1.120,3 ms**
  - min 1.040,6 ms · max 1.276,1 ms · CV 0,082
  - 5/5 yineleme geçti.
- **Önemli sınır:** Bu süre **ilk karenin** görünme süresidir; dünyanın tamamen yüklenmesi değildir. Yükleme ekranı hemen gelir; dünyanın hazır olması emülatörde 30–40 s sürmektedir ve bu benchmark tarafından ölçülmemiştir.
- Ayrıntı ve ham veri yolu: [macrobenchmark-v2.0.6.md](macrobenchmark-v2.0.6.md)
- FPS/jank (ayrı manuel ölçüm): ~41,2 FPS, p50 44 ms — 60 FPS hedefi hâlâ karşılanmadı ([performance-v2.0.5.md](performance-v2.0.5.md)).

## Doğrulama

- `:macrobenchmark:assembleBenchmark` başarılı.
- `:macrobenchmark:connectedBenchmarkAndroidTest`: **1/1 test geçti** (5 yineleme).
- JVM testleri: **99 / 99** (uygulama kodu değişmedi).
- Release APK metadata/versiyon: 2.0.6 / versionCode 12.

## APK

- `artifacts/formikarya-v2.0.6.apk` · **14.142.097 bayt**
- SHA-256: `bdf4420d00bff5373b62d9b903d7810212bbac722acb7a6c268faab12ee704ea`
- Paket: `com.formicarium.app` · versionName `2.0.6` · versionCode `12` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh; LOD remains render-only; WorldFrame UI migration is incomplete; no separate design-system module or dedicated tablet navigation; no physical-device FPS/battery measurement and no full-world-load or catch-up benchmark; no 2.1 features. This release adds the Macrobenchmark module and measures first-frame cold startup on the emulator only.
