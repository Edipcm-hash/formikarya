# Formikarya v2.0.3 — Gerçek eski bahçeyle sınanan göç

2.0.2’nin uygulama davranışı korunur; bu bakım sürümü göç güvencesini gerçek bir v1.4.0 kaydıyla test ettiğimiz sürümdür.

## Eklenenler

- **Gerçek v1.4.0 codec v2 fixture’ı:** `core/data/src/test/resources/legacy-v14-snapshot.bin`
  - Kaynak: `v1.4.0` etiketi (`0c49406`), eski kodun `SimulationStateCodec.encode` çıktısı.
  - `WorldInitializer.create(seed = 424242L)`, bir sim günü (`advance(..., 480L)`), altı koloni.
  - 78.515 bayt · SHA-256 `8dbd4874e5bd77ec37c993414eefbff0a1fbe95500129ca0311b9ea183f64e3a`
- **Uçtan uca göç testi:** `SimulationStateCodecTest`
  - gerçek eski baytlar decode edilir,
  - tick 480, dünya 24 koloni, her türden 4,
  - her kolonide 23 rakip, 24 etki haritası, 24 `COLONY_FOUNDED`,
  - iki decode aynı fingerprint,
  - motor bir adımı 24 koloniyle çalıştırır.
- `docs/legacy-fixture-v1.4.0.md`: fixture’ın üretim ve doğrulama kaydı.
- README/README.en ve QA belgeleri güncel test sayılarına getirildi.

## Doğrulama

- **99 JVM testi, 0 başarısız:** 49 domain + 33 simulation + 5 data + 2 snapshot + 10 app.
- **12 emülatör instrumentation testi, 0 başarısız** (son koşu; uygulama kodu 2.0.2 ile aynı, sürüm damgası dışında).
- Android lint: 0 hata.
- APK imzası: APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## APK

- `artifacts/formikarya-v2.0.3.apk`
- **14.142.097 bayt**
- SHA-256: `acc558635248f1a6fb87641c6b6d24c33636355e6b91573af7ed0680866a7794`
- Paket: `com.formicarium.app` · versionName `2.0.3` · versionCode `9` · minSdk 26 · targetSdk 36

## Known limits

The big limits remain unchanged: the Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh; LOD is render-level only; the WorldFrame UI migration is incomplete; there is no separate design-system module or dedicated tablet navigation; no Macrobenchmark or FPS/battery measurement; 2.1 features are not included. This release closes the real v1.4 snapshot-fixture testing gap for the built-in six-to-24-colony migration.
