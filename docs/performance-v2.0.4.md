# Formikarya 2.0.4 — uzak görünüm render LOD ölçümü

2.0.3’te ölçülen emülatör koşulunun aynısıyla, 24 kolonili canlı dünyada “uzak LOD” optimizasyonundan sonra yapılan 20 saniyelik `dumpsys gfxinfo` ölçümü.

## Koşullar

- wyrm36 AVD · Android 16 (API 36) · 1080×2340 · `swiftshader_indirect` yazılım GPU
- Release APK 2.0.4 · canlı dünya · varsayılan sığdır görünümü (zoom 1.0×)
- 24 koloni · seçili koloni tam ayrıntı · etkileşimsiz 20 saniye
- `adb shell dumpsys gfxinfo com.formicarium.app reset` → 20 s → `dumpsys gfxinfo`

## 2.0.3 → 2.0.4

| Ölçüm | 2.0.3 | 2.0.4 | Değişim |
|---|---:|---:|---:|
| Çizilen kare / 20 s | 602 | 738 | +22,6% |
| Ortalama FPS | ~30,1 | **~36,9** | +22,6% |
| Janky kare | 562 (%93,36) | 453 (%61,38) | −109 kare |
| p50 kare süresi | 61 ms | **48 ms** | −13 ms |
| p90 | 69 ms | 57 ms | −12 ms |
| p95 | 69 ms | 61 ms | −8 ms |
| p99 | 89 ms | 73 ms | −16 ms |
| Kaçırılan Vsync | 540 | 336 | −204 |
| Yavaş UI thread | 396 | 291 | −105 |
| TOTAL PSS | 151.376 KB | **137.302 KB** | −14.074 KB |
| TOTAL RSS | 286.484 KB | 272.520 KB | −13.964 KB |

## 2.0.4’te değişen

`drawWorld` içinde `farLod = scene.colonies.size > 8 && cameraScale < 1.1f`:

- 24 kolonili sahnede uzak bakışta seçili olmayan kolonilerin ağır yuva bitmap’i, radyal hale ve ayrıntılı territory gradyanı çizilmiyor.
- Onun yerine hafif bir yuva glifi (iki halka + giriş noktası) ve düşük alfa düz bölge çiziliyor.
- Seçili koloni her zaman tam ayrıntıda; yaklaşınca (`cameraScale >= 1.1`) tüm koloniler normal ayrıntısına dönüyor.

## Değerlendirme

- ~30 FPS’den ~37 FPS’ye ve p50 61 ms’den 48 ms’ye iyileşme gerçek; PSS ~14 MB düştü.
- **60 FPS hedefi bu yazılım GPU emülatöründe hâlâ karşılanmadı.** p50 48 ms, hedef 16,7 ms.
- Fiziksel cihaz GPU/pil ölçümü yok. Macrobenchmark yok.
- Ham kayıtlar: `artifacts/v204-gfxinfo.txt`, `artifacts/v204-meminfo.txt`; ekran görüntüsü `artifacts/shots/v204_live.png`.
