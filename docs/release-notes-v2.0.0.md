# Formikarya v2.0.0 — Saha canlanıyor

## Türkçe

### Öne çıkanlar

- **24 kolonili yeni dünya:** Yeni kurulan dünyalar altı türden dörder koloniyle (24) başlar. Yuvalar 4×6 saha düzeninde 24 siteye yerleşir; her koloninin 23 komşuluk kaydı olur. Eski kayıtlar okunmaya devam eder ve altı kolonili dünyalarını korur.
- **WorldFrame + komut kuyruğu:** `SimulationController` her değişimde değişmez `WorldFrame` yayınlar; canlı dünyadaki besin bırakma `WorldCommand.OfferFood` kuyruğundan geçer.
- **v3 kalıcılık:** Hava geçişleri, yaprak biti çiftlikleri, diapause, alate/nuptial, yetimlik/veraset, besin TTL’leri ve günlük besin kotası kayda girer. v1/v2 okuma yolları korunur. Room yıkıcı göç ayarı kaldırılmıştır.
- **Ekosistem:** Ayrı hava RNG’si; bulut, yağmur, sıcak dalgası, soğuk hava, kar ve kuraklık; diapause ve ateşkes; yağmur sonrası nuptial uçuş; yalnız Lasius/Formica yaprak biti çiftlikleri; kraliçe veraseti ve çöküş; besin bozulması.
- **Yeni arayüz:** Saha · Atlas · Defter · Ayarlar. Atlas’ta 24 koloni listesi ve tür dosyaları; Defter’de zaman akışı ve kaynaklı notlar. Bütün ekranlar TR/EN.
- **Nest Lens:** Bir yuvaya uzun basınca açılan, yuva kesitini gerçek perspektif dönüşümüyle inceleten tam ekran lens. Sürükle = yörünge, iki parmak = dön/yakınlaş, Sıfırla = ilk açı. Yüzey/iç bireyler canlı örneklenir.
- **Sinematik yönetmen:** Önemli olaylara göre çekim seçer, kamera yumuşatır, 4 saniyelik altyazı ve belgesel HUD’ı gösterir. Dokununca çıkar.
- **Feromon ısı haritası:** Gerçek 60×40 feromon tabanından iz ve alarm katmanları, açılıp kapanabilen bitmap.
- **Fotoğraf modu, takip kamerası, kategori filtreleri, “Sen yokken” özeti.**
- **Besin 2.0:** Günde en fazla üç dış besin; kullanılan kota göstergesi; aşılırsa açıklayıcı mesaj. Ayarlar’daki **Saf gözlem** modu saha beslemeyi kilitler.
- **Katmanlı adaptif ses:** Rüzgâr, yağmur, şafak kuşları, yuva toprağı ve çırcır böceği; havaya, saate ve zoom’a göre 2 saniyelik geçiş. Arka planda susar, öne gelince sürer.
- **Pil/yaşam döngüsü:** Uygulama arka plana geçince tick döngüsü durur, checkpoint alınır; öne gelince kayıttan catch-up çalışır.
- **CI:** GitHub Actions’ta JVM testleri, lint ve API 36 emülatör instrumentation işi.

### Doğrulama

- **97 JVM testi, 0 başarısız:** 49 domain + 32 simulation + 4 data + 2 snapshot + 10 app.
- **11 emülatör instrumentation testi, 0 başarısız:** 7 app UI + 4 Room/data.
- **Android lint:** 0 hata (app debug + core:data debug); yalnızca uyarılar var.
- **APK:** `artifacts/formikarya-v2.0.0.apk` · 14.133.078 bayt · SHA-256 `afe0297e263e16d517eb43ca07e2db0084c63df53357c0e3f2fb7f6355720027`
- İmza: APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4` (v1.x ile aynı).
- Paket: `com.formicarium.app`, versionName `2.0.0`, versionCode `6`, minSdk 26, targetSdk 36.

### Bilinen sınırlar (dürüst teslim notu)

- **Nest Lens Filament mesh’i değil:** Lens, Compose `graphicsLayer` perspektifiyle gerçek rotationX/Y ve cameraDistance kullanan bir 3B dioramadır; altı türün poligonal hacimsel modelleri yoktur.
- **LOD ağırlıklı olarak render katmanında:** 24 koloni motor tarafından ayrıntılı simüle edilir; sahnede tam birey/rota çizimi seçili yuvayla sınırlanır, sprite atlası tür başına paylaşılır. Motor içi kademeli LOD yoktur.
- **WorldFrame geçişi tamamlanmadı:** Kare/komut altyapısı ve projeksiyon vardır; eski ekranların çoğu hâlâ `AppUiState` içindeki anlık dünyayı okur.
- **Tasarım sistemi kısmi:** Ortak Material 3 teması ve yeni Atlas/Defter ekranları var; ayrı bir `:designsystem` modülü ve özel tablet/yatay düzeni yoktur.
- **Not havuzu:** İlginç not havuzu 32 özenli not + 3 dakikalık ritimdir; sözleşmedeki 120–150 yeni kaynaklı not hedefine ulaşılmadı.
- **Ölçüm:** Macrobenchmark modülü, 60 FPS/pil ölçümü ve gerçek v1.4 snapshot fixture’ları eklenmedi. CI iş akışı eklendi; ilk uzak koşu bu not yazılırken doğrulanmadı.
- **Eski dünyalar:** v1.4 kaydını yükselten kullanıcı altı kolonili dünyasında kalır; 24 koloni yeni dünya içindir.
- 2.1’e bırakılanlar (widget, PNG dışa aktarma, klip, 5 dk checkpoint profili, klavye kısayolları, ek türler) bu sürümde yoktur.

## English

### Highlights

- **A 24-colony new world:** New worlds start with four colonies of each of six species. Twenty-four nests use a 4×6 field layout and each colony has 23 neighbour records. Existing saves stay readable and keep their six-colony world.
- **Immutable WorldFrame + command queue:** the controller publishes an immutable `WorldFrame` on every change; field feeding goes through `WorldCommand.OfferFood`.
- **Codec v3:** weather transitions, aphid farms, diapause, alates/nuptial flights, orphan succession, food TTLs and the daily offering quota are persisted; v1/v2 readers remain. Room’s destructive fallback was removed.
- **Ecosystem:** separate weather RNG; cloud, rain, heatwave, cold snap, snow and drought; diapause and truces; rain-triggered nuptial flights; Lasius/Formica aphid farms; queen succession and collapse; food spoilage.
- **New information architecture:** Field · Atlas · Journal · Settings. Atlas lists 24 colonies and species dossiers; Journal holds the timeline and sourced notes. Fully TR/EN.
- **Nest Lens:** long-press a nest for a full-screen perspective diorama using real rotationX/rotationY and cameraDistance, live sampled ants, orbit/zoom/reset.
- **Cinematic director:** event-scored shots, smoothed camera, four-second subtitles, HUD hiding; tap to exit.
- **Pheromone heatmap:** trail and alarm layers from the real 60×40 field.
- **Photo mode, follow camera, category filters, “while you were away” summary.**
- **Feeding 2.0:** at most three offerings per simulation day, quota HUD, explanatory limit message; **Safe observation** setting locks field feeding.
- **Layered adaptive sound:** wind, rain, dawn birds, nest soil and crickets crossfaded over two seconds by weather, hour and zoom; pauses in background.
- **Battery/lifecycle:** the tick loop stops on background, checkpoints, and catches up from disk on return.
- **CI:** GitHub Actions for JVM tests, lint and an API 36 emulator instrumentation job.

### Verification

- **97 JVM tests, 0 failed:** 49 domain + 32 simulation + 4 data + 2 snapshot + 10 app.
- **11 emulator instrumentation tests, 0 failed:** 7 app UI + 4 Room/data.
- **Android lint:** 0 errors (app debug + core:data debug); warnings remain.
- **APK:** `artifacts/formikarya-v2.0.0.apk` · 14,133,078 bytes · SHA-256 `afe0297e263e16d517eb43ca07e2db0084c63df53357c0e3f2fb7f6355720027`
- Signature: APK Signature Scheme v2; certificate SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4` (same as v1.x).
- Package: `com.formicarium.app`, versionName `2.0.0`, versionCode `6`, minSdk 26, targetSdk 36.

### Known limits (honest delivery note)

- **Nest Lens is not a Filament mesh:** it is a 3D diorama rendered through Compose `graphicsLayer` with real rotationX/Y and cameraDistance; there are no polygonal volumetric models for the six species.
- **LOD is mostly at render level:** 24 colonies are simulated in detail; full per-ant drawing is limited to the selected nest, sprite atlases are shared per species. There is no in-engine tiered LOD.
- **WorldFrame migration is incomplete:** the frame/command infrastructure and projector exist, but most legacy screens still read the mutable world from `AppUiState`.
- **Design system is partial:** shared Material 3 theme plus new Atlas/Journal screens; no separate `:designsystem` module and no dedicated tablet/landscape layout.
- **Note pool:** 32 curated interesting notes with a three-minute rhythm; the 120–150 sourced-note target was not reached.
- **Measurement:** no Macrobenchmark module, 60 FPS/battery measurements or real v1.4 snapshot fixtures. The CI workflow exists; its first remote run was not verified while writing this note.
- **Legacy worlds:** a v1.4 save keeps its six colonies; 24 colonies are for new worlds.
- Deferred to 2.1: widget, PNG export, clip recording, five-minute checkpoint profile, keyboard shortcuts, extra species.
