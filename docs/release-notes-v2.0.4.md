# Formikarya v2.0.4 — Uzak bakışta daha hafif saha

2.0.3’ün üzerine render LOD iyileştirmesi getiren bakım sürümü. Büyük kapsam açıkları (gerçek Filament Lens, motor içi LOD, tam WorldFrame UI geçişi, Macrobenchmark, 2.1 özellikleri) değişmedi.

## Eklenenler

- **Uzak görünüm render LOD’si:** 24 kolonili sahnede `cameraScale < 1.1f` iken seçili olmayan kolonilerin ağır yuva bitmap’i, radyal hale ve ayrıntılı bölge gradyanı çizilmiyor. Yerine düşük maliyetli yuva glifi (iki halka + giriş) ve düz bölge çiziliyor. Seçili yuva her zaman tam ayrıntı; zoom ≥1.1 olunca bütün yuvalar ayrıntısına dönüyor.
- **Ölçüm:** Aynı emülatör koşulunda (wyrm36 Android 16, 1080×2340, `swiftshader_indirect`) 20 saniyelik `dumpsys gfxinfo` ölçümü:
  - 602 → 738 kare, ortalama ~30,1 → **~36,9 FPS**
  - p50 61 → **48 ms**, p90 69 → 57 ms, p95 69 → 61 ms, p99 89 → 73 ms
  - janky kare %93,36 → **%61,38**
  - TOTAL PSS 151.376 → **137.302 KB**
  - Ayrıntı: [performance-v2.0.4.md](performance-v2.0.4.md)
- **60 FPS hedefi hâlâ karşılanmadı** (p50 48 ms, hedef 16,7 ms). Fiziksel cihaz GPU/pil ölçümü yok.

## Doğrulama

- JVM testleri: **99 / 99**
- Emülatör app instrumentation: **8 / 8** (LOD değişikliğiyle)
- Data instrumentation son koşu: 4 / 4
- Lint: önceki kod için 0 hata; render değişikliği derlendi ve UI testleri geçti.
- Commit: `v2.0.4` etiketinde.

## APK

- `artifacts/formikarya-v2.0.4.apk` · **14.142.097 bayt**
- SHA-256: `e8d31fe0a6e31837c24a2f146c4676d6db56c8cefb5f30c8fe6f7e10c834339b`
- Paket: `com.formicarium.app` · versionName `2.0.4` · versionCode `10` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh. LOD remains render-only: all 24 colonies are simulated in detail. WorldFrame UI migration is incomplete. There is no separate design-system module or dedicated tablet navigation, no Macrobenchmark or FPS/battery measurement on physical hardware, and no 2.1 features. The real v1.4.0 snapshot fixture test from 2.0.3 remains included.
