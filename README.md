# Formikarya

**Kendi kendine işleyen bir dünya.** Altı gerçek karınca türünün, müdahale edemediğiniz ama dikkatle izleyebileceğiniz gerçek zamanlı koloni simülasyonu.

[![Version](https://img.shields.io/badge/version-1.4.0-E3AC56?style=flat-square&labelColor=1C231A)](https://github.com/Edipcm-hash/formikarya/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20%C2%B7%20API%2026%2B-44543A?style=flat-square&labelColor=1C231A)](#kurulum)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-B56243?style=flat-square&labelColor=1C231A)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-E3AC56?style=flat-square&labelColor=1C231A)](#mimari)
[![Tests](https://img.shields.io/badge/tests-95%20passing-44543A?style=flat-square&labelColor=1C231A)](#testler)
[![License](https://img.shields.io/badge/license-MIT-E3AC56?style=flat-square&labelColor=1C231A)](LICENSE)

[English README](README.en.md) · [Tüm ekran görüntüleri](docs/screenshots) · [Mimari](docs/architecture.md) · [Tür parametreleri](docs/species-parameters.md) · [QA raporu v1.4](docs/qa-v1.4.0.md) · [Sürüm notları](docs/release-notes-v1.4.0.md) · **[2.0 planı](docs/formikarya-2.0-plan.md)**

![Formikarya tanıtım görseli](docs/media/banner.png)

> **Formikarya bir gözlem dünyası.** Koloni kuramaz, savaş başlatamaz, kraliçeyi değiştiremezsiniz. İzlersiniz, dil seçer, zaman hızını değiştirir, yuva kesitini yakınlaştırır; v1.4'ten itibaren canlı dünyada **dokunarak küçük bir besin bırakabilirsiniz.** Altı koloninin kendi kendine kurduğu komşuluklar, sınır sürtüşmeleri, ateşkesler ve tek tek karıncalar siz yokken de işlemeye devam eder.

## Neden Formikarya?

- **Gerçek zamanlı ama nazik.** Saniyede 20 kez uyanan bir sürücü motoru ilerletir; ekran 60 FPS'te, ayrı bir ritimde çizilir. 1×, 60× ve 3600× gözlem hızları vardır.
- **Uygulama kapalıyken de ilerler.** Geri döndüğünüzde geçen süre hesaplanır; aynı deterministik tick'ler toplu hâlde işlenir. Tahmin yok, aynı motor çalışır.
- **Altı gerçek tür.** *Messor barbarus, Camponotus ligniperda, Formica rufa, Lasius niger, Pheidole pallidula, Tetramorium caespitum*. Hepsi kendi diyeti, ömrü, sıcaklık aralığı, yuvası, uçuş mevsimi ve mizacıyla gelir.
- **Gerçek yuvalar.** Her koloninin 200×120 ızgarasında kazılmış tüneller, kraliçe/yumurta/larva/pupa odaları, besin deposu ve çöp odası vardır. İşçiler gün geçtikçe yeni hücreler kazar; sıcaklık ve nem hücre hücre değişir.
- **Devasa canlı dünya (v1.2).** Bahçe'deki “Canlı tam ekran izle” düğmesi tek bir karanlık, yosunlu toprağı açar: **altı koloni, altı tür, altı farklı yuva** yan yana. 1400×2520'lik haritayı iki parmakla yakınlaştırıp uzaklaştırarak, sürükleyerek gezersiniz; alt çubuktaki − / + / sığdır düğmeleri ve altı koloni çipi de vardır. Hasat Yaylası'nın derin tahıl galerileri, Marangoz Koyağı'nın yatay tünelleri, Kızıl Tepe'nin geniş oda halkası, Gece Bahçesi'nin kompakt yelpazesi, Asker Koyağı'nın üç kollu satellit ağı ve Taş Labirenti'nin çapraz ızgarası ayrı ayrı çizilir. Yüzeyde toplayıcılar girişin çevresinde dolanır; yuvanın içinde kraliçe ve izlenen bireyler gerçek odalar arasında yürür. **Bir karıncaya dokunduğunuzda** o anki rolü, görevi, yaşı, enerjisi ve sağlığı gerçek birey bilgisinden bir inceleme kartında gelir. Gündüz/gece geçişi, yıldızlar/ateş böcekleri, gerçek yem yamaları (tohum, bal özü, av, mantar), tür renginde bölge haleleri ve detaylı eklemli karınca sprite'ları vardır. v1.1 kayıtlarındaki eski tek tip yuvalar, koloni istatistikleri silinmeden otomatik olarak yeni mimariye yükseltilir.
- **Komşuluk ağı ve barış zamanı etkileşimleri (v1.3).** Altı koloni arasında 15 ikili ilişki artık gerçek kurallarla yaşanır: giriş yakınlığı ve tür saldırganlığıyla oluşan devriye sürtünmesi **ilk temas → gerginlik → sınır sürtüşmesi → savaş → ateşkes** evrelerine dönüşür. Sınır sürtüşmeleri birkaç işçi/askerle oynanır, kayıplar gerçek sayımlardan düşer; savaşı kazanan galip, yenilenin deposundan **%6 besin yağmalar**. Savaş yorgunluğu 4–9 günlük ateşkes getirir; ateşkes sırasında sürtüşme olmaz ve gerilim daha hızlı yatışır. Canlı dünyada **“Komşuluk defteri”** her çift için evre, gerilim çubuğu, sürtüşme/savaş sayısı, yağma ve son teması gösterir; bir satıra dokununca sınır iki giriş arasındaki yayda odaklanır. Haritada seçili koloninin gergin/sürtüşmeli komşuları, tüm aktif savaşlar ve ateşkesler renkli, nabız gibi atan yaylarla görünür. Aynı özet koloni detayındaki **“Komşuluk Defteri”** kartında da yer alır; Zaman Çizelgesi yeni “İlk temas”, “Sınır sürtüşmesi” ve “Ateşkes” olaylarını, yağma bilgisini gösterir. Başlangıçta her çift aynı değildir: yakın ve saldırgan komşular gergin başlarken uzak çiftler sakindir.
- **Daha canlı hareket ve dokunarak besleme (v1.4).** Karıncalar artık dört fazlı yürüyüş döngüsüyle adım atar: üç çift bacak sırayla kalkıp uzanır, hız ritmi zaman zaman yavaşlar. Canlı dünyadaki **“Besin bırak”** düğmesiyle Tohum / Bal özü / Av seçip haritada bir noktaya dokunabilirsiniz; bıraktığınız besin motorun gerçek yem yaması olur ve koloniler onu kendi keşif/toplama kurallarıyla bulur. **Bir yuvanın üzerine basılı tutmak** o yuvanın içine 3× canlı yakın plan açar. Sessiz gecenin **çırcır böceği fonu** canlı ekrana girer (üstteki ♪ düğmesiyle açılıp kapanır). **Minik bilgiler** artık yalnızca ilginç, insan için yazılmış notları gösterir; açıkken 3 dakikada bir yeni nota geçer ve üç dakikalık zincirleme minik not bildirimleri dener. Üçüncü boyutlu yuva motoru, daha fazla koloni/1 km galaksi kümesi ve “4× zekâ” bu sürümün kapsamı dışındadır; yol haritasındadır.
- **Kesin nüfus, izlenen bireyler.** Nüfus kohort sayımlarıyla kesin tutulur. Kraliçeler her zaman gerçek bireydir; işçi sınıflarından en fazla 48 tanesi yaş, enerji, görev ve konumla “izlenen örnek” olarak gösterilir. Yüz binlerce işçiyi tek tek çizmenin pil maliyeti yoktur, ama gözlem yüzeysel değildir.
- **Açlık, hastalık, savaş, kraliçe düellosu.** Stres, protein açığı, mantar/akar salgınları, çöp yükü, adaptif asker üretimi, bölge kavgası, yetim kalma ve çöküş gerçek kurallarla modellenir.
- **Çevrimdışı bilim.** Uygulamanın içinde **2.214 çevrimdışı not** vardır: 14 özenli tür notu + GBIF Backbone Taxonomy'den 1.100 kabul edilmiş karınca türü için 2.200 kayıt. Her not kaynağını taşır; hiçbir ağ isteği yapılmaz.
- **İki dil, anında geçiş.** Bütün arayüz, olay günlüğü, bildirimler, tür sayfaları ve notlar Türkçe ve İngilizce'dir. Dil ayarlardan anında değişir; koloni bunu fark etmez.
- **Yerel ve özel.** Dünya yalnızca cihazda saklanır. Hesap, sunucu, reklam, ağ izni yoktur.

## Ekran görüntüleri

| Canlı dünya — Türkçe | Canlı dünya — English | Komşuluk Defteri — gerçek gerilim, sürtüşme ve ateşkesler |
|:--:|:--:|:--:|
| <img src="docs/screenshots/world_tr.png" width="270" alt="Türkçe canlı dünya haritası: altı koloni" /> | <img src="docs/screenshots/world_en.png" width="270" alt="İngilizce canlı dünya haritası: altı koloni" /> | <img src="docs/screenshots/world_relations_tr.png" width="270" alt="Komşuluk Defteri: koloni çiftlerinin evresi, gerilimi ve savaş/ateşkes kayıtları" /> |
| **Bahçe'den sınıra odaklanan komşuluk yayları** | **Koloni detayı: Komşuluk Defteri özeti** | **Karıncaya dokun: gerçek birey kartı** |
| <img src="docs/screenshots/world_border_tr.png" width="270" alt="Seçili koloninin komşuluk yayları ve sınır işareti" /> | <img src="docs/screenshots/detail_relations_tr.png" width="270" alt="Koloni detayında komşuluk özeti kartı" /> | <img src="docs/screenshots/world_inspect_tr.png" width="270" alt="İşçi karıncanın rol, görev, yaş, enerji ve sağlık kartı" /> |
| **Bahçe — canlı alan haritası** | **Türler — veri güveniyle** | **Zaman Çizelgesi — yeni komşuluk olaylarıyla** |
| <img src="docs/screenshots/home_tr.png" width="270" alt="Türkçe Bahçe ekranı" /> | <img src="docs/screenshots/species_tr_sheet.png" width="270" alt="Tür sayfası" /> | <img src="docs/screenshots/timeline_en.png" width="270" alt="Zaman çizelgesi" /> |

**Minik notlar:** Arada sırada gelen gerçek karınca bilgileri. Bildirim, kaynağını da taşır; başka bir şey istemez. Ayarlardaki “Örnek bir not gönder” ile hemen deneyebilirsiniz.

## Kurulum

1. [En son sürüm sayfasından](https://github.com/Edipcm-hash/formikarya/releases/latest) `formikarya-v1.4.0.apk` dosyasını indirin.
2. Android'in bilinmeyen kaynaklardan yüklemeye izin vermesini gerekirse açın; APK'yı kurun.
3. İlk açılışta bildirim izni istenir. İzin vermezseniz dünya yine çalışır; yalnızca “minik notlar” sessiz kalır.
4. Uygulamayı kapatabilirsiniz. Geri döndüğünüzde Formikarya geçen zamanı kendi kendine işlemiş olur.

**Gereksinimler:** Android 8.0 (API 26) veya üzeri. Uygulama API 36'ya (Android 16) karşı derlenmiştir. Kaynak koddan derlemek için JDK 21 ve Android SDK 36 gerekir.

## Testler

```text
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest
BUILD SUCCESSFUL

95 test, 0 başarısız, 0 atlandı (84 JVM + 11 Android instrumentasyon)
  JVM
    :core:domain      49 test   — model, tür kataloğu, takvim, fizyoloji, yuva, feromon, hastalık, savaş; altı farklı yuva + komşuluk evreleri ve ateşkes gün hesabı
    :core:simulation  24 test   — motor, kuluçka, kraliçe ölümü/çöküş, savaş, açlık, 180 gün, offline batch; komşuluk etkileşimleri + v1.4 dokunarak bırakılan besin
    :core:data         3 test   — ikili kodek (v2 komşuluk alanları), tam tur eşitliği, aynı geleceği üretme, bozuk kayıt reddi
    :app               8 test   — canlı rota planlayıcı (BFS, yüzey/yeraltı rolleri, oda hedefleri) + dünya geometrisi (giriş hizası, yüzey devriyesi, gerçek yuva sınırlarında yürüyüş, rol ölçekleri)
  Android instrumentasyon (emülatör API 36)
    :app               7 test   — Bahçe, hız kontrolleri, koloni detayı + NestViewer + Komşuluk Defteri kartı, Zaman Çizelgesi, Türler/trivia, TR↔EN, örnek not, canlı dünyayı açma/koloni değiştirme/çıkış, Komşuluk Defteri'ni açma/kapatma, yakınlaştırma düğmeleri, iki parmak pinch-zoom
    :core:data         4 test   — Room checkpoint + jurnal, gün ilerletme, bozuk snapshot kurtarma, temizleme

Android lint (app debug + app release + core:data): 0 hata.
  app: 28 uyarı; data: 8 uyarı (yalnızca bağımlılık/çoğul/ikon notu; yeni %d'li metinler için çoğul önerileri dahil)
```

Ayrıntılı QA matrisi, bulunan/düzeltilen hatalar ve release APK'sının emülatördeki offline yakalama kanıtı: [v1.4 QA](docs/qa-v1.4.0.md) · [v1.3 QA (geçmiş)](docs/qa-v1.3.0.md) · [v1.2 QA (geçmiş)](docs/qa-v1.2.0.md) · [v1.1 QA (geçmiş)](docs/qa-v1.1.0.md) · [v1.0 QA (geçmiş)](docs/qa-v1.0.md).

**Emülatörde doğrulananlar (Android 16, 1080×2340):** debug ve release APK kurulumu; Bahçe, Zaman Çizelgesi, Türler, Ayarlar, koloni detayı ve canlı dünya; altı türün farklı yuvaları, gündüz/şafak/gece, ateş böcekleri, gerçek yem yamaları, iki parmak pinch-zoom, tek parmak sürükleme, − / + / sığdır düğmeleri, koloni çipiyle odaklanma, bir karıncaya dokunup gerçek rol/görev/yaş/enerji/sağlık kartını görme; **v1.3'te Komşuluk Defteri'ni açma, koloni seçme, satırlarda evre/gerilim/son temas/sürtüşme bilgisini görme, satıra dokunup sınır yayına odaklanma; koloni detayında komşuluk kartı; başlangıçtaki gergin/sakin komşu dağılımı; offline zaman ilerledikçe ilk temas ve sınır sürtüşmesi sayaçlarının (ör. `Sürtüşme: 2`) ve evrelerin panelde güncellenmesi**; savaş yağması ve ateşkes ise deterministik simülasyon testlerinde doğrulandı; TR↔EN anında geçiş ve çıkışta sistem çubuklarının dönmesi; Room checkpoint'i; foreground service ve iki bildirim kanalı; örnek not bildirimi; `force-stop` sonrası offline yakalama (tick 591→1286, 34,798 ms duvar saati farkı).

**Henüz ölçülmeyen/eksik olanlar:** Pixel 10 Pro XL üzerinde 60 FPS render ve pil tüketimi; 8 saatlik 3600× çevrimdışı yakalama süresi; koloni detayındaki `NestViewer` pinch jestinin otomatik testi (canlı dünya pinch-zoom'u otomatik test edildi); widget ve fotoğraf modu; bilimsel kalibrasyon ve komşuluk parametrelerinin saha verisiyle ayrıntılı kalibrasyonu. Ayrıntılı risk listesi [mimari dokümanında](docs/architecture.md#10-açık-riskler).

## Mimari

```
:app          Compose · Material 3 · ViewModel · 20 Hz sürücü · Service · WorkManager · TR/EN
   │
:core:data    Room · SimulationRepository · SimulationStateCodec (GZIP'li, sürümlü ikili)
   │
:core:simulation   SplitMix64 · SimulationEngine · WorldInitializer · OfflineCatchUp · Fingerprint
   │
:core:domain  Saf Kotlin: türler, takvim, çevre, fizyoloji, yuva, feromon, hastalık, savaş
```

- **Zaman:** motor tick'i 180 sim saniyesi (3 sim dakikası); günde 480 tick. 3600× hızda 1 gerçek saniye = 1 sim saati = 20 tick. Kalıcı artık `carrySimSeconds` içinde taşınır.
- **Determinizm:** tek rastgelelik kaynağı SplitMix64; motor duvar saati okumaz. Aynı tohum + aynı tick sayısı = aynı SHA-256 parmak izi. `WorldInitializer` her koloninin yaşam ömrü/hedef nüfus/gelişim gününü tür aralıklarından tohumlu RNG ile çeker.
- **Kalıcılık:** Room'da `simulation_snapshot` (sıkıştırılmış tam durum), `event_journal` (yalnızca yeni olaylar) ve `history_journal` (günlük nüfus satırları) vardır. Tick başına yazma yoktur; tam checkpoint 20 saniyede bir veya ≥480 tick'te bir, tek transaction ile yazılır. Açılışta `now - savedAtEpochMs` farkı `BatchCatchUp` ile işlenir. Bu bir **checkpoint + jurnal** modelidir; tam normalize delta şeması v1.0'da yoktur.
- **Arka plan:** `SimulationService` sürekli düşük öncelikli bildirimle süreci ayakta tutar (`specialUse` foreground service). `CheckpointWorker` 15 dakikada bir güvenlik ağı checkpoint'i alır; `TriviaWorker` 4 saatte bir (en az 3 saat arayla) izin/tercih varsa bir not gönderir.
- **Ayrıntılar:** [Mimari](docs/architecture.md) · [Veri modeli](docs/data-model.md) · [Tick algoritması](docs/tick-algorithm.md) · [Tür parametreleri](docs/species-parameters.md).

### Kaynak koddan derleme

```powershell
# Formikarya klasöründe
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot'
.\gradlew.bat test :core:data:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk

# İmzalı sürüm (keystore yolu ve parolaları ortam değişkenleriyle):
# FORMIKARYA_KEYSTORE, FORMIKARYA_KEYSTORE_PASSWORD, FORMIKARYA_KEY_ALIAS, FORMIKARYA_KEY_PASSWORD
.\gradlew.bat :app:assembleRelease
```

## Altı gerçek tür

| Tür | Diyet | İşçi ömrü (gün) | Kraliçe (yıl) | Yumurta→işçi (gün) | Olgun koloni | Asker? |
|:--|:--|:--|:--|:--|:--|:--|
| *Messor barbarus* | Tohumcu | 180–365 | 15–20 | 42–70 | 8.000–23.000 | Evet (major) |
| *Camponotus ligniperda* | Bal özü + av | 365–1.460 | 10–15 | 95–112 | 1.000–6.000 | Evet (major) |
| *Formica rufa* | Bal özü + av | 365–1.825 | 20–25 | 42–56 | 100.000–400.000 | Hayır |
| *Lasius niger* | Bal özü + av | 365–1.095 | 15–30 | 28–42 | 4.000–40.000 | Hayır |
| *Pheidole pallidula* | Her şey yiyen | 120–365 | 8–12 | 28–35 | 600–6.000 | Evet (major) |
| *Tetramorium caespitum* | Her şey yiyen | 180–365 | 10–15 | 49–56 | 3.000–31.000 | Hayır |

Yuva derinliği, sıcaklık, nem, saldırganlık, toplayıcılık stratejisi, diapause, uçuş ayları, kraliçe başına yumurta sayısı ve tüm kaynak URL'leri [tür dokümanında](docs/species-parameters.md). Her hücre `[D]` doğrudan/ikincil kaynak, `[T]` türetilmiş, `[M]` model varsayımı diye işaretlidir.

> **Önemli:** Şartnamedeki “işçi ömrü 30–180 gün” ve “kraliçe günde ~1000–2000 yumurta” genellemeleri bu türlerin çoğuna uymaz. *Formica rufa* işçileri 5 yıla kadar yaşayabilir; günlük 1000+ yumurta yalnızca büyük/çok kraliçeli kolonilerin toplamı olabilir. Tür biyolojisini kırpmamak için literatür aralıkları korundu. Ayrıca yuva derinliği, nem, sıcaklık ve saldırganlık gibi bazı alanlar ölçüm değil çalışma aralığı/model çıkarımıdır.

## Bilim, kaynaklar ve lisans

- **Uygulama kodu ve simülasyon:** MIT lisansı — [LICENSE](LICENSE).
- **Tür parametreleri:** AntScout, AntWiki, Wikipedia ve Bruder & Gupta (1972) gibi kaynaklardan derlenen aralıklar. Bağlantılar ve güven işaretleri [docs/species-parameters.md](docs/species-parameters.md) içinde.
- **Çevrimdışı notlar:** 14 özenli not (tür kaynakları) + 1.100 kabul edilmiş GBIF türü için 2.200 taksonomi/authorship kaydı. Veri: [GBIF Backbone Taxonomy](https://www.gbif.org/dataset/d7dddbf4-2cf0-4f39-9b2a-bb099caae36c), **CC BY 4.0**. Üretici betik: [tools/build_trivia.py](tools/build_trivia.py). Kayıtların kaynağı her notta yazılıdır; uygulama internete bağlanmaz.
- **“%90 gerçekçilik” bir hedeftir, doğrulanmış iddia değildir.** Model varsayımları, ekolojik kalibrasyon ve saha doğrulaması hâlâ gereklidir.

## Bilinen sınırlar

- Besin bolluğu ve büyüme geri bildirimleri model varsayımlarıyla ayarlıdır; uzun koşularda taşma/çöküş dönemleri görülebilir. Bu bir ekosistem tahmini değil, gözlem simülasyonudur.
- Kraliçe düellosu nadir bir “yuva baskını” soyutlamasıdır; gerçek karıncalarda günlük bir olay değildir.
- **Komşuluk modeli stilize bir gözlem soyutlamasıdır:** giriş yakınlığı, tür saldırganlığı, sınır sürtüşmesi, savaş yağması ve ateşkes süreleri elle kalibre edilmiş oyun kurallarıdır; her tür için deneysel saha ölçümü değildir. Sınır sürtüşmeleri gerçek sayımları azaltır; kraliçe düellosu yalnızca büyük savaşlarda nadir görülür.
- v1.3 kalıcılığı checkpoint + jurnaldir; tam delta tabloları yoktur. Kodek sürümü 2'dir; v1.2 kayıtları yeni komşuluk alanları varsayılanlarla okunur. 8 saatlik 3600× çevrimdışı süre 576.000 tick'tir; cihaz süresi ölçülmemiştir.
- Foreground service arka planda 20 Hz döngüyü sürdürür; Android'in Doze/pil politikaları gerçek cihazda ayrıca test edilmelidir.
- Canlı dünyada karıncaların yürüyüşü **render katmanına ait görsel rotalardır**; motorun sayısal birey durumunu değiştirmezler. Rotalar gerçek yuva hücrelerinden BFS ile üretilir, roller/görevler hedef odaları belirler. Bir karıncaya dokununca çıkan rol, görev, yaş, enerji ve sağlık ise doğrudan gerçek bireyden okunur.
- Widget ve fotoğraf modu v1.3 kapsamında değildir.
- `[T]`/`[M]` işaretli düşük güvenli tür alanları saha/ölçüm verisiyle güncellenmelidir.

## Proje yapısı

```text
Formicarium/
├── app/                       Android uygulaması (Compose, MainActivity, Service, WorkManager, res/TR-EN)
│   └── src/main/assets/trivia.tsv     2.214 çevrimdışı not
├── core/
│   ├── domain/                Saf Kotlin model + kurallar
│   ├── simulation/            Motor, RNG, batch catch-up, dünyayı kurucu
│   └── data/                  Room + repository + ikili kodek
├── docs/                      Mimari, veri modeli, tick, türler, ekran görüntüleri, medya
├── tools/                     build_trivia.py · make_visuals.py
├── gradlew / gradlew.bat
└── README.md · README.en.md · LICENSE
```

---

**Formikarya** — *izle, karışma.* · [English](README.en.md)
