# Formikarya 2.0.3 — emülatör performans ölçümü (20 saniyelik canlı dünya)

Bu, Macrobenchmark değildir; gerçek bir release APK üzerinde `adb dumpsys gfxinfo` ile yapılmış manuel bir ölçümdür. Amaç “60 FPS” iddiası üretmek değil, mevcut durumu dürüstçe kaydetmektir.

## Koşullar

- Cihaz: `wyrm36` AVD, Android 16 (API 36), 1080×2340
- Grafik: `swiftshader_indirect` — yazılım GPU emülasyonu
- APK: `artifacts/formikarya-v2.0.3.apk` (release, imzalı)
- Ekran: canlı dünya, varsayılan sığdır görünümü (zoom 1.0×), 24 koloni, seçili kolonide tam birey animasyonu, diğer yuvalarda yalnız yuva katmanı/hale
- Ölçüm: `adb shell dumpsys gfxinfo com.formicarium.app reset`, 20 saniye bekleme, ardından `dumpsys gfxinfo com.formicarium.app`
- Uygulama arka planda değil, önde ve etkileşimsiz çalışıyordu.

## Sonuçlar

| Ölçüm | Değer |
|---|---:|
| Toplam çizilen kare (20 s) | 602 |
| Ortalama | ~30,1 FPS |
| Janky kare | 562 / 602 (**%93,36**) |
| p50 kare süresi | 61 ms |
| p90 | 69 ms |
| p95 | 69 ms |
| p99 | 89 ms |
| Kaçırılan Vsync | 540 |
| Yavaş UI thread | 396 |
| Yavaş çizim komutu verme | 562 |
| Frame deadline kaçırma | 562 |

Bellek (`dumpsys meminfo com.formicarium.app`, aynı oturum):

| Alan | Değer |
|---|---:|
| TOTAL PSS | 151.376 KB (~147,8 MB) |
| TOTAL RSS | 286.484 KB (~279,8 MB) |
| Java Heap | 36.908 KB |
| Native Heap | 80.508 KB |

Ham kayıtlar: `artifacts/v203-gfxinfo.txt`, `artifacts/v203-meminfo.txt`; ekran görüntüsü `artifacts/shots/v203_live_perf.png`.

## Değerlendirme

- Bu emülatör yazılım GPU ile **60 FPS’nin çok altında**, hedef kare süresi 16,7 ms iken p50 61 ms ölçüldü. 2.0’ın performans hedefi bu koşullarda **karşılanmadı**.
- Render LOD zaten açık: tam birey animasyonu yalnız seçili yuvada. Buna rağmen 24 yuvanın bitmapleri + gece/atmosfer çizimleri yazılım GPU’yu zorluyor.
- Fiziksel cihazda GPU ile FPS/pil ölçülmedi; bu sonuç yalnız bu emülatör koşulu içindir. “Gerçek cihazda 60 FPS” iddiası yapılmaz.
- Bu ölçüm bir regresyon tabanı olarak kullanılabilir; iyileştirme (ör. yuva katmanlarını önbelleklenmiş tek bitmap’te birleştirmek, görünür alan dışındaki katmanları çizmemek, düşük güç modunda 30 FPS hedefi) sonraki sürümlerin işidir.
