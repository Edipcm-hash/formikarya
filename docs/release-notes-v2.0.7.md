# Formikarya v2.0.7 — Düşük RAM’de güvenli Lens

2.0.6’nın üzerine yalnız düşük RAM’li cihazlar için Nest Lens güvenli modu eklenir. Diğer tüm kapsam ve açıklar aynıdır.

## Eklenenler

- **Düşük RAM güvenli 2B Lens:** `ActivityManager.isLowRamDevice` doğruysa Nest Lens perspektif dönüşümünü (`rotationX/Y`, `cameraDistance`) kapatır ve aynı canlı yuva kesitini düz 2B yakın plan olarak gösterir. Pinch zoom, canlı karınca örnekleme, kapatma ve uzun basışla dönüş aynen çalışır.
- Alt ipucu bu cihazlarda “Güvenli 2B mod” metnini gösterir.
- Normal cihazlarda perspektifli 3B diorama değişmeden kalır.
- **Bu bir Filament poligonal mesh’i değildir.** Düşük cihaz yedeği, mevcut Compose perspektif Lens’inin 2B güvenli yoludur.

## Doğrulama

- JVM testleri: **99 / 99** (önceki güncel koşu).
- App instrumentation: son güncel koşu 8/8; bu değişiklik derlendi ve release APK üretildi.
- Lint: önceki kod için 0 hata; yeni değişiklik derlendi.
- Low-RAM cihaz davranışı otomatik test edilmedi (emülatör low-RAM değil); yalnız kod yolu eklendi.

## APK

- `artifacts/formikarya-v2.0.7.apk` · **14.142.625 bayt**
- SHA-256: `016ebc12b7282620904262dd7791c4724107c14c1cb3ba623656ad2b069880e7`
- Paket: `com.formicarium.app` · versionName `2.0.7` · versionCode `13` · minSdk 26 · targetSdk 36
- APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Gerçek Filament poligonal Lens yok; 2B güvenli mod bu Lens’in sadeleştirilmiş yoludur. LOD render katmanındadır; motor 24 koloniyi ayrıntılı simüle eder. WorldFrame UI geçişi tamamlanmadı. Ayrı tasarım sistemi modülü ve özel tablet-yatay navigasyon yok. Macrobenchmark modülü yalnız emülatörde ilk kare soğuk açılış ölçümü yapar; fiziksel cihaz FPS/pil, tam dünya yükleme ve catch-up ölçümü yok. 2.1 özellikleri yoktur. Düşük RAM yolu otomatik test edilmedi.
