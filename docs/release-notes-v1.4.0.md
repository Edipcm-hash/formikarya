# Formikarya v1.4.0 — Daha canlı bir dünya

## Türkçe

### Eklenenler

- **Daha doğal yürüyüş:** Karıncalar artık dört yürüyüş fazı kullanır. Üç çift bacak sırayla kalkıp uzanır; yürüme hızı hafifçe hızlanıp yavaşlar. Gait kareleri arka planda üretilir, çizim 60 FPS akışını bozmaz. Sprite boyutu bellek için 160 px'e indirildi.
- **Dokunarak besin bırakma:** Canlı dünyadaki yeni **Besin bırak / Drop food** düğmesi bir besin tepsisi açar (Tohum, Bal özü, Av). Haritada bir noktaya dokununca besin gerçek bir `FoodPatch`'e dönüşür; yenilenmez, sınırlı miktardadır ve motorun kendi toplama seçimiyle keşfedilir. Besin kısa bir bildirim ve nabız gibi atan sıcak halkayla gösterilir. Bu, simülasyonda yeni bir `FoodOffering` kuyruğu ve `SimulationEngine.applyOfferedFood` yoluyla uygulanır.
- **Uzun bas: canlı yuva yakın planı:** Bir yuvanın üzerine basılı tutmak kamerayı 3× yakınlaştırarak o yuvanın içini, gerçek bireylerini ve yollarını canlı gösterir. Bu bir 3B model değil, mevcut kesitin canlı yakın planıdır.
- **Çırcır böceği fonu:** Canlı dünyada sentetik, kısık, 6 saniyelik kesintisiz bir gece sesi döngüsü çalar. Üstteki ♪ düğmesi sesi açar/kapatır; ekrandan çıkınca durur. Ses dosyası `tools/make_cricket.py` ile yeniden üretilebilir.
- **Yalnızca ilginç minik bilgiler:** Bildirimler ve Türler ekranındaki Minik Bilgi kartı artık GBIF taksonomi/yazar satırlarını göstermez; 14 eski özenli not + 18 yeni ilginç entomoloji notu (toplam 32) kullanılır. Tüm 2.234 notluk çevrimdışı arşiv korunur.
- **3 dakikalık ritim:** Minik bilgi kartı ekranda açıkken her 180 saniyede yeni bir nota geçer. Bildirim tarafında WorkManager'ın periyodik alt sınırı (15 dk) yerine, her çalışmadan sonra bir sonrakini 3 dakika sonraya planlayan zincirleme tek seferlik iş kullanılır. WorkManager/Doze bu süreyi geciktirebilir; bu yüzden bu bir “hedef”tir, kronometre garantisi değildir.
- **Ton güncellemesi:** Artık besin bırakılabildiği için “besin eklenemez” metinleri dürüstçe güncellendi.

### Bu sürümde tamamlanmayan istekler

- **1 km alanda galaksi kümesi gibi daha fazla koloni:** Motor hâlâ altı tür kolonisiyle çalışıyor. Onlarca gerçek koloniyi destekleyen ölçek, bellek ve etkileşim grafiği ayrı bir sürüm gerektiriyor; bu sürümde yalnızca 1 km ölçeği/klaster görselleştirmesi yapılmadı.
- **Etkileşim zekâsını 4 katına çıkarma:** v1.3 komşuluk kuralları korunuyor; niceliksel “4× zekâ” ölçülemez bir hedef olduğu için sahte bir sayı verilmedi. Yeni etkileşim kuralları eklenmedi.
- **Gerçek 3 boyutlu yuva içleri:** Yuvalar hâlâ derinlikli 2B kesit olarak çiziliyor; gerçek 3B sahne/perspektifli oda hacimleri yok. Uzun basma canlı yakın plan sunuyor.
- **Detaylı saha araştırması:** Bu sürümde yeni dış kaynak araştırması yapılmadı; yeni notlar genel entomoloji bilgilerinden derlendi.

### Doğrulama

- **95 test, 0 başarısız:** 84 JVM (49 domain + 24 simülasyon + 3 veri + 8 app) + 11 instrumentation (7 UI + 4 Room/data).
- Yeni test: `OfferedFoodTest` — dokunarak bırakılan besin bir sonraki adımda tek seferlik, sonlu, yenilenmeyen gerçek bir yamaya dönüşür.
- Emülatörde (Android 16, 1080×2340) canlı dünyada yeni düğme düzeni, besin tepsisi, “Seeds dropped” bildirimi ve haritada halkalı besin yaması; yuvaya uzun basınca 3.0× canlı iç görünüm; ayarlar/Türler kartı ve UI testleri (7/7 app, 4/4 data) doğrulandı.
- Android lint: **0 hata**, app 28 + data 8 uyarı.
- İmzalı APK SHA-256: `767c11ffb73a773dcaac173821b09670e83073acfc819ca7bf171d92b3097509` · 12.962.942 bayt.

## English

### Added

- **More natural walking:** Ants now use four gait phases. Each of their three leg pairs lifts and reaches in turn, while pace rises and falls gently. Gait frames are produced off the main thread; sprites were reduced to 160 px for memory.
- **Tap-to-feed:** The new **Drop food** button in the living world opens a tray (Seeds, Honeydew, Prey). Tap a point on the map and the offering becomes a real, finite, non-regenerating `FoodPatch`, discovered and harvested by the engine's own rules. A short notice and a pulsing warm ring mark it. Implemented through a new `FoodOffering` queue and `SimulationEngine.applyOfferedFood`.
- **Long-press a nest:** Holding a nest opens a 3× live close-up of its interior, real individuals and routes. This is a live close-up of the existing cutaway, not a 3D model.
- **Cricket ambience:** A quiet, synthesised six-second night loop plays in the living world. The ♪ button toggles it; it stops on leaving the screen. Regenerate the WAV with `tools/make_cricket.py`.
- **Only interesting small notes:** Notifications and the Species trivia card now exclude GBIF taxonomy/authorship rows; they use 14 old curated notes + 18 new interesting entomology notes (32 total). The full 2,234-note offline archive remains.
- **Three-minute rhythm:** The open trivia card advances every 180 seconds. For notifications, instead of WorkManager's 15-minute periodic minimum, a chained one-off job schedules the next run three minutes after each run. WorkManager/Doze may delay it, so this is a target rather than a stopwatch guarantee.
- **Wording update:** “No feeding” copy was updated honestly now that offerings are possible.

### Requested but not delivered in this release

- **More colonies / a 1 km galaxy-cluster layout:** The engine still runs six species colonies. A real many-colony scale, memory and interaction graph is a separate release; no 1 km/cluster visualisation was faked.
- **4× interaction intelligence:** v1.3 diplomacy rules remain; no quantified “4× intelligence” was claimed and no new interaction rules were added.
- **True 3D nest interiors:** Nests remain richly drawn 2D cutaways; real volumetric/perspective 3D chambers were not built. Long-press gives a live close-up.
- **Detailed external research:** No new external literature review was done this release; the new notes are general entomology compilation.

### Verification

- **95 tests, 0 failures:** 84 JVM (49 domain + 24 simulation + 3 data + 8 app) + 11 instrumentation (7 UI + 4 Room/data). New `OfferedFoodTest` confirms an offering becomes exactly one finite, non-regenerating patch.
- Emulator (Android 16, 1080×2340): new bottom action row, food tray, “Seeds dropped” notice and ringed food patch on the map; 3.0× live interior close-up after long-press; full app instrumentation 7/7 and data 4/4 passed.
- Android lint: **0 errors**, app 28 + data 8 warnings.
- Signed APK SHA-256: `767c11ffb73a773dcaac173821b09670e83073acfc819ca7bf171d92b3097509` · 12,962,942 bytes.
