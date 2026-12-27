# Formikarya v1.0 — Release notes / Sürüm notları

## Türkçe

Formikarya'nın ilk sürümü: altı gerçek karınca türünün müdahalesiz, gerçek zamanlı koloni simülasyonu.

**Öne çıkanlar**

- Altı gerçek tür: *Messor barbarus, Camponotus ligniperda, Formica rufa, Lasius niger, Pheidole pallidula, Tetramorium caespitum*.
- 200×120 yuva kesiti; sürükleme ve iki parmakla 1–7× yakınlaştırma. Odalar, tüneller, kazı, sıcaklık/nem dokusu ve izlenen bireyler gerçek simülasyon verisinden çizilir.
- Kuluçka gelişimi, açlık, protein açığı, hastalık, çöp yükü, adaptif asker üretimi, savaşlar, kraliçe düellosu, yetim kalma ve çöküş.
- Paylaşılan besin alanı; tohum/bal özü/av yamaları; feromon izi, etki haritası ve bölge payı.
- 1× / 60× / 3600× gözlem hızı. Uygulama kapalıyken geçen süre deterministik offline catch-up ile işlenir.
- 2.214 çevrimdışı bilgi notu (GBIF Backbone CC BY 4.0 + özenli tür notları), kaynak etiketli minik bildirimler.
- Tam Türkçe + English arayüz; anında dil geçişi.
- Room checkpoint + olay/tarihçe jurnali; foreground service; WorkManager güvenlik ağı.

**Doğrulama**

- 76 otomatik test, 0 hata: 67 JVM (44 domain + 20 simülasyon + 3 veri kodeği) + 9 Android instrumentasyon testi (5 Compose UI + 4 Room/Repository).
- Android lint (app debug/release + core:data): 0 hata.
- Android 16 emülatör (1080×2340): kurulum, tüm ekranlar, TR↔EN, yuva kesiti, Room snapshot, servis, iki bildirim kanalı, örnek not ve `force-stop` sonrası offline yakalama doğrulandı.
- Sürüm APK'sı imzalıdır; SHA-256: `3a06f300a5d9e3d604391c76adef665e28ad0324f6878d5c114e47a126bea08f`
- İmza sertifikası SHA-256: `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`

**Bilinen eksikler**

- Pixel 10 Pro XL'de 60 FPS render ve pil ölçümü yapılmadı.
- 8 saatlik 3600× çevrimdışı yakalama süresi ölçülmedi.
- Pinch-zoom otomatik jest testi, widget ve fotoğraf modu yok.
- “%90 gerçekçilik” bir hedeftir; ekolojik kalibrasyon ve düşük güvenli tür alanları için saha doğrulaması gerekir.
- v1.0 kalıcılığı checkpoint + jurnaldir; tam normalize delta şeması değildir.

## English

The first release of Formikarya: an intervention-free, real-time colony simulation of six real ant species.

**Highlights**

- Six real species: *Messor barbarus, Camponotus ligniperda, Formica rufa, Lasius niger, Pheidole pallidula, Tetramorium caespitum*.
- A 200×120 nest cutaway with drag and 1–7× pinch-zoom. Chambers, tunnels, excavation, temperature/humidity and traced individuals are drawn from actual simulation state.
- Brood development, hunger, protein debt, disease, waste load, adaptive soldier production, battles, a rare queen duel, orphaning and collapse.
- A shared food field with seeds/honeydew/prey patches; trail pheromones, influence map and territory share.
- 1× / 60× / 3600× observation speeds. Time elapsed while the app is closed is processed by deterministic offline catch-up.
- 2,214 offline notes (GBIF Backbone CC BY 4.0 + curated species notes) and small notifications with sources.
- Full Turkish + English interface with instant language switching.
- Room checkpoint + event/history journal; foreground service; WorkManager safety net.

**Verification**

- 76 automated tests, 0 failures: 67 JVM (44 domain + 20 simulation + 3 data codec) + 9 Android instrumentation tests (5 Compose UI + 4 Room/Repository).
- Android lint (app debug/release + core:data): 0 errors.
- Android 16 emulator (1080×2340): install, all screens, TR↔EN, nest rendering, Room snapshot, service, both notification channels, sample note and offline catch-up after `force-stop`.
- Release APK is signed. SHA-256: `3a06f300a5d9e3d604391c76adef665e28ad0324f6878d5c114e47a126bea08f`
- Signing certificate SHA-256: `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`

**Known gaps**

- 60 FPS rendering and battery consumption were not measured on a real Pixel 10 Pro XL.
- Device duration of an 8-hour 3600× offline catch-up was not benchmarked.
- No automated pinch-zoom gesture test, no widget or photo mode.
- “90% realism” is a target; ecological calibration and field validation of low-confidence species fields are still required.
- v1.0 persistence is checkpoint + journal, not a fully normalized delta schema.
