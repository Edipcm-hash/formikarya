# Formikarya 2.0.2 — QA eki

2.0.1 üzerine eklenen eski dünya göçünü kapsar. Temel kapsam ve kalan büyük açıklar için [2.0.0 QA](qa-v2.0.0.md), [2.0.1 QA](qa-v2.0.1.md).

## Doğrulama

| Kontrol | Sonuç |
|---|---|
| JVM testleri | **98 / 98** (49 domain + 33 simulation + 4 data + 2 snapshot + 10 app) |
| Emülatör instrumentation (son koşu) | 12 / 12 (8 app + 4 data) |
| Lint (debug + release) | 0 hata |
| Release build | Başarılı |
| APK | `artifacts/formikarya-v2.0.2.apk` · 14.142.093 bayt |
| SHA-256 | `dc4e384dad365dbf05fae537d14fea68292b7cacc53e9a5aa345e8dfe02480d9` |
| Paket | `com.formicarium.app` · versionName `2.0.2` · versionCode `8` |

## Göç testi kapsamı

Yeni `V20EcosystemTest` vakası:

1. Altı kolonili eski dünya oluşturulur.
2. `WorldInitializer.upgradeToFullColonies(world)` çağrılır.
3. Eski koloni kimlikleri ve işçi sayıları korunur.
4. Toplam 24 koloni, her birinde 23 rakip, 24 benzersiz giriş ve 24 etki haritası doğrulanır.
5. Motor bir tick ilerletilir ve 24 koloni hâlâ ayaktadır.

**Açık risk:** Gerçek v1.4 snapshot fixture’ı hâlâ yoktur. `SimulationStateCodec.decode` içindeki `version < 3` göç yolu kod olarak bağlanmıştır; ancak gerçek eski kodek baytlarıyla uçtan uca test edilmemiştir.

## Değişen dosyalar

- `ForagingGround`: etki haritası dizisi için büyütme (`ensureColonyCapacity`).
- `WorldInitializer.upgradeToFullColonies`.
- `SimulationStateCodec`: eski sürümlerde config’i 4 koloni/tür yapar ve göçü çağırır.
- `V20EcosystemTest`: göç testi.

## Hâlâ kalan kapsam açıkları

Gerçek Filament Nest Lens, motor içi LOD, tam WorldFrame UI geçişi, ayrı tasarım sistemi/özel tablet navigasyonu, Macrobenchmark/ölçüm, gerçek v1.4 fixture ve 2.1 özellikleri yoktur.
