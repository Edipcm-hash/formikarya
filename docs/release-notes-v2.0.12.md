# Formikarya v2.0.12 — Saha ana ekranı değişmez WorldFrame okuyor

WorldFrame UI geçişi ana Saha ekranına ulaştı.

## Eklenenler

- **HomeScreen artık `WorldState` değil `WorldFrame` alıyor:**
  - `HeroHeader`, `FieldCanvas`, koloni kartları ve `ColonyCard` yalnız frame alanlarını kullanıyor.
  - Koloni türü `SpeciesCatalog.require(colony.species)` ile türetiliyor; kart alanları frame’den geliyor.
- **`ColonyFrame` genişletildi:** `queens`, `maturePopulationTarget`, `energyDemandPerDay`, `hasInfection`; bunlar `FrameProjector` tarafından motor dünyasından bir kez hesaplanıp değişmez kareye yazılıyor.
- **`WorldFrame` genişletildi:** `fieldWidth` ve `fieldHeight`; böylece mini harita hücre hesabını frame’den yapabiliyor.
- **`FieldCanvas` WorldFrame’den çiziliyor:** besin yamaları (`FoodFrame`) ve koloni girişleri/bölge payları (`ColonyFrame`) frame’den gelir. Eski mini haritadaki ağır feromon nokta bulutu kaldırıldı; bu ekran artık mutable dünyaya erişemez.
- Değişmez frame’i okuyan ekranlar: **Saha (ana ekran), Atlas, Defter (zaman çizgisi + notlar), Ayarlar**.

## Kalan geçiş

Canlı dünya (`LiveObserverScreen`), koloni detayı (`ColonyDetailScreen`) ve Lens hâlâ mutable `WorldState` okuyor. WorldFrame UI geçişi tamamlanmadı.

## Doğrulama

- `:app:compileDebugKotlin` başarılı.
- `:core:snapshot:test`: yeşil; `:app:testDebugUnitTest` yeşil.
- `:app:connectedDebugAndroidTest`: **8 / 8** yeşil (Saha ana ekranı, hız, koloni kartı, detay, Atlas, Defter, Ayarlar, canlı dünya, dil, trivia).
- Release APK metadata/versiyon: 2.0.12 / versionCode 18.
- JVM testleri son toplam: 99 / 99.

## APK

- `artifacts/formikarya-v2.0.12.apk` · **14.159.017 bayt**
- SHA-256: `a236d1e21a2dc3e2ae9617157dfc0f127e8ec7f96daab88a3f2f081de14e4539`
- Paket: `com.formicarium.app` · versionName `2.0.12` · versionCode `18` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Gerçek Filament poligonal Nest Lens yok (Compose perspektif diorama + düşük RAM 2B yolu); motor içi LOD yok (render LOD var); canlı dünya/detay/Lens hâlâ mutable dünyayı okuyor; özel tablet-yatay navigasyon ve fiziksel cihaz FPS/pil ölçümü yok; tam dünya yükleme/catch-up benchmark’ı yok; 2.1 özellikleri yok.
