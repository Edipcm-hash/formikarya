# Formikarya v1.1.0 — Canlı tam ekran gözlem doğrulama kaydı

Tarih: 27 Aralık 2026 · Android 16 emülatör (wyrm36), 1080×2340, API 36

v1.0'ın tam QA kaydı: [qa-v1.0.md](qa-v1.0.md). Bu belge v1.1'de eklenen canlı tam ekran gözlem ve regresyon sonuçlarını kapsar.

## Test matrisi

| Katman | Sonuç |
|:--|:--|
| Domain birim testleri | **44 / 44** |
| Simülasyon birim testleri | **20 / 20** |
| Veri kodeği JVM testleri | **3 / 3** |
| **Canlı rota planlayıcı JVM testleri (`:app`)** | **4 / 4** |
| Compose/Activity instrumentasyon (`:app`) | **6 / 6** |
| Room/Repository instrumentasyon (`:core:data`) | **4 / 4** |
| **Toplam otomatik test** | **81 / 81** |
| Android lint app debug + release + core:data | **0 hata** (app 26 uyarı, data 8 uyarı) |
| İmzalı release derlemesi + imza doğrulama | **başarılı (v2)** |
| Emülatör kurulumu + canlı görünüm uçtan uca | **başarılı** |

## Yeni canlı görünüm testleri

### `LiveRoutePlannerTest` (JVM, 4 test)

1. Tüm rotalar bireyin gerçek yuva konumunda başlar, yalnızca kazılmış `NestGrid` hücrelerinden geçer; en az bir rota yürünecek uzunluktadır, hız ve faz geçerlidir.
2. `fieldPosition` taşıyan işçi/kaşif/asker rotaları yüzeyde, kraliçe ve iç görevli bireyler yeraltında işaretlenir.
3. Farklı roller farklı odalara yönelir (besin deposu, larva odası, giriş, kraliçe odası); rota sonları çoğunlukla bir oda hücresidir.
4. Boş birey listesi boş rota listesi verir.

### UI testi

`liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden`:

- Bahçe ekranında `screen_home` içinde `live_open_button`'a kaydırılır ve tıklanır.
- Canlı görünümün kökü (`screen_live`), `live_canvas`, `live_species_name` = **Messor barbarus** doğrulanır.
- `live_chip_1`'e tıklanır, başlığın **Camponotus ligniperda** olduğu doğrulanır.
- `live_exit`'e tıklanır; `screen_home`'a dönülür ve `screen_live` ağacı boşalır.
- Test, canlı görünümdeki sonsuz `withFrameNanos` döngüsü nedeniyle Compose'un otomatik idling'ine güvenmez: `mainClock.autoAdvance=false` yapılır ve test saatini 100 ms'lik adımlarla elle ilerletir. Bu, bir ürün hatası değil; sürekli 60 FPS render eden bir ekranın test edilme biçimidir.

## Emülatörde manuel/otomatik doğrulananlar

- Bahçe → “Watch live in full screen” / “Canlı tam ekran izle” → canlı görünüm.
- Gündüz (güneşli, mavi-yeşil gökyüzü), şafak (pembe-turuncu, ufukta güneş) ve gece (yıldızlar, ay) gökyüzü varyasyonları.
- Yüzeyde yuva girişi çevresinde yürüyen toplayıcılar; yeraltında kraliçe, bakıcılar, işçiler, kaşifler/askerler. İki ayrı ekran görüntüsü arasında konumların değiştiği görüldü.
- 200 sütunluk yuvanın sağ kanadına yatay sürükleyerek kaydırma; yeni odaların ve böceklerin görünür olması.
- Alt şeritten **Camponotus**'a geçiş: başlık, meta, yuva ve gökyüzünün anında değişmesi.
- X ve sistem geri tuşu ile çıkış; sistem çubuklarının geri gelmesi.
- Türkçe ve İngilizce canlı görünüm ekran görüntüleri: `docs/screenshots/live_tr.png`, `docs/screenshots/live_en.png`.

## Düzeltilen test/entegrasyon sorunları

| Sorun | Düzeltme |
|:--|:--|
| Canlı görünümde sonsuz frame döngüsü, Compose testini idle beklemeye sokup 30 sn zaman aşımına neden oluyordu | UI testi canlı bölümde `mainClock.autoAdvance=false` kullanıp frame'leri elle ilerletiyor. |
| Testte "Messor barbarus" metni iki node'da bulunuyordu (altta kalan Bahçe kartı + canlı başlık) | Canlı başlığa `live_species_name` test etiketi ve `assertTextEquals` kullanıldı. |
| İlk tam ekran davranışı (yapışkan immersive) sistem onay katmanı gösterebiliyordu | `WindowInsetsControllerCompat.BEHAVIOR_DEFAULT` kullanıldı; manuel açılışta onay katmanı görülmedi. |
| Yuva bitmap'i hücre-hücre boşluklu, boncuk dizisi gibi görünüyordu | Hücreler taşırılarak çizildi; tüneller ve odalar yumuşak, kaynaşmış bir kesit görünümü aldı. |
| Uzun tür adı/alt bilgi, ay-güneş diskinin üstüne biniyordu | Başlık ve meta `%76` genişlikte sınırlandı; şafakta `Camponotus ligniperda` iki satıra sarılıyor. |

## Kapsam dışı (dürüstçe)

- Pixel 10 Pro XL gerçek cihazda 60 FPS render / pil ölçümü yapılmadı; emülatörde canlı 60 FPS frame döngüsü ve animasyon gözlendi, sayısal jank/pil raporu çıkarılmadı.
- Canlı görünümde pinch-zoom yok (ürün kararı: tam ekran modal, yatay sürükleme; yakınlaştırma koloni detayındaki `NestViewer`'da).
- Canlı ekranda ant yürüyüşleri render katmanıdır; motorun sayısal durumuna etki etmez. Simülasyon hızı değişmeye devam eder.
- Widget/fotoğraf modu yok. Bilimsel kalibrasyon devam ediyor.
