# Formikarya v2.0.2 — Eski bahçeler de büyüyor

2.0.0 ve 2.0.1’in üzerine gelen veri/göç odaklı bakım sürümü. Bilinen büyük sınırlar (perspektif Lens, render ağırlıklı LOD, tamamlanmamış WorldFrame UI geçişi, macrobenchmark/ölçüm eksikleri) aynen sürer.

## Eklenenler

- **v1.4 → 24 koloni göçü:** v1.4 kayıtları açılırken eski altı koloni, nüfusları, yuvaları, besinleri ve aralarındaki komşuluklar korunur. Eksik 18 koloni deterministik bir türetilmiş RNG ile eklenir; her yeni koloninin nüfusu, yuva mimarisi, örnek bireyleri, tarihçesi ve 23 rakiplik kaydı olur.
  - Eski kolonilerin kendi aralarındaki gerilimler yeniden başlatılmaz.
  - Yeni koloniler için besin etkisi haritaları (`influence`) 24 koloniye genişletilir; motorun devam eden rastgelelik durumu değişmez.
  - Göç kodu, v3’ten eski kodek sürümleri okunurken devreye girer.
- **Test:** “legacy six colony world gains eighteen colonies without losing its old colonies” — eski 6 koloninin kimlikleri ve işçi sayıları korunur; 24 koloni, 23 rakip, 24 benzersiz giriş, 24 etki haritası ve bir tick ilerleme doğrulanır.

> Gerçek v1.4 snapshot fixture’ı hâlâ eklenmedi. Göç yardımcısı, eski altı kolonili dünya oluşturulup doğrudan çağrılarak test edildi; kodek `version < 3` yolu bağlandı ama gerçek eski baytlarla uçtan uca sınanmadı. Bu yüzden gerçek çıktı fixture testi açık risk olarak kalıyor.

## Doğrulama

- **98 JVM testi, 0 başarısız:** 49 domain + 33 simulation + 4 data + 2 snapshot + 10 app.
- **12 emülatör instrumentation testi, 0 başarısız** (önceki güncel çalıştırma: 8 app + 4 data).
- Lint: 0 hata.
- Commit: release sonrası etikete bağlanacak.

## APK

- `artifacts/formikarya-v2.0.2.apk`
- Paket: `com.formicarium.app` · versionName `2.0.2` · versionCode `8` · minSdk 26 · targetSdk 36
- Boyut: **14.142.093 bayt**
- SHA-256: `dc4e384dad365dbf05fae537d14fea68292b7cacc53e9a5aa345e8dfe02480d9`
- İmza: APK Signature Scheme v2; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.

## Known limits

Same honest limits as v2.0.1: Nest Lens is a Compose perspective 3D diorama rather than a Filament mesh; LOD is render-level; WorldFrame UI migration is incomplete; no separate design-system module or dedicated tablet navigation; no Macrobenchmark, FPS/battery measurement or real v1.4 snapshot fixture; 2.1 features are not included. v2.0.2 closes the six-colony legacy upgrade gap in code.
