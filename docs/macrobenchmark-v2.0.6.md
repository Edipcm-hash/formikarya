# Formikarya 2.0.6 — Macrobenchmark soğuk açılış ölçümü

`:macrobenchmark` modülü eklendi. İlk benchmark **soğuk açılışta ilk karenin görünme süresini** ölçer; 24 kolonili dünyanın tamamen yüklenip etkileşime hazır olma süresini ölçmez.

## Modül

- `macrobenchmark` Android test modülü, `targetProjectPath = ":app"`, self-instrumenting.
- `StartupBenchmark.coldStartup`: `StartupTimingMetric`, `StartupMode.COLD`, `CompilationMode.Partial()`, 5 yineleme.
- App tarafında `benchmark` build type eklendi (release tabanlı, debug imzalı, debuggable değil).
- Emülatörde resmî benchmark hatasının engellememesi için `androidx.benchmark.suppressErrors=EMULATOR` kullanıldı; bu nedenle sonuç **cihaz performansı olarak yorumlanmamalıdır**.

Komut:

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot'
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest --console=plain
```

## Sonuç (wyrm36 AVD, Android 16/API 36, 4 çekirdek, 2 GB RAM, yazılım GPU)

| Metrik | Değer |
|---|---:|
| timeToInitialDisplayMs — medyan | **1.120,3 ms** |
| Minimum | 1.040,6 ms |
| Maksimum | 1.276,1 ms |
| Yinelemeler | 1276,1 · 1040,6 · 1120,3 · 1064,5 · 1144,5 ms |
| Varyasyon katsayısı | 0,082 |
| Çalışma durumu | 5/5 yineleme, geçti |

Ham veri: `macrobenchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/wyrm36(AVD) - 16/com.formicarium.macrobenchmark-benchmarkData.json` (çalışma çıktısı; depoya commit edilmedi). JUnit sonucu: `macrobenchmark/build/outputs/androidTest-results/connected/benchmark/TEST-wyrm36(AVD) - 16-_macrobenchmark-.xml`.

## Sınırlar

- Bu ölçüm **ilk kare** süresidir; uygulama yükleme ekranını hemen gösterir. Dünyanın gerçekten hazır olması emülatördeki manuel gözlemde 30–40 saniye sürmüştür; bu süre bu benchmark tarafından ölçülmedi.
- İlk kare sonrası FPS/jank ayrı olarak `dumpsys gfxinfo` ile ölçüldü: [performance-v2.0.5.md](performance-v2.0.5.md) — ~41,2 FPS, p50 44 ms, hâlâ 60 FPS hedefinin altında.
- Fiziksel cihaz ölçümü yoktur. Emülatör uyarıları bastırıldığı için sayılar yalnız bu emülatör koşuluna aittir.
- Dünya yükleme/catch-up, kullanıcı etkileşimi veya pil tüketimi için benchmark yoktur.
