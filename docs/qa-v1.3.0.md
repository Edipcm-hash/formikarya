# Formikarya v1.3.0 — Komşuluk ağı QA kaydı

Tarih: 27 Aralık 2026 · Android 16 emülatör (wyrm36), 1080×2340, API 36

Önceki kayıtlar: [qa-v1.0.md](qa-v1.0.md), [qa-v1.1.0.md](qa-v1.1.0.md), [qa-v1.2.0.md](qa-v1.2.0.md). Bu belge v1.3'te eklenen koloniler arası etkileşimleri ve regresyonu kapsar.

## Sonuç özeti

| Katman | Sonuç |
|:--|:--|
| Domain birim testleri | **49 / 49** |
| Simülasyon birim testleri | **23 / 23** |
| Veri kodeği JVM testleri | **3 / 3** |
| App canlı rota + dünya geometrisi JVM testleri | **8 / 8** |
| Compose/Activity instrumentasyon (`:app`) | **7 / 7** |
| Room/Repository instrumentasyon (`:core:data`) | **4 / 4** |
| **Toplam otomatik test** | **94 / 94** |
| Android lint app debug + release + core:data | **0 hata** (app 28 uyarı, data 8 uyarı) |
| İmzalı release derlemesi + imza doğrulama | **başarılı (v2)** |
| Emülatörde komşuluk paneli + ilerleyen simülasyon | **başarılı** |

## Yeni mekanik testleri

### `DiplomacyRulesTest` (domain, 2 test)

1. `phaseAt`: `PEACE < TENSION(0.08) < SKIRMISH(0.24) < WAR(activeWar)`; `TRUCE` sürtüşmeyi bastırır; ateşkes bitince evre geri gelir.
2. `truceDaysRemaining`: gün sınırına yukarı yuvarlama; bitiş tick'inde sıfır.

### `DiplomacyAndSkirmishTest` (simülasyon, 3 test)

1. `fresh world starts with varied neighbourhood tension instead of universal war` — 6 koloni, 15 çiftin hepsinde karşılıklı Rivalry kaydı; iki yönde gerilim eşit; 0 sürtüşme; savaş yok; başlangıçta en az iki evre; maksimum gerilim 0.15–0.24.
2. `first contacts and border scuffles emerge within the first weeks and keep numbers valid` — 30 gün sonunda en az bir FIRST_CONTACT ve BORDER_SKIRMISH olayı; bazı çiftlerde `skirmishes>0`; tüm sayımlar ≥0, stoklar sonlu; gerilim 0..1.
3. `war end creates a truce and a won battle transfers food to the winner` — 90 gün sonunda BATTLE ve TRUCE_SIGNED var; ateşkes günü 4–9; en az bir kolonide `foodStolenWde>0`; ateşkesin bir tarafı `activeWar=false`.

## Genişletilen mevcut testler

- `colonyDetailDrawsNestViewerAndBackReturnsToGarden` artık `detail_relations_card`'a kaydırıp varlığını doğruluyor, sonra yukarı kaydırıp geri dönüyor.
- `liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden` artık `live_relations_button` → `live_relations_panel` → `live_relations_close` akışını da test ediyor; zoom düğmeleri, koloni çipiyle tür değişimi ve çıkış korunuyor.
- `SimulationEngineTest` ve `SimulationStateCodecTest` regresyonları: yeni RNG tüketimi ve kodek v2 sonrası tamamı geçti. MiniMax kapsamı: 30 gün nüfus/kuluçka/kazı; 180 gün; aynı tohum aynı başlangıç; farklı tohum farklı başlangıç; savaş gücü/kaybı; kraliçe ölümü/çöküş; offline batch; bozuk/kesik kayıt reddi.

## Emülatörde manuel/otomatik doğrulananlar

- v1.3 debug APK kurulumu; canlı dünya açılışı; yeni `Neighbour book · N` düğmesi alt zoom çubuğunun üstünde, etiketlerle çakışmadan görünüyor.
- **Başlangıç:** Messor için dört gergin + bir sakin komşu; panelde 4 `Tense` + 1 `Peaceful`, “no contact yet”. Farklı türde seçimde (Formica) gergin/sakin örüntüsü değişiyor: tüm çiftler aynı değil.
- **Zaman ilerlemesi:** Uygulama arka plana alınıp gerçek beklemeden sonra offline yakalama ile gün ~10'a gelindiğinde panel satırları `Border scuffles` ve `Tense` evrelerini, “last contact 9–10 days ago” bilgisini gösterdi. Yaklaşık gün 47'de Lasius için Camponotus ve Tetramorium satırları `Sınır sürtüşmeleri` evresinde `Sürtüşme: 2`, `Son temas: 0/3 gün önce` bilgisini gösterdi; farklı bir koloni (Formica) seçiminde de kendi komşulukları doğru listelendi. Savaş yağması ve ateşkes bu oturumda panelde görülmedi; deterministik simülasyon testlerinde doğrulandı.
- **Komşuluk defteri UI:** Türkçe ve İngilizce panel; başlık/alt başlık, altı koloni çipi (yatay kaydırmalı), beş satır; her satırda renk noktası, site adı, Latince tür adı, evre etiketi, dolan gerilim çubuğu ve son temas bilgisi. Çökmelerin olmaması; `logcat` FATAL yok.
- **Koloni detayı:** `RelationsCard` yaşamsal kartın altında; `detail_relations_card` ve satır etiketleri UI testte doğrulandı.
- **Zaman Çizelgesi:** `UiText` üç yeni olay türünü ve yağma açıklamasını eşliyor; derleme ve regresyon testleri geçti.
- **Otomatik UI:** 7/7 app instrumentasyon testi geçti (Komşuluk Defteri aç/kapat, zoom, pinch, koloni detayı + RelationsCard, diğer tüm sekmeler).

## Düzeltilen sorunlar / ayarlamalar

| Sorun | Düzeltme |
|:--|:--|
| İlk diplomasi ayarında 30 gün içinde 15 çiftin neredeyse tamamı hızla sürtüşmeye geçiyor, 120 günde çok fazla sürtüşme/savaş birikiyordu | Gerilim artışı `0.0004 + 0.013×yakınlık²×...` ile uzak komşuları frenledi; başlangıç eşiği `0.025–0.235`, sürtüşme eşiği 0.24; sürtüşme olasılığı ve bekleme süresi (7 gün) düşürüldü. Probe: gün 0'da 13 Tension + 2 Peace; gün 5'te ilk Scuffle evresi; gün 30'da 5 Tense + 10 Scuffle (iki test tohumunda). |
| Aynı ağırlıkla tüm çiftlerin gerilimi artıyordu | Yakınlık karesi ve mevsim ağırlığı eklendi; başlangıç RNG tüketmeden tohumlanıyor, böylece dünya kuruluşunun diğer akışı bozulmuyor. |
| Yeni Rivalry alanları eski kayıtları bozacaktı | Kodek `VERSION=2`; `readColony(input, version)` v1'de eski alanları okuyup yeni alanları varsayılanla bırakıyor. Eski yuva yükseltmesi ve bozuk/kesik kayıt reddi korunuyor. |
| Komşuluk bilgisi yalnızca simülasyon günlüğünde kalıyordu | Komşuluk Defteri paneli + harita yayları + koloni detayı kartı + olay başlıkları eklendi. |
| Haritadaki yaylar başlangıçta çok soluktu/görünmüyordu | Odaklanan yaylar kalın/açık halkalı; sürtüşme ve savaşta orta işaret ve kıvılcımlar; TENSION yayları yalnızca seçili koloni için çizilerek kalabalık önlendi. |
| Alt düğme eklenince etiketler arayüzün arkasına girebilirdi | Güvenli alanlar 198dp (inspector açıkken 298dp) olarak güncellendi; UI testlerinde ve ekran görüntülerinde taşma yok. |

## Kapsam dışı / dürüstlük notları

- Komşuluk sabitleri oyun/model kalibrasyonudur; tür başına saha verisiyle doğrulanmadı.
- v1.2 → v1.3 gerçek eski veritabanı göçü cihaz üstünde otomatik koşulmadı; v1 kod çözme yolu koda ve birim testlerine dayanıyor.
- Pixel 10 Pro XL gerçek 60 FPS/pil profili ve 8 saatlik 3600× offline süresi hâlâ ölçülmedi.
- Canlı dünyadaki yürüyüş rotaları render katmanıdır; komşuluk verileri, savaş kayıpları, yağma ve ateşkes motorun gerçek durumudur.
- `NestViewer` pinch jesti otomatik test edilmedi; widget/fotoğraf modu yok.
