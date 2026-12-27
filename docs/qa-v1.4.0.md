# Formikarya v1.4.0 — QA kaydı

Tarih: 27 Aralık 2026 · Android 16 emülatör (wyrm36), 1080×2340

| Katman | Sonuç |
|:--|:--|
| JVM | **84 / 84** (49 domain + 24 simülasyon + 3 data + 8 app) |
| Android instrumentation | **11 / 11** (7 app UI + 4 data) |
| Toplam | **95 / 95** |
| Lint (app debug+release, core:data debug) | **0 hata** (app 28, data 8 uyarı) |
| Emülatör debug kurulum + canlı dünya | başarılı |

## Yeni doğrulamalar

- **Besin bırakma:** Canlı dünyada `Drop food` düğmesi tepsiyi açtı (Tohum/Bal özü/Av/Vazgeç). Tohum seçiliyken haritada bir noktaya dokunuldu: “Seeds dropped — the colony will find it” bildirimi göründü; haritada sıcak halkalı ve sıcak nokta işaretli yeni besin yaması belirdi. Ekran görüntüleri: `artifacts/shots/v14_feedtray.png`, `v14_feeddone.png`.
- **Uzun bas:** Messor yuvası üzerine 900 ms basılı tutuldu; kamera 3.0× ile aynı yuvanın içine odaklandı, canlı karıncalar/yollar görünür kaldı. `artifacts/shots/v14_longpress.png`.
- **Yeni ana ekran düzeni:** “Neighbour book · N” + “Drop food” aynı satırda; üstte ♪ ses düğmesi. Taşma yok. `artifacts/shots/v14_world.png`.
- **Yürüyüş:** Dört gait karesi kullanan sprite yolu derlenip emülatörde çizildi; zoom yapıldığında bacak fazları ve hız değişimi görünür. Otomatik kare-döngüsü testi eklenmedi.
- **Minik bilgiler:** 32 ilginç not (14 eski + 18 yeni) `TriviaRepository.interesting()` üzerinden geliyor; GBIF satırları dışarıda. Kart 180 saniyede bir ilerler; Worker her çalışmadan sonra 3 dakikalık sonraki işi planlar. WorkManager/Doze gecikmesi test edilmedi.
- **Çırcır böceği:** `res/raw/cricket_ambience.wav` 264.644 bayt, 22.05 kHz mono 6 sn döngü; MediaPlayer yaşam döngüsüne bağlandı, ♪ düğmesi ile aç/kapat. Emülatörde çalma/crash yok; sesin kulakla kalite değerlendirmesi yapılmadı (sentetik kısık ton).
- **Regresyon:** Mevcut 7 app + 4 data instrumentation testi geçti. `test :core:data:testDebugUnitTest :app:testDebugUnitTest` ve tüm modül JVM testleri 0 hata.

## Yeni test

- `OfferedFoodTest.offered food becomes a real finite patch exactly once`: teklif bir sonraki tick'te gerçek yamaya dönüşür (kimlik, tür, konum, sıfır yenilenme, miktar üst sınırı) ve ikinci tick'te yeniden eklenmez.

## Açıkça yapılmayanlar

- Daha fazla gerçek koloni / 1 km galaksi kümesi düzeni
- “4× etkileşim zekâsı” ve yeni diplomasi kuralları
- Gerçek 3 boyutlu yuva hacimleri
- Dış literatürde yeni araştırma

## Dürüst sınırlar

- Besin bırakma kullanıcı isteğiyle gözlemci-öncelikli felsefeye eklenen ilk doğrudan bakım eylemidir; koloninin yiyeceği keşfetmesi garanti değildir, motorun kendi kurallarına bağlıdır. Düşük hızda (1×) besin yamasının güncellemesi yaklaşık dört saniyelik snapshot aralığına takılabilir; v1.4'te yeni patch'i zorlamak için 650 ms aralıkla dört `sceneBump` tetiklenir.
- 3 dakikalık bildirim WorkManager'ın kesin zamanlama garantisi yoktur; cihaz uykuda/pil tasarrufunda gecikebilir.
- Sesin seviyesi/mikrofonla testi ve gerçek cihazda pil/60 FPS ölçümü yapılmadı.
