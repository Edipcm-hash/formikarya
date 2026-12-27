# Formikarya 2.0.1 — QA eki

Bu ek, 2.0.0’dan sonra `main`’e eklenen değişiklikleri kapsar. Temel dağıtım ve bilinen açıklar için [2.0.0 QA](qa-v2.0.0.md) geçerlidir.

## Değişenler ve doğrulama

| Kontrol | Sonuç |
|---|---|
| JVM testleri | 97 / 97 |
| App instrumentation | 8 / 8 (7 UI + kaynaklı not havuzu testi) |
| Data instrumentation | 4 / 4 (24 koloni beklentisiyle) |
| Lint (debug + release) | 0 hata |
| APK | `artifacts/formikarya-v2.0.1.apk` |

### Kaynaklı notlar

- `trivia.tsv`: 32 özenli not.
- `field_notes_v2.tsv`: 90 yeni not.
- Toplam ilginç not: **122** (hedef 120–150).
- Doğrulama: benzersiz kimlik, boş olmayan kaynak, dolu TR/EN metin.

### Tasarım ve uyarlanabilirlik

- `DesignTokens.kt` eklendi; tema token sağlayıcısıyla sarılıyor.
- Atlas ≥640 dp’de iki kolonlu `LazyVerticalGrid`; altında tek kolon.
- Saha ekranı en fazla 860 dp genişlikte ortalanıyor.
- Emülatör UI testleri (7/7) bu değişikliklerden sonra yeşil.

## Yeni sürümde de kalan açıklar

2.0.1 bir bakım sürümüdür; aşağıdakiler hâlâ yapılmamıştır:

1. Gerçek Filament poligonal Nest Lens.
2. Motor içi kademeli LOD.
3. WorldFrame’e tam UI geçişi.
4. Ayrı `:designsystem` modülü, özel tablet/yatay navigasyon.
5. Macrobenchmark, FPS/pil ölçümü, gerçek v1.4 snapshot fixture’ları.
6. v1.4 kayıtlarının 24 koloniye yükseltilmesi.
7. 2.1 özellikleri.

İlk açılış süresi emülatörde 30–40 s olarak gözlenmiştir; bunun iyileştirilmesi bu bakım sürümünün kapsamında değildir.
