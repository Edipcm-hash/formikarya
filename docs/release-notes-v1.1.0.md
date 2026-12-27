# Formikarya v1.1.0 — Release notes / Sürüm notları

## Türkçe

**Yeni: canlı tam ekran gözlem.** İlk saha defteri tasarımındaki “yaşayan harita” hissi artık uygulamanın içinde, tam ekran ve her an hareketli.

### Yeni özellikler

- **Canlı tam ekran gözlem** (`LiveObserverScreen`): Bahçe'deki alan kartındaki veya koloni detayındaki “Canlı tam ekran izle” düğmesiyle açılır.
- **Gökyüzü simülasyon saatinden gelir:** gece yıldızları ve ay, şafakta pembe-turuncu gökyüzü, gündüz güneşi; tepeler, rüzgârla salınan otlar ve yuva girişindeki toprak kabartması.
- **Hareketli karıncalar:** Kraliçe yavaşça kraliçe odasında dolanır; bakıcılar kuluçka odalarına, işçiler besin deposu/çöp/girişe gider; kaşif ve askerler girişe yönelir. Yüzeyde `fieldPosition` taşıyan toplayıcılar yuva girişinin çevresinde devriye gezer. Bacaklar, antenler ve gövde bölümleri çizilir.
- **Yatay sürükleme:** 200 sütunluk gerçek yuva ızgarası ekran genişliğinden büyüktür; sürükleyerek sol/sağ kanatları, depo ve çöp odalarını keşfedersiniz.
- **Altı koloni arasında geçiş:** alt şeritteki çiplerle Messor, Camponotus, Formica, Lasius, Pheidole ve Tetramorium'a geçilir; başlık, sayımlar, yuva ve gökyüzü anında güncellenir.
- **Tam ekran:** sistem çubukları gizlenir; X veya geri tuşuyla çıkışta sistem çubukları geri gelir. Çıkış dışında hiçbir kontrol yoktur.
- **Gerçek veri, görsel yürüyüş:** Sayımlar, gün/saat, hava, kraliçe ve izlenen bireyler simülasyon durumundan gelir. Yuva kesiti gerçek `NestGrid` kazılmış hücrelerinden üretilir. Yürüyüş rotaları BFS ile bu hücreler üzerinde hesaplanan **render katmanı** animasyonudur; motorun sayısal karınca konumlarını değiştirmez.

### Test ve doğrulama

- **81 otomatik test, 0 başarısız**: 71 JVM (44 domain + 20 simülasyon + 3 veri kodeği + **4 yeni canlı rota planlayıcı testi**) + 10 Android instrumentasyon testi (6 Compose UI + 4 Room/Repository).
- Yeni UI testi: Bahçe → tam ekran canlı gözlem → Camponotus'a geçiş → geri/çıkış → Bahçe. Canlı görünüm sürekli 60 FPS frame döngüsü çalıştırdığı için test, Compose test saatini elle ilerletir.
- Android lint (app debug/release + core:data): **0 hata**; app 26 uyarı, data 8 uyarı (yalnızca bağımlılık/çoğul/ikon notu).
- Emülatör (Android 16, 1080×2340): gündüz, şafak ve gece canlı görünümleri; yüzeyde ve yeraltında hareketli bireyler; yatay sürükleme; koloni değiştirme; X ile çıkış; TR/EN; önceki v1.0 testlerinin tamamı tekrar geçti.
- İmzalı release APK (v2 imza) SHA-256: `86a9387ecce760f092a018378d04d059fca50f7d78dd0b904453e1374e0cce0c` · 12.577.438 bayt.

### Bilinen sınırlar (değişmedi)

- Pixel 10 Pro XL'de gerçek 60 FPS render ve pil tüketimi ölçülmedi.
- 8 saatlik 3600× çevrimdışı yakalama cihaz süresi benchmark edilmedi.
- Widget/fotoğraf modu yok; canlı görünümde pinch-zoom yoktur (tam ekran görünüm yatay kaydırma içerir; yuva detayındaki pinch-zoom korunur).
- Bilimsel kalibrasyon ve düşük güvenli tür alanları hâlâ saha doğrulaması bekliyor.
- Kalıcılık checkpoint + jurnaldir; tam normalize delta şeması değildir.

## English

**New: live full-screen observation.** The “living map” feeling of the first field-notebook design now lives inside the app — full screen, always in motion.

### What's new

- **Live full-screen observation** (`LiveObserverScreen`): open it from “Watch live in full screen” on the Garden field card or on a colony sheet.
- **Sky from simulation time:** stars and moon at night, rose-orange dawn, daytime sun; hills, wind-swayed grass and a soil lip around the nest entrance.
- **Moving ants:** the queen wanders slowly in the queen chamber; nurses visit brood chambers; workers head to the food store, midden or entrance; scouts and soldiers move toward the entrance. Surface foragers with a `fieldPosition` patrol around the nest entrance. Legs, antennae and body segments are drawn.
- **Sideways dragging:** the real 200-column nest grid is wider than the screen; drag to explore the left/right wings, stores and midden.
- **Switch between six colonies:** bottom chips move between Messor, Camponotus, Formica, Lasius, Pheidole and Tetramorium; title, counts, nest and sky update instantly.
- **Immersive:** system bars are hidden and restored on exit via X or Back. There is no control other than leaving.
- **Real data, visual walk:** counts, time, weather, queen and traced individuals come from simulation state. The cutaway is generated from real excavated `NestGrid` cells. Walking routes are a **render-layer** animation computed by BFS on those cells; they do not change the engine's numeric ant positions.

### Verification

- **81 automated tests, 0 failures**: 71 JVM (44 domain + 20 simulation + 3 data codec + **4 new live route planner tests**) + 10 Android instrumentation tests (6 Compose UI + 4 Room/Repository).
- New UI test: Garden → live full screen → switch to Camponotus → Back/exit → Garden. Because the live view runs a continuous 60 FPS frame loop, the test advances the Compose test clock manually.
- Android lint (app debug/release + core:data): **0 errors**; app 26 warnings, data 8 warnings (dependency/plural/icon notes only).
- Android 16 emulator (1080×2340): daytime, dawn and night live views; moving surface and underground individuals; sideways drag; colony switching; exit via X; TR/EN; all previous v1.0 tests pass again.
- Signed release APK (v2 signature) SHA-256: `86a9387ecce760f092a018378d04d059fca50f7d78dd0b904453e1374e0cce0c` · 12,577,438 bytes.

### Known limits (unchanged)

- Real-device 60 FPS rendering and battery on a Pixel 10 Pro XL were not measured.
- Device duration of an 8-hour 3600× offline catch-up was not benchmarked.
- No widget/photo mode; the live view has no pinch-zoom (it is full-screen with sideways panning; colony detail still has pinch-zoom).
- Scientific calibration and low-confidence species fields still need field validation.
- Persistence remains checkpoint + journal, not a fully normalized delta schema.
