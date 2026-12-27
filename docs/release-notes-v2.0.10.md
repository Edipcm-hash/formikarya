# Formikarya v2.0.10 — Ayrı tasarım sistemi modülü

WorldFrame UI geçişine Atlas ve Ayarlar’dan sonra tasarım altyapısı da ayrı bir modüle taşındı.

## Eklenenler

- Yeni **`:designsystem`** Android kütüphane modülü:
  - `com.formicarium.app.ui.theme.Theme` (renk paleti, Material 3 açık/koyu şemalar, tipografi, şekiller, `FormikaryaTheme`, `speciesAccent`).
  - `com.formicarium.app.ui.theme.DesignTokens` (boşluk, okuma genişliği, iki kolon kırılımı, kart köşesi, minimum dokunma hedefi, `FormikaryaTokenProvider`).
  - Bu iki dosya uygulama modülünden taşındı; paket adı aynı kaldı, uygulama `implementation(project(":designsystem"))` ile tüketiyor.
- `settings.gradle.kts` içine `:designsystem` eklendi; modül Compose BOM + Material 3 + foundation/ui bağımlılıklarıyla derleniyor.
- Artık renk, tipografi, şekil ve token temeli uygulama kodundan ayrı bir modülde yaşıyor.

## Sınır

- Ayrı bir “tablet/yatay navigasyon” bileşeni veya composite design-system kataloğu yoktur; bu modül temel tema ve token katmanını taşır. Atlas’ın iki kolonlu ızgarası ve Saha’nın okuma genişliği sınırı uygulama tarafında kalmaya devam eder.
- Diğer büyük açıklar sürer: Filament poligonal Lens, motor içi LOD, WorldFrame’in diğer ekranlara taşınması, fiziksel cihaz FPS/pil ve tam dünya yükleme ölçümü, 2.1 özellikleri.

## Doğrulama

- `:app:compileDebugKotlin` ve `:app:assembleRelease` başarılı.
- Uygulama davranışı 2.0.9 ile aynı; son app instrumentation koşusu 8/8, JVM testleri 99/99 idi.
- Release APK: `artifacts/formikarya-v2.0.10.apk` · **14.142.633 bayt** · SHA-256 `76ff26df5b75447aaff3067183820bc2ed27c0aa26cb5d4ed5b93f9fc928e040`.

## APK

- Paket: `com.formicarium.app` · versionName `2.0.10` · versionCode `16` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.
