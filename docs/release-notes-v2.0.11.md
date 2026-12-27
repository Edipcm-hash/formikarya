# Formikarya v2.0.11 — Defter de değişmez dünyayı okuyor

WorldFrame UI geçişi Defter/zaman çizgisi ekranına genişletildi.

## Eklenenler

- **`JournalScreen` ve `TimelineScreen` artık `WorldState` değil `WorldFrame` alıyor.**
  - Zaman çizgisi filtreleri `frame.events` üzerinde çalışır; `EventFrame` → saf `SimEvent` dönüşümü yapılır.
  - Olay anlatımı için `eventPresentation` yeni bir **isim çözümleyici** alan aşırı yükleme kazandı: `nameOf: (Long?) -> String?`. Bu aşırı yükleme mutable `WorldState`e erişmez.
  - Zaman çizgisi kartı koloni adlarını `frame.colonies` + `SpeciesCatalog` üzerinden türetir.
  - `timeline_count` olay sayısı `frame.events.size` olur.
- Artık değişmez frame’i okuyan ekranlar: **Atlas, Defter (zaman çizgisi + notlar), Ayarlar**.

## Kalan geçiş

Saha ana ekranı, canlı dünya, koloni detayı ve Lens hâlâ mutable `WorldState` okuyor; WorldFrame UI geçişi tamamlanmadı.

## Doğrulama

- `:app:compileDebugKotlin` başarılı.
- `:app:connectedDebugAndroidTest`: **8 / 8** (Defter → zaman çizgisi, kategori filtreleri, Atlas, Ayarlar, canlı dünya dâhil).
- Release build başarılı; APK 2.0.11 / versionCode 17.
- JVM testleri son güncel koşu: 99 / 99.

## APK

- `artifacts/formikarya-v2.0.11.apk` · **14.159.017 bayt**
- SHA-256: `6a802dc22c84095519afe52b7833fb12e0760e24fb0363c2c16616dbd52d615e`
- Paket: `com.formicarium.app` · versionName `2.0.11` · versionCode `17` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

The large limits remain: Nest Lens is a Compose perspective 3D diorama (with a low-RAM 2D fallback) rather than a Filament mesh; LOD is render-only; WorldFrame migration still excludes the core live world screens; no dedicated tablet/landscape navigation; no physical-device FPS/battery measurement; no full world-load or catch-up benchmark; no 2.1 features.
