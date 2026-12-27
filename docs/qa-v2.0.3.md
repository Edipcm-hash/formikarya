# Formikarya 2.0.3 — QA eki

2.0.3, 2.0.2’nin uygulama davranışına ek olarak gerçek v1.4.0 kaydıyla göç testini getirir. Temel kapsam ve büyük açıklar için [2.0.0 QA](qa-v2.0.0.md) geçerlidir.

## Sonuçlar

| Kontrol | Sonuç |
|---|---|
| JVM testleri | **99 / 99** — 49 domain + 33 simulation + 5 data + 2 snapshot + 10 app |
| Emülatör instrumentation (son koşu) | **12 / 12** — 8 app + 4 data |
| Lint | 0 hata |
| Release build + imza | Başarılı; APK Signature Scheme v2 |
| APK | `artifacts/formikarya-v2.0.3.apk` · **14.142.097 bayt** |
| SHA-256 | `acc558635248f1a6fb87641c6b6d24c33636355e6b91573af7ed0680866a7794` |
| Paket | `com.formicarium.app` · versionName `2.0.3` · versionCode `9` |

## Gerçek v1.4.0 fixture

- `core/data/src/test/resources/legacy-v14-snapshot.bin` · 78.515 bayt
- SHA-256 `8dbd4874e5bd77ec37c993414eefbff0a1fbe95500129ca0311b9ea183f64e3a`
- Kaynak `v1.4.0` etiketi (`0c49406`); seed 424242; 480 tick; codec v2.
- Ayrıntılar: [legacy-fixture-v1.4.0.md](legacy-fixture-v1.4.0.md)

`SimulationStateCodecTest`, gerçek eski baytlardan 24 kolonili dünyaya göçü; tür başına 4 koloni, 23 rakip, 24 etki haritası, 24 `COLONY_FOUNDED`, deterministik fingerprint ve bir motor adımı ile doğruladı.

## Değişmeyen büyük açıklar

- Filament poligonal Nest Lens yerine Compose perspektifli 3B diorama
- Motor içi kademeli LOD yok (render LOD var)
- WorldFrame UI geçişi tamamlanmadı
- Ayrı tasarım sistemi modülü ve özel tablet-yatay navigasyon yok
- Macrobenchmark, FPS/pil ölçümü yok
- 2.1 özellikleri yok
