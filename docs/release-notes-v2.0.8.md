# Formikarya v2.0.8 — Atlas değişmez dünyayı okuyor

Bu bakım sürümü WorldFrame UI geçişinde bir ekranı daha tamamlar.

## Eklenenler

- `FormikaryaViewModel.frames` artık UI’a açık; `FormikaryaApp` `frames` akışını toplar.
- **Atlas ekranı artık `WorldState` yerine doğrudan değişmez `WorldFrame` alıyor.**
  - Koloniler listesi: `ColonyFrame` (id, tür, yetişkin, kuluçka, besin, moral, canlılık).
  - Tür profili `SpeciesCatalog.require(colony.species)` ile türetiliyor.
  - Site sırası `frame.colonies.indexOfFirst { it.id == colony.id }` ile belirleniyor.
  - `AtlasScreen`/`ColoniesAtlas`/`AtlasColonyCard` imzalarında mutable `WorldState` kalmadı.
- Bu, WorldFrame’in yalnız altyapı değil, gerçek bir kullanıcı ekranı tarafından okunduğu ilk tam geçiştir.

## Sınır

- Saha ana ekranı, canlı dünya, koloni detayı, Defter/zaman çizelgesi, Ayarlar ve Lens hâlâ mutable `WorldState` okuyor. WorldFrame geçişi **tamamlanmadı**; bu sürüm Atlas’ı kapsar.
- Büyük diğer açıklar (Filament poligonal Lens, motor içi LOD, ayrı tasarım sistemi modülü, fiziksel cihaz ölçümü, 2.1) aynıdır.

## Doğrulama

- `:app:compileDebugKotlin` başarılı.
- `:app:connectedDebugAndroidTest`: **8 / 8** yeşil (Atlas → Koloniler/Türler geçişi dâhil).
- Release APK üretildi; metadata/versiyon 2.0.8 / versionCode 14.
- JVM testleri değişmedi: son koşu 99/99.

## APK

- `artifacts/formikarya-v2.0.8.apk` · **14.142.625 bayt**
- SHA-256: `aafecab994e11f3e6a93ce181f11c5ef2c9b5f99301bc1d72bea863c167caab1`
- Paket: `com.formicarium.app` · versionName `2.0.8` · versionCode `14` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh; LOD remains render-only; WorldFrame migration covers Atlas only; no separate design-system module or dedicated tablet navigation; no physical-device FPS/battery measurement; no 2.1 features. The low-RAM 2D Lens fallback and Macrobenchmark module from 2.0.6–2.0.7 remain included.
