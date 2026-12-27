# Formikarya v1.2.0 — Release notes / Sürüm notları

## Türkçe — “Toprağın altında hayat var.”

İlk saha defteri tasarımındaki his, Android'de artık gerçekten **devasa bir dünya**:

- **Tek harita, altı koloni:** 1400×2520'lik karanlık, yosunlu toprakta altı tür yan yana yaşar. Tüm yuvalar ve bölgeler aynı anda görünür.
- **Altı tür, altı farklı yuva:** Hasat Yaylası'nın derin kökü ve yan granaryaları; Marangoz Koyağı'nın sığ, yatay galerileri; Kızıl Tepe'nin geniş merkez çevresinde simetrik kuluçka odaları; Gece Bahçesi'nin küçük yelpazesi; Asker Koyağı'nın üç kollu satellit ağı; Taş Labirenti'nin çapraz bağlantılı ızgarası. Her biri gerçek `NestGrid` hücrelerinden, türün renginde parlayan organik bir kesit olarak çizilir.
- **İki parmakla yakınlaş / uzaklaş, sürükle:** Tüm dünya parmaklarınızın altında hareket eder. Alt çubuktaki − / + / sığdır düğmeleri, + ile seçili koloniye odaklanma ve altı koloni çipi de vardır. 1.0× – 5.5× arası zoom.
- **Karıncaya dokun, bireyi incele:** En yakın gerçek birey seçilir; kartında rolü, görevi, yaşı, enerjisi ve sağlığı görünür (ör. “İşçi · Çöp taşıyor — Formica rufa · Kızıl Tepe — 423 günlük · enerji 92% · sağlık 98%”). Çevresinde nabız gibi bir seçim halkası belirir.
- **Detaylı, eklemli karıncalar:** Tür rengini taşıyan abdomen, thorax, baş, altı eklemli bacak, duyargalar, gözler; kraliçede altın halka, askerde büyük baş ve mandibüller. 192 px sprite'lar yüzlerce birey için ortak kullanılır.
- **Daha gerçekçi toprak:** Yosun adacıkları, binlerce yosun teli, 4.600 toprak tanesi, mineral kırıntıları, gölgeli çakıl taşları, ince kökler, eşyükselti halkaları, yabani yapraklar, altı bölgenin tür renginde iklim lekeleri.
- **Yaşayan sahne:** Simülasyon saatine göre gündüz/şafak/gece, yıldızlar ve ateş böceği parıltıları, yayılan toz zerreleri, nefes alan yuva girişi halkaları, tür renginde bölge haleleri, gerçek yem yamaları (tohum, bal özü, av, mantar). Yüzeyde toplayıcılar girişin çevresinde dolaşır; yuvanın içinde kraliçe, bakıcılar, işçiler, kaşifler ve askerler gerçek odalar arasında yürür.
- **Eski dünyalar kaybolmaz:** v1.1 kayıtlarındaki tek tip yuvalar, uygulama güncellenince kodek çözümlemesi sırasında türlere özgü mimariye yükseltilir. Koloni istatistikleri, bireylerin yaş/enerji/sağlık verileri korunur; yeni topolojide geçersiz kalan birey konumları uygun odalara taşınır. Güncel yuvalar için işlem no-op'tur.
- **Kazı dengesi:** Daha zengin başlangıç yuvaları nedeniyle gerekli hücre eşiği `60 + 9 × işçi kuvveti` olarak yeniden kalibre edildi; küçük koloniler nüfusları arttıkça hâlâ gerçekten kazar.

### Doğrulama

- **89 otomatik test, 0 başarısız**: 78 JVM (47 domain + 20 simülasyon + 3 veri kodeği + 8 app) + 11 Android instrumentasyon testi (7 Compose UI + 4 Room/Repository).
- Yeni testler: altı farklı yuva silueti, tüm odaların girişten erişilebilirliği, eski yuva yükseltmesi; canlı rota planlayıcı ve dünya geometrisi; yakınlaştırma düğmeleri, koloni değiştirme, çıkış ve iki parmak pinch zoom.
- Android lint (app debug/release + core:data): **0 hata**; app 26 uyarı, data 8 uyarı (yalnızca bağımlılık/çoğul/ikon notu).
- Emülatör (Android 16, 1080×2340): altı koloni ve farklı yuvalar, gündüz/şafak/gece, TR/EN, pinch zoom, sürükleme, + ile odaklanma, 3.3× yakın çekim, gerçek karınca inceleme kartı, çıkış; önceki v1.0/v1.1 testlerinin tamamı geçti.
- İmzalı release APK (v2 imza) SHA-256: `bb41dccbdd8a4f31b2c3c1eb4f7a7ae42ac7484d7c3a5b1fa79e53a98a2ce5ab` · 12.631.942 bayt.

### Bilinen sınırlar

- Pixel 10 Pro XL'de gerçek 60 FPS render ve pil tüketimi ölçülmedi; emülatörde 60 FPS frame döngüsü gözlendi, sayısal jank/pil profili çıkarılmadı.
- 8 saatlik 3600× çevrimdışı yakalamanın cihaz süresi ölçülmedi.
- `NestViewer` (koloni detayı) pinch jesti otomatik test edilmedi; canlı dünyanın pinch zoom'u otomatik test edildi.
- Canlı dünyadaki yürüyüş rotaları render katmanıdır; motorun sayısal bireylerini değiştirmez. İnceleme kartı gerçek bireyi okur.
- Widget/fotoğraf modu yok; bilimsel kalibrasyon ve düşük güvenli tür alanları devam ediyor.

## English — “There is life beneath the soil.”

The feeling of the first field-notebook prototype is now a truly **vast world** on Android:

- **One map, six colonies:** Six species live side by side in a 1400×2520 dark, mossy soil. Every nest and territory is visible at once.
- **Six species, six different nests:** Harvest Terrace's deep taproot with granary pods; Carpenter Hollow's shallow horizontal galleries; Red Mound's broad centre with surrounding brood chambers; Midnight Garden's compact fan; Soldier Hollow's three-armed satellite network; Pavement Labyrinth's cross-linked grid. Each is drawn from real `NestGrid` cells as an organic cutaway glowing in the species colour.
- **Pinch zoom and drag:** The whole world moves under your fingers. The bottom − / + / fit controls, + focusing the selected colony and six colony chips are also available. Zoom range 1.0×–5.5×.
- **Tap an ant, inspect the individual:** The nearest real individual is selected. Its card shows role, task, age, energy and health (e.g. “Worker · Carrying waste — Formica rufa · Red Mound — 423 days old · energy 92% · health 98%”). A pulsing ring marks it in the nest.
- **Detailed jointed ants:** Species-coloured abdomen, thorax and head, six jointed legs, antennae and eyes; a golden ring on queens, enlarged head and mandibles on soldiers. Shared 192 px sprites serve hundreds of individuals.
- **More realistic terrain:** Moss patches, thousands of moss hairs, 4,600 soil grains, mineral glints, shaded pebbles, fine roots, contour rings, wild leaves and species-coloured climate fields.
- **A living scene:** Simulated day/dawn/night, stars and drifting fireflies, floating motes, breathing entrance rings, species territory halos, real food patches (seeds, honeydew, prey, fungus). Surface foragers patrol around entrances while the queen, nurses, workers, scouts and soldiers walk between real chambers below.
- **Existing worlds survive:** Single-plan nests in v1.1 saves are upgraded to the species-specific architectures while the codec decodes. Colony statistics and individual age/energy/health are preserved; individual positions that become invalid in the new topology are moved to suitable chambers. The operation is a no-op for current nests.
- **Excavation balance:** With richer starting nests the required-cell threshold was recalibrated to `60 + 9 × nonQueenWorkforce`; small colonies still genuinely excavate as they grow.

### Verification

- **89 automated tests, 0 failures**: 78 JVM (47 domain + 20 simulation + 3 data codec + 8 app) + 11 Android instrumentation tests (7 Compose UI + 4 Room/Repository).
- New tests: six different nest silhouettes, reachability of every chamber from the entrance, one-time legacy nest upgrade; live route planner and world geometry; zoom buttons, colony switching, exit and two-finger pinch zoom.
- Android lint (app debug/release + core:data): **0 errors**; app 26 warnings, data 8 warnings (dependency/plural/icon notes only).
- Android 16 emulator (1080×2340): six colonies and different nests, day/dawn/night, TR/EN, pinch zoom, drag, + focus, 3.3× close-up, real ant inspection card and exit; all previous v1.0/v1.1 tests pass again.
- Signed release APK (v2 signature) SHA-256: `bb41dccbdd8a4f31b2c3c1eb4f7a7ae42ac7484d7c3a5b1fa79e53a98a2ce5ab` · 12,631,942 bytes.

### Known limits

- Real-device 60 FPS rendering and battery on a Pixel 10 Pro XL were not measured; the frame loop was observed at 60 FPS on the emulator, without a numeric jank/battery profile.
- Device duration for an 8-hour 3600× offline catch-up was not benchmarked.
- The colony-detail `NestViewer` pinch gesture was not automated; the living-world pinch zoom was tested automatically.
- Walking routes in the living world are a render layer and do not change the engine's numeric individuals. The inspection card reads the real individual.
- No widget/photo mode; scientific calibration and low-confidence species fields remain open.
