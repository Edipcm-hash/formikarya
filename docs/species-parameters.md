# Formikarya (Formicarium) — Tür parametreleri ve kaynaklar

## 1. Seçilen koloniler

İzin verilen gerçek tür listesinden altı tür seçildi. Hepsi gerçek binomial addır; uydurma tür veya takma koloni adı yoktur. Aynı türden birden fazla koloni yoktur.

| # | Latince ad | TR halk adı | EN halk adı | Ekolojik rol |
|:--|:--|:--|:--|:--|
| 1 | *Messor barbarus* | Hasatçı karınca | Barbary harvester ant | Tohum toplayıcı, büyük başlı major işçiler |
| 2 | *Camponotus ligniperda* | Kahverengi-siyah marangoz karınca | Brown-black carpenter ant | Ağaç/oyuk yuvalı, iri, soliter toplayıcı |
| 3 | *Formica rufa* | Kızıl orman karıncası | Red wood ant | Bölgeci, grup akıncısı, asit püskürtücü |
| 4 | *Lasius niger* | Siyah bahçe karıncası | Black garden ant | Bal özü çiftçisi, iz takipçisi |
| 5 | *Pheidole pallidula* | Soluk iri başlı karınca | Pallid big-headed ant | İki biçimli işçi sınıfı, kitle toplayıcı |
| 6 | *Tetramorium caespitum* | Kaldırım karıncası | Pavement ant | Her şey yiyen, bölgeci, hızlı kolonileşen |

**Güven işaretleri:** `[D]` doğrudan/ikincil literatür derlemesinde açıkça raporlanmış; `[T]` tür içi veya cins içi çıkarım (düşük–orta güven); `[M]` model varsayımı/politikası (ölçüm değildir).

Değerler aralıktır. `WorldInitializer` her koloni için aralık içinden tohumlu RNG ile bir değer örnekler; simülasyon tek bir sabit kullanmaz.

## 2. Zorunlu alanlar — yaşam öyküsü ve üreme

| Tür | İşçi ömrü (gün) | Asker/major ömrü (gün) | Kraliçe ömrü (yıl) | Yumurtadan işçiye (gün; referans °C) | Olgun koloni büyüklüğü | Diyet | Asker/major? |
|:--|:--|:--|:--|:--|:--|:--|:--|
| *Messor barbarus* | 180–365 [T] | 180–330 [T] | 15–20 [D] | 42–70 (24–26 °C) [D] | 8.000–23.000 [D] | Granivore [D] | Evet (major) [D] |
| *Camponotus ligniperda* | 365–1.460 [T] | 365–1.095 [T] | 10–15 [D] | 95–112 (21–24 °C) [D] | 1.000–6.000 [T] | Honeydew + av [D] | Evet (major) [D] |
| *Formica rufa* | 365–1.825 [D] | — | 20–25 [D] | 42–56 (25–27 °C) [D] | 100.000–400.000 [D] | Honeydew + av [D] | Hayır [D] |
| *Lasius niger* | 365–1.095 [D] | — | 15–30 [D] | 28–42 (23–25 °C) [D] | 4.000–40.000 [D] | Honeydew + av [D] | Hayır [D] |
| *Pheidole pallidula* | 120–365 [D] | 150–240 [T] | 8–12 [T] | 28–35 (25–27 °C) [D] | 600–6.000 [D] | Omnivore [D] | Evet (ayrık major) [D] |
| *Tetramorium caespitum* | 180–365 [T] | — | 10–15 [D] | 49–56 (22–25 °C) [D] | 3.000–31.000 [D] | Omnivore [D] | Hayır [D] |

### 2.1 Tür bazlı ek üreme parametreleri

| Tür | Nuptial flight ayları | Kraliçe başına yumurta/gün (olgun) | Aynı yuvada kraliçe aralığı | Başlangıç kraliçesi (model) | Gelişim evresi payları (yumurta/larva/pupa) |
|:--|:--|:--|:--|:--|:--|
| *M. barbarus* | Eylül–Aralık (9–12) [D] | 300–1.000 [T] | 1 [D] | 1 | 0,25 / 0,40 / 0,35 [T] |
| *C. ligniperda* | Mayıs–Temmuz (5–7) [D] | 30–120 [T] | 1 [D] | 1 | 0,27 / 0,27 / 0,46 [D] |
| *F. rufa* | Nisan–Haziran (4–6) [D] | 100–300 / kraliçe [D] | 1–100 [D] | 2 | 0,25 / 0,40 / 0,35 [T] |
| *L. niger* | Haziran–Ağustos (6–8) [D] | 50–500 [T] | 1 [D] | 1 | 0,25 / 0,40 / 0,35 [T] |
| *P. pallidula* | Mayıs–Temmuz (5–7) [D] | 100–500 [T] | 1–4 [D] | 1 | 0,28 / 0,37 / 0,35 [D] |
| *T. caespitum* | Haziran–Temmuz (6–7) [D] | 20–200 [T] | 1 [D] | 1 | 0,39 / 0,22 / 0,39 [D] |

* *Formica rufa* kolonileri çoğunlukla çok kraliçelidir; başlangıçta 2 kraliçe ile temsil edilir. Diğerlerinde 1 kraliçe başlar. `Pheidole pallidula` fakültatif çok kraliçeli olabilir; model aralığı 1–4'tür, başlangıç 1'dir.
* *Camponotus* için 4 hafta yumurta + 4 hafta larva + 6–8 hafta koza; *Pheidole* için 7–10 / 10–12 / 8–13 gün; *Tetramorium* için 21 / 12 / 21 gün kaynaklı evre paylarıdır. Diğerlerinde evre payı, toplam gelişim süresinin literatürdeki tipik ant oranlarına bölünmesidir ve `[T]` işaretlidir.

## 3. Zorunlu alanlar — çevre, yuva ve davranış

| Tür | Yuva derinliği (cm) | Sıcaklık aralığı (°C) | Nem aralığı (%) | Saldırganlık (1–10) | Toplayıcılık stratejisi | Diapause | İşçi boyu (mm) | Kraliçe boyu (mm) |
|:--|:--|:--|:--|:--|:--|:--|:--|:--|
| *M. barbarus* | 100–500 [T] | 18–35 [T] | 40–70 [M] | 6 [M] | Trail [D] | Evet [D] | 2–15 [D] | 11–15 [D] |
| *C. ligniperda* | 20–120 [M] | 16–28 [T] | 45–70 [M] | 4 [M] | Solo [D] | Evet [D] | 6–15 [D] | 16–18 [D] |
| *F. rufa* | 30–150 [M] | 12–30 [T] | 55–80 [M] | 9 [M] | Group raid [D] | Evet [D] | 4,5–9 [D] | 9–12 [D] |
| *L. niger* | 15–60 [M] | 15–30 [T] | 55–80 [M] | 7 [M] | Trail [D] | Evet [D] | 2–5 [D] | 6,6–10 [D] |
| *P. pallidula* | 5–50 [M] | 18–32 [T] | 40–70 [M] | 8 [M] | Trail [D] | Evet [D] | 1,2–4,9 [D] | 7–8 [D] |
| *T. caespitum* | 10–40 [M] | 15–30 [T] | 50–75 [M] | 7 [M] | Trail [D] | Evet [D] | 2–4,5 [D] | 5,5–8 [D] |

**Yuva derinliği:** *Messor barbarus* için “5 m'ye kadar” kaynağı vardır; aralığın alt sınırı model içindir. Diğer türlerde toprak/oyuk yuva tarifleri nitelikseldir; sayısal aralıklar türün yuva tipi ve benzer türlerden çıkarılmıştır. Bu nedenle `[T]`/`[M]` işaretlidir ve saha ölçümüyle değiştirilmelidir.

**Sıcaklık aralığı:** türün yayılış ve bakım kaynaklarındaki aktif sıcaklık tariflerinden türetilmiş çalışma aralığıdır; laboratuvar termal performans eğrisi değildir. Modelde bu aralığın dışına çıkıldığında aktivite ve gelişim düşer.

**Nem aralığı:** yuva odalarının göreli nemi için kullanılan model aralığıdır. Kaynaklarda türler için “kuru yuva, bir nemli köşe” gibi niteliksel bilgiler vardır; sayısal aralıklar ölçülmüş değildir. `[M]` olarak işaretlenmiştir ve yüksek nemde mantar riski için bir eşik olarak kullanılır.

**Saldırganlık (1–10):** literatürdeki “bölgeci / saldırgan / ürkek / kitle halinde saldırır” tariflerinin niteliksel sentezidir. Ölçülmüş bir davranış indeksi değildir; savaş olasılığı ve asker üretim hedefini etkiler.

**Diapause:** altı türün de soğuk mevsim dinlenmesi vardır; model kışın üreme hızını ~0.10–0.15'e, metabolik tüketimi ~0.08–0.17'ye indirir. Bu tek bir sabit değildir; günlük sıcaklık ve mevsime bağlıdır.

### 3.1 Depolama politikası (model)

`SpeciesProfile.storageDays`: Messor 30, Formica 10, Camponotus 16, Lasius 14, Pheidole 16, Tetramorium 16 gün. Depo kapasitesi = (günlük enerji + kuluçka talebi) × bu gün sayısı. Bu bir tür ölçümü değil, ambar büyüklüğü için politikadır.

## 4. Kullanıcı şartnamesindeki bazı kurallar ve literatür çelişkisi

Şartnamede “işçi ömrü 30–180 gün (tür bazlı), asker daha kısa” ve “kraliçe günde ~1000–2000 yumurta” geçiyor. Gerçek tür verileri bunlarla her tür için uyuşmaz:

* *Formica rufa* işçileri 5 yıla kadar, *Lasius niger* işçileri 1–3 yıl, *Camponotus ligniperda* işçileri birkaç yıl yaşayabilir. Bunları 180 güne kırpmak tür biyolojisini yanlış yapardı; **literatür değerleri korundu** ve `[D]/[T]` işaretlendi.
* Günlük 1000–2000 yumurta tüm türler için doğru değildir. Kaynağımız *Formica rufa* için tek kraliçede günde 300'e kadar, *Messor barbarus* için popüler/kayıt raporlarında ~1000'e kadar bildirir. Küçük türlerin olgun kraliçeleri çok daha az yumurtlar. Bu nedenle tablo **kraliçe başına tür aralıkları** kullanır; 1000–2000 yalnızca en büyük/çok kraliçeli kolonilerin toplamı için üst sınır olabilir.
* `Pheidole` gibi türlerde ilk “nanitic” işçiler ~1 ay, sonraki normal işçiler “birçok ay” yaşar; model tek bir işçi yaşam aralığı kullanır (120–365 gün) ve bu bir yaklaşımdır.

## 5. Kaynaklar

| Anahtar | Kaynak | Kullanıldığı başlıca alanlar |
|:--|:--|:--|
| S1 | AntScout — *Messor barbarus*: https://antscout.com/species/messor-barbarus | Kraliçe ömrü, işçi ömrü, gelişim 6–10 hafta, yuva derinliği 5 m, kraliçe >11 mm, işçi 2–15 mm, uçuş Eyl–Ara, kuraklık/besin |
| S2 | Wikipedia — *Messor barbarus*: https://en.wikipedia.org/wiki/Messor_barbarus | Tohum ağırlıklı diyet, toplu toplayıcılık, yuva yapısı |
| S3 | AntScout — *Camponotus ligniperda*: https://antscout.com/species/camponotus-ligniperda | Gelişim 13–16 hafta, kraliçe 16–18 mm, işçi 6–15 mm, kraliçe 10–15 yıl, uçuş May–Tem, kış dinlenmesi |
| S4 | AntScout — *Formica rufa*: https://antscout.com/species/formica-rufa | Kraliçe >20 yıl, işçi 5 yıla kadar, kraliçe başına 300 yumurta/gün, uçuş Nis–Haz, sıcaklık, asit savunması, grup akını |
| S5 | Wikipedia — *Formica rufa*: https://en.wikipedia.org/wiki/Formica_rufa | Çok kraliçelilik, 100.000–400.000 işçi, bölgecilik, bal özü + av, yuva |
| S6 | AntScout — *Lasius niger*: https://antscout.com/species/lasius-niger | Kraliçe 28–30 yıl (kayıt), işçi 1–3 yıl, uçuş Haz–Ağu, 4.000–70.000 aralığı, kış dinlenmesi |
| S7 | AntScout — *Pheidole pallidula*: https://antscout.com/species/pheidole-pallidula | 600–6.000 işçi, gelişim 4–5 hafta, ayrık major sınıfı, uçuş May–Tem, kraliçe 7–8 mm, sıcaklık |
| S8 | AntScout — *Tetramorium caespitum*: https://antscout.com/species/tetramorium-caespitum | 3.000–31.000 işçi, gelişim 7–8 hafta (21/12/21 gün), kraliçe 5,5–8 mm, uçuş Haz–Tem, kraliçe 10+ yıl |
| S9 | AntWiki — *Formica rufa*: https://antwiki.org/wiki/Formica_rufa | 100.000–400.000, bal özü ağırlıklı diyet, asit savurma, çok kraliçelilik |
| S10 | AntWiki — *Pheidole pallidula*: https://antwiki.org/wiki/Pheidole_pallidula | Kraliçe sayısı, kast yapısı, dağılım |
| S11 | AntWiki — *Tetramorium caespitum*: https://antwiki.org/wiki/Tetramorium_caespitum | Yaşam öyküsü, işçi ömrü, kraliçe sayısı |
| S12 | AntWiki — *Messor*: https://antwiki.org/wiki/Messor | Tohumcu diyet, yuva, koloni özellikleri |
| S13 | AntWiki — *Lasius niger*: https://antwiki.org/wiki/Lasius_niger | Koloni özellikleri, beslenme, uçuş |
| S14 | AntWiki — *Camponotus ligniperda*: https://antwiki.org/wiki/Camponotus_ligniperda | Yuva, dağılım, kış dinlenmesi |
| S15 | Bruder & Gupta (1972), *Biology of the Pavement Ant, Tetramorium caespitum*: https://academic.oup.com/aesa/article-abstract/65/2/358/65412 | Yeni kraliçelerin günlük 5–20,2 yumurtası |

**Kaynak kalitesi uyarısı:** AntScout bir topluluk/ikincil derleme sitesidir; sayıları kendi kaynak listesindeki birincil çalışmalara dayandırır. Bu fazda tüm birincil makalelere tam metin erişilmedi. `[D]` işareti “ikincil derlemede açıkça raporlanmış” demektir, bağımsız doğrulanmış ölçüm değildir. %90 doğruluk hedefi için Faz 5'te birincil literatür + saha verisiyle doğrulama şarttır. Özellikle `[T]` ve `[M]` işaretli hücreler placeholder değil, açıkça belirtilmiş çalışma aralığı/varsayımlarıdır.

## 6. Simülasyon başlangıç kolonileri

Altı koloni, yabani olgun koloni büyüklüklerinde değil, gözlenebilir genç/kurucu koloniler olarak başlar. Bu bir başlangıç koşuludur; tablo değerlerinin yerine geçmez. Örneğin *Formica rufa* olgun aralığı 100.000–400.000 iken başlangıç 206 yetişkin + kohorttur. Nüfus daha sonra yumurta, kuluçka, ölüm ve kaynak kurallarıyla değişir.

Başlangıç değerleri `WorldInitializer.starters` içindedir: (kraliçe, işçi, asker, kaşif, bakıcı):

* *M. barbarus*: 1, 150, 8, 7, 25
* *C. ligniperda*: 1, 48, 3, 4, 10
* *F. rufa*: 2, 160, 0, 12, 32
* *L. niger*: 1, 120, 0, 8, 26
* *P. pallidula*: 1, 130, 14, 8, 24
* *T. caespitum*: 1, 110, 0, 7, 22

Başlangıç kohortları, türün yumurta kapasitesinin bir kısmı ve RNG ile seçilmiş gelişim ilerlemesiyle kurulur. Ayrıntı `WorldInitializer.addInitialBrood` içindedir.
