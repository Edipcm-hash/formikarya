# Formikarya 2.0.0 — QA ve teslim kanıtları

Bu belge v2.0.0 için **gerçekten çalıştırılan** kontrolleri ve bilinen açıkları kaydeder. Gelecek vaatleri başarı sayılmaz.

## Otomatik testler

| Paket | Sonuç | Kapsam |
|---|---|---|
| JVM testleri (toplam) | **97 / 97** | 49 domain, 32 simulation, 4 data, 2 snapshot, 10 app |
| `:app:connectedDebugAndroidTest` | **7 / 7** | Saha, hız, koloni detayı, Atlas → Türler, Defter → zaman çizgisi, TR↔EN, ayarlar, canlı dünya, yakınlaştırma |
| `:core:data:connectedDebugAndroidTest` | **4 / 4** | Room checkpoint, gün ilerletme, bozuk kayıt kurtarma, temizleme; 24 koloni beklentisiyle |
| `:app:lintDebug :core:data:lintDebug` | **0 hata** | Uyarılar sürüyor; hata build’i kesmiyor |
| `:app:assembleRelease` | **Başarılı** | İmzalı release APK |

Temel komutlar:

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot'
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest :core:snapshot:test --console=plain
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
.\gradlew.bat :core:data:connectedDebugAndroidTest --console=plain
.\gradlew.bat :app:lintDebug :core:data:lintDebug --console=plain
```

## Emülatörde elle doğrulananlar

- Yeni dünya 24 koloniyle kuruldu; 4 sütun × 6 satır yuva düzeni canlı haritada görüldü.
- Üst başlık ve 24 site çipi taşmıyor; haritada yalnız seçili yuvanın etiketi gösteriliyor.
- Atlas → Koloniler listesi 24 kartı gösteriyor; site adları II/III/IV ekleriyle ayrışıyor.
- Alt navigasyon Field · Atlas · Journal · Settings olarak göründü.
- Canlı dünyada üstteki sinema düğmesi, fotoğraf, feromon ve ses düğmeleri mevcut.
- Bir yuvaya uzun basınca Nest Lens açıldı; perspektifli kesit, karıncalar, RESET ve kapatma düğmeleri görüldü.
- Yeni dünyanın ilk açılışı emülatörde uzun sürdü (yaklaşık 30–40 s); bu bir performans açığıdır.

## APK

- Dosya: `artifacts/formikarya-v2.0.0.apk`
- Boyut: **14.133.078 bayt**
- SHA-256: `afe0297e263e16d517eb43ca07e2db0084c63df53357c0e3f2fb7f6355720027`
- `apksigner verify`: **Verifies**; APK Signature Scheme v2
- Sertifika SHA-256: `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`
- Paket: `com.formicarium.app` · versionName `2.0.0` · versionCode `6` · minSdk 26 · targetSdk 36

## Bilinen açıklar / ertelenenler

1. Nest Lens Filament tabanlı poligonal mesh değil; Compose `graphicsLayer` perspektifli 3B diorama.
2. Motor içi kademeli LOD yok; 24 koloni ayrıntılı simüle edilir, tam birey çizimi seçili yuvayla sınırlıdır.
3. WorldFrame/komut kuyruğu altyapısı var; eski ekranlar hâlâ anlık `AppUiState` dünyasını okuyor.
4. Ayrı tasarım sistemi modülü ve özel tablet/yatay düzeni yok; ortak tema ve yeni Atlas/Defter ekranları var.
5. İlginç not havuzu 32; 120–150 hedefi tutulmadı.
6. Macrobenchmark, 60 FPS/pil ölçümü ve gerçek v1.4 snapshot fixture’ları yok.
7. v1.4 kaydını yükselten dünya altı kolonide kalır; 24 koloni yeni dünyalar içindir.
8. Metinlerde / akışta 2.1’e bırakılan özellikler (widget, PNG dışa aktarma, klip, 5 dk checkpoint profili, klavye kısayolları, ek türler) yoktur.

İlk açılış yükleme süresi ve 24 kolonili 3600× gözlemde FPS/pil ölçümü yapılmadı. Bunlar teslim öncesi bilinen risklerdir.
