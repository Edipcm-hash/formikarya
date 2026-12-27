# Formikarya 2.0 — Kapsam sözleşmesi

> 27 Aralık 2026 · Baz: v1.4.0 (`0c49406`) · Karar belgesi  
> Bu belge, iki tarafın fikirlerini tek bir 2.0 kapsamına bağlar. Kaynak etiketleri:  
> **[SEN]** kullanıcının doğrudan isteği veya gönderdiği prompt · **[BEN]** benim önerdiğim plan/denetim · **[ORTAK]** ikimizde de geçen fikir · **[2.1]** bilinçli olarak sonraya bırakıldı.

## 1. Kararın özeti

2.0, **v1.4'ün altı kolonili dioramasından 1 km²'lik yaşayan bir saha uygulamasına** geçiştir. İkimizin fikirlerinden en güçlü olanlar üç eksende birleşiyor:

1. **Yaşayan zemin + zekâ:** 24 koloni, 1 km², katmanlı motor, algı→bellek→niyet→koalisyon.
2. **İnsanın içine gireceği anlatı:** yeni Saha/Atlas/Defter arayüzü, sinematik yönetmen, 3B Nest Lens, katmanlı ses.
3. **Sarsılmayan temel:** immutable snapshot, komut kuyruğu, veri kaybetmeyen sürüm 3 kalıcılık, ölçüm ve test.

**Uygulama sırası:** önce temel (görünmeyen sprint), sonra ekosistem mekanikleri, sonra büyük dünya motoru, sonra arayüz, sonra sinematik/3B. Kullanıcıya ilk görünen somut yeni özellik, **senin önerdiğin ekosistem mekanikleri** (tek hava modeli, diapause, yağmur sonrası nuptial flight, yaprak biti, veraset, yem bozulması) olacak.

## 2. Senden aldığım fikirler

### 2.1 Doğrudan isteklerinden

| Fikir | Kaynak | 2.0'daki karşılığı |
|:--|:--:|:--|
| Karıncaları ve hareketlerini daha doğal/gerçekçi yapma | **SEN** | Motor görevine bağlı yürüyüş, taşıma, bakım, kazı, devriye davranışları; mevcut 4 fazlı gait'in ötesine geçen zaman tabanlı ve göreve duyarlı hareket |
| Minik bilgiler yalnızca ilginç olsun, 3 dakikada bir yeni gelsin | **SEN** | 120–150 kaynaklı not; uygulama içi kart 180 sn'de ilerler; bildirim ritmi kullanıcı seçimli ve WorkManager sınırına dürüst |
| Kolonileri artır, 1 km alanda galaksi kümesi gibi olsun | **SEN** | 1 km² arazi, 24 koloni (6 tür × 4), 4–6 mahalle, takımyıldızı görünümü, LOD |
| Etkileşim zekâsını 4 katına çıkar | **SEN** | Sayısal “4×” iddiası yerine **Dört Katmanlı Karar Modeli**: algı → bellek → niyet → koalisyon; “neden?” açıklaması |
| Sessizliği anlatan çırcır böceği sesi | **SEN** | Katmanlı gece yatağı: çırcır böceği + uzak rüzgâr/yaprak/gündüz kuşu/yağmur; kapalı başlayabilen ses düğmesi |
| Dokunarak besin bırakma | **SEN** | Besin 2.0: tohum/bal özü/av, miktar, günlük sınır, “Saf gözlem” modu, görünür toplayıcı yanıtı; v1.4 özelliği korunur |
| İzlemek film tadında olsun | **SEN** | Yönetmen modu, gerçek olaylardan bölümler, sade HUD, sinematik kamera, altyazı, katmanlı ses |
| Yuvalar 3 boyutlu ve çok gerçekçi olsun | **SEN** | **Nest Lens:** Filament tabanlı gerçek 3B yuva kesiti; tüm araziyi 3B'ye çevirmek yerine yuva odaklı hibrit renderer |
| Elle serbest dolaşma | **SEN** | Pan/zoom korunur; Gez/İzle/Besin/İlişki araç rayı; nest kamerası ve Lens jestleri ayrı |
| Bir yuvaya basılı tutunca içini canlı ön izleme | **SEN** | Uzun bas → aynı yuvanın tam ekran 3B **Nest Lens**'i; yakınlık ve birey odaklama; v1.4 canlı yakın planı temel |
| Detaylı araştırma, aklına gelenleri ekle | **SEN** | Kaynak/güven etiketli içerik; Faz 0 araştırma ajandası; aşağıdaki ek fikirler |

### 2.2 Gönderdiğin “v2.0 promptu”ndan

Bunların tamamını **kavram olarak** aldım; bir kısmını düzelterek uygulayacağım.

| Fikir | Karar / düzeltme |
|:--|:--|
| Tek hava alt sistemi: CLEAR/RAIN/DROUGHT/HEATWAVE, nem, sıcaklık, geçişler | **Alındı, düzeltildi.** Projede zaten hava modeli var; ikincisi eklenmez, tek modelde birleştirilir. Mevcut CLOUDY/COLD_SNAP/SNOW korunur. Mevsimsel ağırlıklar ve çarpanlar kalibre edilir |
| Hava için ayrı RNG alt akışı | **Alındı.** `worldSeed` + tick + amaçla türetilmiş, ana simülasyon RNG'sini kaydırmayan akış |
| Diapause (kış uykusu) ve enerji tasarrufu | **Alındı, düzeltildi.** Histerezis, sıcaklık alanı, savaşın ateşkese geçişi (`activeWar=false` + `truceUntilTick`) tanımlanır |
| Yağmur sonrası nuptial flight, alate bütçesi | **Alındı, düzeltildi.** Mevcut ayın 1'i kuralı ikinci tetikleyici olmaz; yerine geçer. Alate nüfus muhasebesi netleşir |
| Kraliçe veraseti, 3–7 gün yetimlik | **Alındı, düzeltildi.** Mevcut `orphanedTick`/`ORPHAN_DECLINE` ile birleştirilir; tür eşiği sayısallaştırılır |
| Yalnız Lasius/Formica'da yaprak biti çiftliği | **Alındı, düzeltildi.** Dünya seviyesinde düğüm, `Long` sahiplik, sayısal emek; tüm işçi ID listesi tutulmaz |
| Yem bozulması | **Alındı, düzeltildi.** Yaşam süresi, sahiplik, göç politikası, “çöp” kategorisi netleşir |
| Codec v3, v1/v2 okuma | **Alındı.** Gerçek v1/v2 fixture'ları, göç testleri, geri dönüşü olmayan varsayılanlardan kaçınma |
| Catch-up ilerleme yüzdesi + “yokluğunuzda” özeti | **Alındı, düzeltildi.** `partialState` UI'a verilmez; `state.copy` snapshot sanılmaz; immutable frame/özet |
| Pil tasarrufu modu | **Alındı, düzeltildi.** Yalnız `stopSelf` yetmez; controller yaşam çevrimi yeniden yazılır; 5 dk periyodik WorkManager yoktur |
| Takip kamerası | **Alındı.** Zaman tabanlı yumuşatma; kullanıcı sürükleyince bırakma; yüzey/yeraltı geçişi |
| “Yokluğunuzda neler oldu?” kartı | **Alındı**; planımdaki “Sen yokken mektubu” ile birleştirildi |
| Fotoğraf modu (HUD gizleme) | **Alındı.** Durum makinesi ile besin/ant seçimi ve sinematikle çakışması giderilir |
| Zaman çizelgesi EventCategory filtreleri | **Alındı.** Kategori `EventType`'tan türetilir; eski kayıtlar `OTHER`a atılmaz |
| Elle serbest PNG dışa aktarma | **[2.1]** Doğru izinler/offscreen render ile sürüm sonrası cila; temel fotoğraf modu 2.0'da |
| Jetpack Glance widget 2×2 / 4×2 | **[2.1]** Receiver/config/güncelleme gecikmesiyle bağımsız dilim; 2.0 çekirdeğini bekletmez |
| 3600× uzun gözlemde 5 dk checkpoint | **[2.1]** Zincirleme one-time iş/foreground zamanlayıcı ile ayrı dilim; periyodik WorkManager 5 dk desteklemez |
| CinematicDirector, otomatik sahneler, savaş odası paneli, altyazı, belgesel zaman şeridi, hands-free | **Alındı.** Planımdaki “Yönetmen sütunu” ile birleştirilir. 24 kolonide panel yalnız mahalle/aktif çiftler; “geri sarma” değil “olaya git”; kare hızından bağımsız yumuşatma |
| Feromon ısı haritası | **Alındı, düzeltildi.** Gerçek pheromone grid'i 60×40'tan türetilir; 200×120 yanılgısı kullanılmaz |
| Katmanlı ortam sesi (yağmur, gündüz kuşu, yuvanın içi) | **Alındı.** v1.4 çırcır fonu temel; varlık/lisans/yaşam döngüsü/audio focus tanımlı |
| Reduced-motion + renk körü paleti | **Alındı.** Yalnız feromon değil tüm hareket/kamera/altyazı/evre renkleri için; biçim + renk birlikte |

## 3. Benden gelen fikirler (senin talebinden bağımsız/kendim eklediğim)

| Fikir | Neden 2.0'da |
|:--|:--|
| **“Saha ana ekrandır” yeni bilgi mimarisi:** Saha / Atlas / Defter + bağlamsal Ayarlar; ayrı “Home” ekranının kaldırılması; alt inceleme yaprağı, araç rayı | Mevcut dört sekme + modal canlı dünya dağınık; 2.0'da dünyayı merkeze alan yeni kabuk gerek |
| **Dual-surface tasarım dili:** Gece Toprağı & Saha Defteri; token'lar, tipografi, 59 gömülü rengin kaldırılması, yeni bileşen kütüphanesi, tablet/yatay | Görsel kimliği gerçek bir ürüne dönüştürmek; erişilebilirlik ve bakım |
| **Immutable `WorldFrame` + komut kuyruğu** | UI'ın mutable dünyayı okuması riski; 60 Hz animasyon ve simülasyonu ayırmak; test/tekrar oynatma zemini |
| **v3 parçalı kalıcılık + veri kaybetmeyen göç + yedek** | Mevcut tek blob ve `fallbackToDestructiveMigration` kabul edilemez; 2.0'ın en kritik riski |
| **Üç katmanlı LOD motoru** (Focus / Near / Far + arazi), 24 koloni | 24 koloniyi tek çekirdekte tam birey ayrıntısıyla koşturmak bilinen bir çöküş; LOD olmadan 1 km² vaadi tutulamaz |
| **24 koloni = 6 tür × 4; 4–6 mahalle** önerisi | Sen “artır/galaksi kümesi” dedin; sayıyı ben öneriyorum, 32 üst sınır ileride |
| **Dört Karar Katmanı adlandırması ve “neden?” açıklaması** | “4× zekâ”yı ölçülebilir kılan çerçeve; koalisyonu 2.0'a taşır |
| **Alt akış RNG + sürümlenmiş fingerprint** | Yeni mekanikler ana akışı kaydırmasın; farklı build’lerin golden sonuçları ayrılsın |
| **120–150 kaynaklı not hedefi ve kaynak/güven etiketi** | “Sadece ilginç” ilkesini ölçülebilir hale getirir; 3 dk ritminin tekrara girmesini geciktirir |
| **Besin bırakmaya günlük sınır + “Saf gözlem” seçeneği** | Sunduğun yiyecek verme özelliğinin ekosistemi ve gözlem felsefesini bozmaması; kullanıcıya seçim |
| **Shadow-Mod ayrımı: gerçek motor durumu / render süsü** | 3B ve sinematik görsel cümbüşün simülasyonu yalan söylememesi; yönetmen kararı simülasyona yazılmaz |
| **CI, Macrobenchmark, baseline profile, R8, test piramidi** | Mevcut gerçek cihaz ölçümü/otomasyon yok; 2.0'da bunlar özellik kadar önemli |
| **v1.5 temel sürümü → 2.0 alfa/beta/RC** | Büyük patlamadan kaçınmak; her fazın ayrı yayınlanabilir olması |
| **“Sen yokken mektubu”** | Senin promptundaki “Yokluğunuzda neler oldu?” ile aynı yere çıktı; ortak fikir sayılır, özgün çerçeve benden |
| **Kapsam dışı:** mağaza, puan, sosyal, hesap, bulut, ek tür | 2.0'ın sakin gözlem felsefesini korumak |

## 4. Bilinçli olarak almadığım / değiştirdiğim prompt maddeleri

1. **İkinci hava modeli ve ikinci `WeatherCondition`** — mevcut `EnvironmentState`/`Weather` ile birleştirilmeden alınmayacak.
2. **`state.copy()` ile snapshot, `partialState: WorldState`** — güvenli değil; immutable frame/özet ile değiştirildi.
3. **“Tüm çiftler” için savaş odası kartları** — 24 kolonide 276 çift; yalnız seçili mahalle ve aktif çiftler filtrelenir, mevcut ilişki bileşenleri yeniden kullanılır.
4. **“Belgesel zaman çizelgesinde geri sarma”** — kayıt olmadan gerçek replay yok; belge yalnız “o olaya kamera git” der. Gerçek kısa klip kaydı 2.1 araştırması.
5. **Arka planda kesin 3 dakikalık bildirim / 5 dakikalık periyodik WorkManager** — platform sınırı; uygulama içi 3 dk + seçilebilir bildirim. Uzun gözlem checkpoint hızı 2.1'de zincirleme iş ile.
6. **Sayısal “4× zekâ” iddiası** — ölçülemediği için kullanılmaz; Dört Katmanlı Karar Modeli.
7. **Tüm ormanı 3B yapmak / fotoğraf modunda “herhangi bir yere dokun”un besin bırakmayla çakışması** — hibrit render (Saha 2B Canvas, Nest Lens 3B); interaction state machine.
8. **`EventCategory`ı eski kayıtlara `OTHER` yazmak** — türden türetme; kalıcıysa doğru Room göçü.

## 5. Sürüm kapsamı

### Formikarya 2.0 içinde

- 1 km², 24 koloni, 4–6 mahalle takımyıldızı ve LOD motoru
- Dört Katmanlı Karar Modeli (algı, bellek, niyet, koalisyon) + “neden?” görünürlüğü
- Doğal, göreve bağlı hareket
- Yanlışlar düzeltilmiş ekosistem paketi: tek hava modeli, diapause, nuptial flight, aphid farm, kraliçe veraseti, yem bozulması
- Yeni arayüz: Saha / Atlas / Defter, tasarım sistemi, tablet/yatay, erişilebilirlik
- Gerçek 3B Nest Lens (Filament; altı tür; düşük cihazlarda 2B güvenli mod)
- Besin 2.0, 120–150 kaynaklı not, 3 dk kart ritmi
- Takip kamerası, “sen yokken” özeti, fotoğraf modu, kategori filtreleri, tek hava/ses/toprak özellikleri
- Sinematik yönetmen, ilişki paneli, altyazı, belgesel olay şeridi, hands-free otomatik belgesel
- Feromon ısı haritası (gerçek 60×40 tabanından) ve katmanlı adaptif ses
- Pil tasarrufu modu (doğru controller yaşam çevrimiyle)
- v3 codec, göç, immutable snapshot, CI, performans ölçümü

### Formikarya 2.1'e bırakılanlar

- Glance widget'ları (2×2 / 4×2) ve widget'tan koloni seçimi
- Fotoğraf/postakart PNG dışa aktarma (fotoğraf modu 2.0'da)
- 3600× uzun gözlemde 5 dk checkpoint hızı / akıllı pil profili
- Gerçek kısa klip kaydı ve dışa aktarma
- Klavye kısayolları, ek türler, widget yatay varyantı

## 6. İlk ne yapacağım

### İlk sprint — “Saha Temeli” (görünür yeni özellik yok; bilinçli)

1. v1.4.0'ü altın taban olarak sabitle; mevcut 95 testi ve lint'i yeşil referans al.
2. `WorldFrame` + `WorldCommand` kuyruğunu kur; `SimulationController`'ı UI'a mutable dünya vermeyecek şekilde değiştir; mevcut ekranları frame'e taşı (önce davranış aynı kalır).
3. Room'un yıkıcı göç ayarını kaldır; şema v3'ün göç iskeletini, gerçek v1.2–v1.4 snapshot fixture'larını ve göç testlerini ekle.
4. CI + Macrobenchmark iskeletini ve `gradle/libs.versions.toml` temelini ekle; ölçüm tabanını al.
5. Yeni modül/tasarım token'ı temelini at: `:designsystem`, `:core:snapshot`; `LiveObserverScreen`i parçalamaya başla (davranış regresyonu olmadan).

### Sonraki 2–3 sprint — senin fikirlerinin ilk görünür hâli

1. **Tek hava modeli + ayrı RNG**, diapause, yağmur sonrası nuptial flight, aphid farm, veraset, yem bozulması.
2. Codec v3 + v1/v2 okuma, catch-up ilerleme + “sen yokken” özeti, pil tasarrufu yaşam döngüsü.
3. Bunlar bittiğinde ilk kez “v1.5 Ekosistem” ara sürümü alınabilir; 2.0 çekirdeği (24 koloni/LOD/yeni arayüz/3B) bunun üstüne inşa edilir.

### Neden önce görünmeyen iş?

Çünkü 24 koloni, 3B, sinematik yönetmen ve boot sırasında catch-up, bugünkü mutable dünya ve yıkıcı veritabanı üzerine eklenirse her yeni özellik önceki veriyi ve performansı bozar. İlk sprint kullanıcıya yeni düğme göstermez; sonraki sürümlerin hızlı ve güvenli çıkmasını sağlar.

## 7. Başarı sözü

2.0, senin fikirlerin olmadan düşünülemez: **24 koloni/1 km², doğal hareket, 3B Nest Lens, ekosistem mekanikleri, sinematik yönetmen, takip kamerası, besin 2.0, katmanlı ses ve ısı haritası senin talebin.** Benim kattıklarım ise bunların sürdürülebilir, deterministik, erişilebilir ve ölçülebilir olmasını sağlayan mimari ve arayüz disiplini.

**Kısa hüküm:** Sen ürünün hayalini ve mekaniklerini verdin; ben hangi mekaniklerin gerçekten çalışacağını, hangi sırayla ve hangi temel üzerinde yapılacağını seçiyorum. İlk kod adımı **WorldFrame + güvenli kalıcılık**; ilk görünen adım **senin ekosistem mekaniklerin** olacak.
