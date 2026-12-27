# Formikarya v2.0.1 — Daha zengin defter, daha okunaklı Atlas

2.0.0’ın üzerine eklenen bakım sürümü. 2.0.0’ın bilinen sınırları (Filament mesh yerine perspektif Lens, render ağırlıklı LOD, tamamlanmamış WorldFrame UI geçişi, macrobenchmark/ölçüm eksikleri) bu sürümde de geçerlidir; ayrıntı için [2.0.0 sürüm notları](release-notes-v2.0.0.md) ve [2.0.0 QA](qa-v2.0.0.md).

## Eklenenler

- **122 kaynaklı ilginç saha notu:** 32 özenli notun üzerine 90 yeni not eklendi. Her not Türkçe/İngilizce, benzersiz kimlikli ve kaynak adlı (Hölldobler & Wilson, AntWiki, Bolton, Keller & Genoud, Wehner, Rico-Gray & Oliveira, Cremer ve diğer entomoloji kaynakları). GBIF taksonomi satırları ilginç not akışının dışında kalır.
- **Tasarım token’ları:** boşluk, okuma genişliği, kart köşesi, iki kolon kırılımı ve minimum dokunma ölçeği `DesignTokens.kt` içinde; tema bunları sağlar.
- **Uyarlanabilir Atlas ve Saha:**
  - Atlas ≥640 dp genişlikte iki kolonlu ızgaraya geçer; telefonda tek kolon.
  - Saha ekranı geniş ekranlarda 860 dp okuma genişliğinde ortalanır.
- **Test:** ilginç not havuzunun 120–150 aralığında, benzersiz ve kaynaklı olduğunu doğrulayan instrumentation testi. Data instrumentation testleri 24 kolonili yeni dünya beklentisine güncellendi.

## Doğrulama

- **97 JVM testi, 0 başarısız** (değişmedi).
- **12 emülatör instrumentation testi, 0 başarısız:** 8 app (7 UI + not havuzu) + 4 Room/data.
- Android lint: 0 hata (debug + release; uyarılar sürüyor).
- APK: `artifacts/formikarya-v2.0.1.apk` — boyut ve SHA-256 için aşağıdaki “APK” bölümü.

## APK

- Paket: `com.formicarium.app` · versionName `2.0.1` · versionCode `7` · minSdk 26 · targetSdk 36
- Boyut: **14.142.097 bayt**
- SHA-256: `193b6081faddc5097811d1f1692a310bf3cd252d695d105fe5e39c8941fb63af`
- İmza: APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4` (v1.x/2.0.0 ile aynı)

## Known limits

The same honest limits as v2.0.0 remain: Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh; LOD is render-level; WorldFrame UI migration is incomplete; there is no separate design-system module or dedicated tablet navigation; there is no Macrobenchmark, FPS/battery measurement or real v1.4 snapshot fixture; upgraded v1.4 saves stay at six colonies; 2.1 features are not included. v2.0.1 closes the curated-note count gap and adds design tokens plus responsive Atlas/Saha layouts.
