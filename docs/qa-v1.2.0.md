# Formikarya v1.2.0 — Devasa canlı dünya QA kaydı

Tarih: 27 Aralık 2026 · Android 16 emülatör (wyrm36), 1080×2340, API 36

v1.0/v1.1 kayıtları: [qa-v1.0.md](qa-v1.0.md), [qa-v1.1.0.md](qa-v1.1.0.md). Bu belge v1.2'nin getirdiği devasa dünya, türe özgü yuvalar, zoom/inceleme ve regresyon sonuçlarını kapsar.

## Sonuç özeti

| Katman | Sonuç |
|:--|:--|
| Domain birim testleri | **47 / 47** |
| Simülasyon birim testleri | **20 / 20** |
| Veri kodeği JVM testleri | **3 / 3** |
| App canlı rota + dünya geometrisi JVM testleri | **8 / 8** |
| Compose/Activity instrumentasyon (`:app`) | **7 / 7** |
| Room/Repository instrumentasyon (`:core:data`) | **4 / 4** |
| **Toplam otomatik test** | **89 / 89** |
| Android lint app debug + release + core:data | **0 hata** (app 26 uyarı, data 8 uyarı) |
| İmzalı release derlemesi + imza doğrulama | **başarılı (v2)** |
| Emülatörde kurulum + dünya/zoom/inceleme uçtan uca | **başarılı** |

## Yeni testler

### Yuva mimarisi (`:core:domain`, 3 yeni test)

1. `all chambers of all six species are reachable from the entrance` — her türün girişinden BFS ile tüm odaların merkezine ve tüm zorunlu chamber türlerinin temsilcisine ulaşılır.
2. `six species have six different nest silhouettes` — 2 hücre adımlı hücre haritası imzaları ve oda yerleşimleri altı türde de farklı.
3. `legacy single-plan nest is upgraded once and then left alone` — eski tek tip yuva güncel Pheidole planına dönüşür; ikinci çağrı no-op'tur. Kodek `readState` içindeki `NestArchitect.upgradeLegacyGeometry(world)` çağrısı v1.1 kayıtlarını bu yolla yükseltir.

### Dünya geometrisi (`:app`, 4 yeni test)

- Her koloninin giriş hücresi tam olarak kendi dünya sitesine eşlenir; altı site benzersizdir.
- Rol ölçekleri: kraliçe > asker > işçi > bakıcı.
- Yüzey toplayıcısı giriş çevresinde eliptik devriye yapar, konumu zamanla değişir, başlığı sonludur.
- Yuva içi rota örneklemi gerçek yuva sınırları içinde hareket eder.

### UI testleri (`:app` instrumentasyon, 1 yeni + 1 genişletilmiş)

- `liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden` — canlı dünyayı açar, varsayılan Messor başlığını doğrular, zoom düğmesiyle 1.0×'tan çıkar, `live_fit` ile 1.0×'a döner, Camponotus çipine geçince başlığın değiştiğini doğrular, X ile çıkar.
- `liveViewAcceptsPinchZoomOnTheWorldCanvas` — `live_canvas` üzerinde `performTouchInput { pinch(...) }` ile iki parmak pinch uygular ve zoom seviyesi metninin 1.0×'tan farklılaştığını doğrular.
- Her iki test canlı görünümdeki sonsuz 60 FPS `withFrameNanos` döngüsü nedeniyle `mainClock.autoAdvance = false` kullanır ve test saatini 100 ms'lik adımlarla elle ilerletir. Bu bir ürün hatası değil, sürekli animasyonlu ekran için test tekniğidir.

## Emülatörde manuel/otomatik doğrulananlar

- Bahçe → “Watch live in full screen” / “Canlı tam ekran izle” → tek dünya haritası; altı site etiketi ve altı farklı yuva aynı anda görünür.
- **Altı farklı yuva:** Messor derin kök + granaryalar; Camponotus sığ yatay; Formica geniş halka; Lasius kompakt yelpaze; Pheidole üç kollu; Tetramorium labirent. Ekran görüntülerinde renk, siluet ve tünel ağları ayırt edilir.
- Gündüz, şafak ve gece (yıldızlar/ateş böcekleri). TR ve EN ekran görüntüleri: `docs/screenshots/world_tr.png`, `world_en.png`, `world_detail_tr.png`, `world_inspect_tr.png`.
- Alt çubuktaki `+` düğmesi: 1.0× → seçili koloniye odaklanma (1.55×); ikinci `+`: 2.2×; üçüncü `+`: 3.3×. `−` ve `sığdır` beklendiği gibi çalışır.
- İki parmak pinch zoom (otomatik UI testi) ve tek parmak sürükleme (manuel).
- Koloni çipiyle odaklanma: Formica rufa seçildi, başlık/sayaç/yuva/territory anında güncellendi.
- Karıncaya dokunma: “İşçi · Çöp taşıyor — Formica rufa · Kızıl Tepe — 423 günlük · enerji 92% · sağlık 98%” gerçek birey kartı açıldı; seçili bireyin çevresinde halka görüldü. İngilizce Messor testinde “Worker · Foraging — 233 days old · energy 92% · health 98%” kartı doğrulandı.
- X ve sistem geri tuşuyla çıkış; sistem çubukları ve Bahçe'ye dönüş.
- Domain, simülasyon, veri kodeği ve Room testlerinin tamamı tekrar geçti.

## Bulunan/düzeltilen sorunlar

| Sorun | Düzeltme |
|:--|:--|
| İlk dünya taslağında üst başlık ilk sıra etiketlerinin üzerine biniyordu | Üst katman sıkıştırıldı (tek satır slogan, 20sp), ilk sıra siteler aşağı taşındı, etiketler güvenli alan dışında kırpılıyor. |
| Sağdaki dikey zoom düğmeleri “Midnight Garden” etiketini örtüyordu | Yakınlaştırma kontrolleri alt çubuğa, - / 1.0× / + / sığdır olarak taşındı. |
| Zoom düğmesi boş dünya merkezine yakınlaşıyordu | İlk `+` seçili koloniye odaklanır; sonrakiler o yuvaya dalar. |
| Siteye hizalama yarım hücre kayıyordu (giriş halkası ile yuva katmanı) | `originX = siteX − (genişlik/2 + 0.5) × hücre`; `LiveWorldGeometryTest` bunu doğruluyor. |
| Yeni zengin yuvalarda başlangıçtaki açık hücre sayısı yüksek çıkınca motor 30 günde hiç kazmıyordu (`excavationCells = 0`) | Tüneller tek hücre bağlantılı hale getirildi, oda çekirdek dolgusu düşürüldü; işçi başına gerekli hücre eşiği 4.5 → 9.0 olarak kalibre edildi. Domain/simülasyon testleri tekrar geçti. |
| Yuva sanatı ilk sürümde ince boncuk dizisi gibiydi; sonra aşırı kalın tüneller oluşmuştu | Taşan yuvarlaklarla yumuşatma, tek hücrelik gerçek tünellerden organik galeri görünümü üretiyor. |
| Etiketler alt/üst arayüzün arkasında hayalet gibi görünüyordu | Etiket çizimi ve etiket dokunma alanı güvenli alanlara göre kırpılıyor. |

## Kapsam dışı / dürüstlük notları

- Pixel 10 Pro XL'de gerçek 60 FPS render ve pil profili çıkarılmadı. Emülatörde 60 FPS frame döngüsü ve animasyon gözlendi; sayısal jank ölçümü yapılmadı.
- Canlı dünyada yürüyüşler render katmanıdır; motorun sayısal bireyleri değişmez. Tıklanan bireyin rol/görev/yaş/enerji/sağlık alanları gerçek `Ant` kaydından okunur.
- Yeni dünya pinç zoom ve sürüklemeyi destekler; `NestViewer` (koloni detayı) pinch jesti ayrıca otomatik test edilmedi.
- Eski kayıtlar için yuva geometrisi yükseltmesi domain testiyle doğrulanmıştır; gerçek bir v1.1 veritabanından v1.2'ye cihaz üstü göç ayrıca koşulmadı.
- Widget/fotoğraf modu ve bilimsel kalibrasyon kapsam dışıdır.
