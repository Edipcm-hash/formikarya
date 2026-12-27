# Formikarya 2.0.5 — uzak LOD ilişki sınırı ölçümü

2.0.4’teki yuva/territory far-LOD’ine ek olarak, uzak görünümde ilişki yayları en gergin altı bağa indirildi. Aynı emülatör koşulunda 20 saniyelik `dumpsys gfxinfo` ölçümü.

## Koşullar

- wyrm36 AVD · Android 16 (API 36) · 1080×2340 · `swiftshader_indirect` yazılım GPU
- Release APK 2.0.5 · canlı dünya · varsayılan sığdır görünümü (zoom 1.0×)
- 24 koloni · seçili koloni tam ayrıntı · etkileşimsiz 20 saniye
- Yeni dünya kurulumundan sonra ölçüm (2.0.4 oturumundan farklı dünya durumu); sonuçlar yön gösterir, birebir kontrollü A/B değildir.
- `adb shell dumpsys gfxinfo com.formicarium.app reset` → 20 s → `dumpsys gfxinfo`

## 2.0.4 → 2.0.5

| Ölçüm | 2.0.4 | 2.0.5 | Değişim |
|---|---:|---:|---:|
| Çizilen kare / 20 s | 738 | **824** | +11,7% |
| Ortalama FPS | ~36,9 | **~41,2** | +4,3 puan |
| Janky kare | 453 (%61,38) | 363 (%44,05) | −90 kare |
| p50 kare süresi | 48 ms | **44 ms** | −4 ms |
| p90 | 57 ms | 53 ms | −4 ms |
| p95 | 61 ms | 57 ms | −4 ms |
| p99 | 73 ms | 61 ms | −12 ms |
| Kaçırılan Vsync | 336 | 216 | −120 |
| Yavaş UI thread | 291 | 233 | −58 |
| TOTAL PSS | 137.302 KB | 142.267 KB | +4.965 KB (oturum farkı; regresyon olarak yorumlanmamalı) |

## Değişen

- `drawWorld` far LOD eşiğinde (`scene.colonies.size > 8 && cameraScale < 1.1f`) `drawRelationLines` artık tüm ilişkileri değil:
  - aktif savaş/ateşkesleri ve seçili koloninin gergin/sürtüşmeli bağlarını,
  - `hostility` sırasına göre **en fazla 6 bağı** çiziyor.
- Yakından bakışta (zoom ≥1.1) normal ilişki çizimi korunuyor.

## Değerlendirme

- 2.0.3 → 2.0.5 toplam: ~30,1 → **~41,2 FPS**; p50 61 → **44 ms**; janky %93,36 → **%44,05**.
- **60 FPS hedefi yazılım GPU emülatöründe hâlâ karşılanmadı** (hedef 16,7 ms, p50 44 ms).
- Fiziksel cihaz GPU/pil ölçümü yok; Macrobenchmark yok.
- Ham kayıtlar: `artifacts/v205-gfxinfo.txt`, `artifacts/v205-meminfo.txt`; ekran görüntüsü `artifacts/shots/v205_live.png`.
