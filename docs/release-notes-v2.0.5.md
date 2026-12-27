# Formikarya v2.0.5 — Daha sakin uzak saha

2.0.4’ün uzak görünüm render LOD’ine, uzak bakışta ilişki yaylarını sınırlayan ikinci bir optimizasyon ekler. Büyük kapsam açıkları (gerçek Filament Lens, motor içi LOD, tam WorldFrame UI geçişi, Macrobenchmark, 2.1 özellikleri) değişmedi.

## Eklenenler

- **Uzak LOD ilişki sınırı:** 24 kolonili sahnede `cameraScale < 1.1f` iken ilişki yayları yalnız aktif savaş/ateşkesler ve seçili koloninin gergin/sürtüşmeli bağlarından `hostility` sırasına göre **en fazla 6’sı** çizilir. Zoom ≥1.1’de normal çizim geri gelir.
- **Emülatör ölçümü (aynı koşullar; yeni dünya oturumu):**
  - 2.0.4 → 2.0.5: 738 → **824 kare / 20 s**, ortalama ~36,9 → **~41,2 FPS**
  - p50 48 → **44 ms**, p90 57 → 53 ms, p95 61 → 57 ms, p99 73 → 61 ms
  - janky kare %61,38 → **%44,05**, kaçırılan Vsync 336 → 216
  - 2.0.3’ten toplam: ~30,1 → ~41,2 FPS; p50 61 → 44 ms
  - Ayrıntı: [performance-v2.0.5.md](performance-v2.0.5.md)
- Ölçümler yazılım GPU’lu emülatörde, farklı dünya oturumlarında yapıldı; yön gösterir, kontrollü A/B değildir. **60 FPS hedefi hâlâ karşılanmadı** (p50 44 ms; hedef 16,7 ms). Fiziksel cihaz GPU/pil ve Macrobenchmark yok.

## Doğrulama

- JVM testleri: **99 / 99**
- Emülatör app instrumentation: **8 / 8** (ilişki LOD değişikliğiyle)
- Lint (debug + release): 0 hata.
- APK metadata ve imza doğrulandı.

## APK

- `artifacts/formikarya-v2.0.5.apk` · **14.142.097 bayt**
- SHA-256: `6121d9edcd605d14d5219498e4fb6e13425e1e2bb5943ed5c4da2e95567e927a`
- Paket: `com.formicarium.app` · versionName `2.0.5` · versionCode `11` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Same honest limits: Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh; LOD remains render-only (all 24 colonies simulated in detail); WorldFrame UI migration is incomplete; no separate design-system module or dedicated tablet navigation; no Macrobenchmark or physical-device FPS/battery measurement; no 2.1 features. The real v1.4.0 snapshot fixture test remains included.
