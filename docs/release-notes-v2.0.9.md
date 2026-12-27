# Formikarya v2.0.9 — Ayarlar da değişmez dünyayı okuyor

2.0.8’in WorldFrame UI geçişine Ayarlar ekranı da eklendi.

## Eklenenler

- **`SettingsScreen` artık `WorldState` değil `WorldFrame` alıyor.** Yalnız ihtiyaç duyduğu `frame.seed` ve `frame.tick` alanlarını okur; motorun mutable dünyasına erişimi yoktur.
- `FormikaryaApp`, Ayarlar’a `frame ?: WorldFrame.EMPTY` geçirir.
- Böylece değişmez frame’i okuyan ekranlar: **Atlas, Ayarlar**.
- Bu küçük geçiş, ayarlar gibi “yan panel”lerin de gelecekte yalnız snapshot üzerinden çalışabilmesi için gereken sözleşme temizliğini sağlar.

## Doğrulama

- `:app:compileDebugKotlin` başarılı.
- `:app:connectedDebugAndroidTest`: **8 / 8** yeşil (Ayarlar, dil, örnek not, Atlas, Defter ve canlı dünya testleriyle).
- Release build başarılı; APK metadata/versiyon 2.0.9 / versionCode 15.
- JVM testleri son güncel koşu: 99 / 99.

## APK

- `artifacts/formikarya-v2.0.9.apk` · **14.142.625 bayt**
- SHA-256: `5fac20ac0608978aa905a1269201ce77f35097d6f766f27e4d1460a653ad7970`
- Paket: `com.formicarium.app` · versionName `2.0.9` · versionCode `15` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Kalan geçiş

Saha ana ekranı, canlı dünya, koloni detayı, Defter/zaman çizelgesi ve Lens hâlâ mutable `WorldState` okuyor. WorldFrame UI geçişi tamamlanmadı.

Büyük açıklar da sürüyor: Filament poligonal Nest Lens yok (Compose perspektif Lens), motor içi LOD yok (render LOD var), ayrı tasarım sistemi modülü/özel tablet navigasyonu yok, fiziksel cihaz FPS/pil ve tam dünya yükleme/catch-up ölçümü yok, 2.1 özellikleri yok.
