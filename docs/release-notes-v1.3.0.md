# Formikarya v1.3.0 — Release notes / Sürüm notları

## Türkçe — Komşular birbirini tanıyor

Altı koloni artık yalnızca aynı haritayı paylaşmıyor; **birbirleriyle gerçekten etkileşiyorlar.**

### Yeni: Komşuluk ağı ve barış zamanı etkileşimleri

- **15 ikili ilişki, beş evre:** Her komşu çift için gerilim, ilk temas, sınır sürtüşmesi, savaş ve ateşkes gerçek kurallarla ilerler. Başlangıçta herkes aynı değildir: girişleri yakın ve saldırgan türler **Gergin**, uzak sakin çiftler **Sakin** başlar. Hiçbir çift savaşta başlamaz.
- **Devriye sürtünmesi:** Giriş yakınlığının karesi ve iki türün saldırganlık ortalaması, mevsimle (ilkbahar/yaz/sonbahar/kış) ölçeklenen günlük bir gerilim üretir. Bir taraftaki gerilim diğer tarafa eşitlenir.
- **İlk temas (yeni olay):** Gerilim eşiğini aşan komşuların devriyeleri sınırda karşılaşır; Zaman Çizelgesi'ne “İlk temas” düşer. Son temas günden güne takip edilir.
- **Sınır sürtüşmesi (yeni olay):** Savaşa dönüşmeyen küçük devriye çatışmaları; 7 günlük bekleme sonrası olasılıksal. Her taraftan en fazla 2 asker + 2 işçi katılır; gerçek kayıplar `CasteCounts`'tan düşer, midden/moral/stres/etki haritası güncellenir ve karşılıklı `skirmishes` sayacı artar. Gerilimi bir miktar tırmandırır ama `activeWar` başlatmaz.
- **Savaş yağması:** Büyük savaş muharebesini kazanan koloni, yenilenin **her besin türünden %6'sını** gerçek stoktan alır. Yağma miktarı `BATTLE` olay verisine (`foodTaken`) ve galibin ilgili `Rivalry.foodStolenWde` alanına işlenir; Zaman Çizelgesi yağmalı açıklamayı gösterir.
- **Ateşkes (yeni olay):** Savaş sona erince iki taraf **4–9 günlük ateşkes** ilan eder. Bu sürede sınır sürtüşmesi ve savaş olmaz; gerilim normalden hızlı (`×0.965`/gün) yatışır. Ateşkes kalkınca ilişki kaldığı gerilime göre yeniden evrelenir.
- **Kalıcı Rivalry alanları:** `skirmishes`, `lastSkirmishTick`, `truceUntilTick`, `lastContactTick`, `firstContactTick`, `foodStolenWde`. Kodlayıcı **v2**; v1/v1.2 kayıtları yeni alanlar varsayılan değerlerle okunur. Eski yuvaların türlere özgü mimariye yükseltilmesi korunur.

### Yeni arayüz

- **Canlı dünyada “Komşuluk defteri · N” düğmesi.** Panelde seçili koloninin beş komşusu, evreye göre sıralı akıllı kartlar: tür rengi, site adı, evre etiketi, dolan gerilim çubuğu, savaş/sürtüşme/ateşkes/yağma/son temas satırı.
- **Sınıra odaklanma:** Bir satıra dokununca panel kapanır ve kamera iki girişin orta noktasındaki **komşuluk yayına** odaklanır. Yay odaklanmış halde açık renk halkayla vurgulanır.
- **Harita üstünde görünür diplomasi:** Seçili koloninin `TENSION`/`SKIRMISH` komşuları, tüm `WAR` ve `TRUCE` çiftleri tür/evre renkli kavisli yaylarla çizilir. Gerginlik kesikli soluk çizgi; sürtüşme amber, kesikli hareketli; savaş koral, ortasında nabız gibi atan çapraz işaret ve yörüngede dönen kıvılcımlar; ateşkes nane yeşili, ortasında yatay bar işareti.
- **Koloni detayında “Komşuluk Defteri” kartı:** Yaşamsal göstergelerden sonra beş komşunun evresi, gerilim çubuğu, sürtüşme/savaş/ateşkes ve son temas özeti. Böylece etkileşimler canlı dünyayı açmadan da görünür.
- **Zaman Çizelgesi:** “İlk temas”, “Sınır sürtüşmesi”, “Ateşkes” başlıkları ve açıklamaları; büyük muharebelerde yağma bilgisi. Eski `BATTLE` başlığı “Muharebe/Battle” olarak netleştirildi.
- **TR/EN:** Tüm yeni etiket, evre adı, olay başlığı ve açıklaması iki dilde.

### Doğrulama

- **94 otomatik test, 0 başarısız:** 83 JVM (49 domain + 23 simülasyon + 3 veri kodeği + 8 app) + 11 Android instrumentasyon testi (7 Compose UI + 4 Room/Repository).
- Yeni testler: `Rivalry.phaseAt` eşikleri ve ateşkes günü yuvarlaması; başlangıçta savaşsız, en az iki evreli 15 çift; 30 gün içinde ilk temas + sınır sürtüşmesi + sayı/iyileşme değişmezleri; 90 gün içinde muharebe, ateşkes ve gerçek stok yağması. UI testi Komşuluk Defteri'ni açar/kapatır; koloni detayı testi yeni özet kartını doğrular.
- Android lint (app debug/release + core:data): **0 hata**; app 28 uyarı, data 8 uyarı (bağımlılık/çoğul/ikon notları).
- Emülatör (Android 16, 1080×2340): TR ve EN Komşuluk Defteri, koloni seçimi, başlangıçtaki gergin/sakin çeşitliliği, offline yakalama sonrası “sınır sürtüşmeleri” evresine geçiş, son temas güncellemeleri, koyu panel kartları.
- İmzalı release APK (v2 imza) SHA-256: `0b51bab00388b8d1b1702233f8cc5bee5e22741a46b680434852d68af53555c1` · 12.675.050 bayt.

### Bilinen sınırlar / dürüst notlar

- Komşuluk modeli **stilize bir gözlem soyutlamasıdır**: yakınlık, saldırganlık, sürtüşme, yağma ve ateşkes sabitleri model kalibrasyonudur; altı tür için deneysel saha ölçümü değildir.
- Pixel 10 Pro XL'de gerçek 60 FPS render/pil profili, 8 saatlik 3600× çevrimdışı süre ölçülmedi.
- v1.2 → v1.3 kod kayıt uyumluluğu v1 okuma yolu ve birim testleriyle desteklenir; gerçek bir eski veritabanı dosyasıyla cihaz üstü göç ayrıca otomatik test edilmedi.
- Canlı dünyadaki yürüyüş rotaları render katmanıdır; komşuluk sayıları, kayıplar, stoklar ve olaylar ise motorun gerçek durumudur. `NestViewer` pinch jesti otomatik test edilmedi. Widget/fotoğraf modu yoktur.

## English — The neighbours know each other

Six colonies no longer just share a map; **they genuinely interact.**

### New: neighbourhood network and peacetime interactions

- **15 pair relations, five phases:** Tension, first contact, border scuffle, war and truce develop by real rules. The start differs per pair: close, aggressive neighbours begin **Tense**, distant calm pairs begin **Peaceful**; no pair starts at war.
- **Patrol friction:** Entrance proximity squared and both species' aggression average produce daily tension, scaled by season (spring/summer/autumn/winter). Both directions are kept equal.
- **First contact (new event):** Patrols of tense neighbours meet at the border; a “First contact” entry lands in the Timeline. Last contact is tracked day by day.
- **Border scuffle (new event):** Small patrol clashes below the war threshold; probabilistic after a 7-day cooldown. Each side commits at most 2 soldiers + 2 workers; real casualties leave `CasteCounts`, midden/morale/stress/influence are updated, both sides increment `skirmishes`. Tension rises a little, but `activeWar` is not started.
- **War plunder:** The winner of a full war battle takes **6% of each food type** from the loser's real stock. The amount is written to the `BATTLE` event (`foodTaken`) and the winner's `Rivalry.foodStolenWde`; the Timeline shows a plunder description.
- **Truce (new event):** War exhaustion imposes a **4–9 day truce**. No scuffles or battles occur and tension cools faster (`×0.965`/day). After the truce the pair re-enters the phase implied by its remaining tension.
- **Persistent Rivalry fields:** `skirmishes`, `lastSkirmishTick`, `truceUntilTick`, `lastContactTick`, `firstContactTick`, `foodStolenWde`. Codec **v2**; v1/v1.2 saves load the new fields with defaults. The upgrade of old single-plan nests stays in place.

### New interface

- **“Neighbour book · N” button in the living world.** For the selected colony the panel lists five neighbours sorted by phase: species colour, site name, phase label, a filled tension bar and a line with battles/scuffles/truce/plundered WDE/last contact.
- **Focus a border:** Tapping a row closes the panel and aims the camera at the **neighbourhood arc** between the two entrances (1.65×). The focused arc is ringed in a light colour.
- **Diplomacy drawn on the map:** The selected colony's `TENSION`/`SKIRMISH` neighbours and every `WAR`/`TRUCE` pair are drawn as curved, phase-coloured arcs. Tension is dotted pale; scuffle amber, animated dashes; war coral with a pulsing crossed marker and orbiting sparks; truce mint with a horizontal bar marker.
- **“Neighbour book” card in colony detail:** After the vitals, five neighbours with phase, tension bar and scuffle/battle/truce/last-contact summary. Interactions are visible without opening the living world.
- **Timeline:** new “First contact”, “Border scuffle”, “Truce” titles/descriptions and plunder information on big battles. The old `BATTLE` title is now clearly “Battle/Muharebe”.
- **TR/EN:** every new label, phase, event title and description exists in both languages.

### Verification

- **94 automated tests, 0 failures:** 83 JVM (49 domain + 23 simulation + 3 data codec + 8 app) + 11 Android instrumentation tests (7 Compose UI + 4 Room/Repository).
- New tests: `Rivalry.phaseAt` thresholds and truce-day rounding; 15 pairs at start with no war and at least two phases; first contacts, border scuffles and invariant counts within 30 days; a battle, truce and real stock plunder within 90 days. The UI test opens/closes the Neighbour book and the colony-detail test checks the new summary card.
- Android lint (app debug/release + core:data): **0 errors**; app 28 warnings, data 8 warnings (dependency/plural/icon notes).
- Android 16 emulator (1080×2340): TR and EN Neighbour book, colony selection, varied tense/calm start, phase transition to “Border scuffles” and last-contact updates after offline catch-up, dark panel cards.
- Signed release APK (v2 signature) SHA-256: `0b51bab00388b8d1b1702233f8cc5bee5e22741a46b680434852d68af53555c1` · 12,675,050 bytes.

### Known limits / honest notes

- The neighbourhood model is a **stylised observational abstraction**: proximity, aggression, scuffle, plunder and truce constants are model calibration, not experimental field measurements for the six species.
- Real-device 60 FPS rendering/battery on a Pixel 10 Pro XL and an 8-hour 3600× offline duration were not measured.
- v1.2 → v1.3 save compatibility is supported by the v1 read path and unit tests; a real old database file has not been migrated in an automated on-device test.
- Walking routes in the living world are a render layer; neighbourhood counts, casualties, stocks and events are real engine state. The `NestViewer` pinch gesture was not automated. No widget/photo mode.
