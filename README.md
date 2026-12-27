# Formikarya

**Kendi kendine işleyen bir dünya.** Altı gerçek karınca türünün, izleyebildiğiniz ama kontrol edemediğiniz canlı koloni simülasyonu.

[![Version](https://img.shields.io/badge/version-2.0.4-E3AC56?style=flat-square&labelColor=1C231A)](https://github.com/Edipcm-hash/formikarya/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20%C2%B7%20API%2026%2B-44543A?style=flat-square&labelColor=1C231A)](#kurulum)
[![Tests](https://img.shields.io/badge/tests-111%20passing-44543A?style=flat-square&labelColor=1C231A)](#testler)
[![License](https://img.shields.io/badge/license-MIT-E3AC56?style=flat-square&labelColor=1C231A)](LICENSE)

[English README](README.en.md) · [Sürüm notları 2.0.4](docs/release-notes-v2.0.4.md) · [QA 2.0.3](docs/qa-v2.0.3.md) · [2.0 kapsam sözleşmesi](docs/formikarya-2.0-kapsam-sozlesmesi.md) · [Mimari](docs/architecture.md)

![Formikarya tanıtım görseli](docs/media/banner.png)

## 2.0’da ne var?

- **24 kolonili yeni dünya:** Yeni kurulan dünyalar altı türden dörder koloniyle başlar. Yuvalar 1 km²’lik sahanın 24 sitesine, 4×6 takımyıldızı düzeninde yerleşir. Her koloninin 23 komşusu vardır. Eski v1.4 kayıtları okunur; eski altı koloni korunarak dünya 24 koloniye tamamlanır.
- **Saha · Atlas · Defter · Ayarlar:** Saha canlı gözlem alanı; Atlas 24 koloninin listesi ve tür dosyaları; Defter zaman akışı ve kaynaklı notlar; Ayarlar bağlamsal kontroller. Bütün arayüz Türkçe ve İngilizce.
- **Ekosistem:** Tek hava modeli ve ayrı RNG akışı; yağmur, kuraklık, sıcak dalgası, soğuk hava, kar. Diapause ve ateşkes, yağmur sonrası nuptial uçuşlar, yalnız Lasius/Formica’da yaprak biti çiftlikleri, kraliçe veraseti, besin bozulması.
- **WorldFrame + komut kuyruğu:** Motor her değişimde değişmez dünya karesi yayınlar; dış besin `WorldCommand.OfferFood` kuyruğuyla işlenir. (Eski ekranların bir kısmı hâlâ anlık dünya okuyor; bu geçiş sürüyor.)
- **Besin 2.0:** Aynı sim gününde en fazla üç dış besin; kota göstergesi; sınır mesajı. Ayarlardaki **Saf gözlem** modu saha beslemeyi tamamen kilitler.
- **Nest Lens:** Yuvaya uzun basınca açılan perspektifli 3B diorama; sürükle yörünge, iki parmak zoom/dönüş, Sıfırla, canlı örneklenen karıncalar. Bu bir Filament mesh’i değildir.
- **Sinematik yönetmen:** Olay puanlarına göre otomatik çekimler, yumuşak kamera, dört saniyelik altyazı; dokununca çıkış.
- **Katmanlı ses:** Rüzgâr, yağmur, şafak kuşları, yuva toprağı ve çırcır böceği; havaya, saate ve zoom’a göre iki saniyelik geçiş.
- **Takip kamerası, fotoğraf modu, kategori filtreleri, feromon ısı haritası, “Sen yokken” özeti.** Uygulama arka plana geçince döngü durur ve checkpoint alınır; öne gelince catch-up çalışır.
- **Güvenli kayıt:** v3 codec yeni ekosistem alanlarını saklar; v1/v2 okuma yolları korunur. Room’un yıkıcı göç ayarı kaldırıldı.

## Kurulum

1. [Sürümler](https://github.com/Edipcm-hash/formikarya/releases) sayfasından `formikarya-v2.0.4.apk` dosyasını indirin.
2. Android’in bilinmeyen kaynaklardan uygulama yüklemeye izin vermesini gerekirse açın.
3. İlk açılışta yeni 24 kolonili dünya kurulur. Uygulamayı kapatabilirsiniz; geri döndüğünüzde geçen sim zamanı toplu işlenir.

**Gereksinimler:** Android 8.0 (API 26) ve üzeri. Kaynaktan derlemek için JDK 21 ve Android SDK 36.

## Testler

```powershell
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest :core:snapshot:test --console=plain
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
.\gradlew.bat :core:data:connectedDebugAndroidTest --console=plain
.\gradlew.bat :app:lintDebug :core:data:lintDebug --console=plain
```

Son yerel koşu:

- **99 JVM testi, 0 başarısız** — 49 domain + 33 simulation + 5 data + 2 snapshot + 10 app
- **12 emülatör instrumentation testi, 0 başarısız** — 8 app (7 UI + not havuzu) + 4 Room/data
- **Lint: 0 hata** (uyarılar sürüyor)
- API 36 emülatörde 24 kolonili dünya, Atlas ve Nest Lens görsel olarak doğrulandı.

CI, GitHub Actions üzerinde JVM testleri, lint ve emülatör instrumentation işini çalıştırır (`.github/workflows/android-ci.yml`).

## Bilinen sınırlar

2.0 kapsam sözleşmesinin **tamamı** bu sürümde yok. Ayrıntılı ve dürüst liste için [sürüm notları](docs/release-notes-v2.0.0.md#bilinen-sınırlar-dürüst-teslim-notu) ve [QA raporu](docs/qa-v2.0.0.md#bilinen-açıklar--ertelenenler):

- Nest Lens, Compose perspektifli 3B dioramadır; Filament poligonal mesh değildir.
- LOD ağırlıklı olarak render katmanındadır; motor 24 koloniyi ayrıntılı simüle eder.
- WorldFrame geçişi ve ayrı tasarım sistemi/tablet düzeni tamamlanmadı.
- İlginç not havuzu 2.0.1’de 122 kaynaklı nota çıktı; 2.0.0 APK’sında 32’ydi.
- Macrobenchmark yok; yazılım GPU’lu emülatörde canlı dünya 20 sn ölçümü 2.0.4 uzak LOD ile ~36,9 FPS, p50 48 ms (60 FPS hedefi hâlâ karşılanmadı; 2.0.3’te ~30 FPS/p50 61 ms idi). Ayrıntı: [performans ölçümü](docs/performance-v2.0.4.md). İlk açılış emülatörde 30–40 s sürdü.
- v1.4 kayıtlarının 24 koloniye göçü gerçek eski snapshot fixture’ıyla test edildi.
- Widget, PNG dışa aktarma, klip, klavye kısayolları ve ek türler 2.1’e bırakıldı.

## APK

`artifacts/formikarya-v2.0.4.apk` · 14.142.097 bayt

SHA-256: `e8d31fe0a6e31837c24a2f146c4676d6db56c8cefb5f30c8fe6f7e10c834339b`

Paket: `com.formicarium.app` · versionName `2.0.4` · versionCode `10` · minSdk 26 · targetSdk 36. APK Signature Scheme v2 ile imzalı. 2.0.0 sürümü [geçmiş sürümlerde](https://github.com/Edipcm-hash/formikarya/releases/tag/v2.0.0) durur.

## Lisans

MIT — [LICENSE](LICENSE).
