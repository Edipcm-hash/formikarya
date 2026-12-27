# Formikarya v1.0 — Sürüm öncesi doğrulama kaydı

Tarih: 27 Aralık 2026 · Platform: Windows, JDK 21.0.13, Android SDK 36, Gradle 8.14.3

Bu rapor v1.0 sürümünün “yayına hazır” kabulü için çalıştırılan testlerin komutlarını, sonuçlarını ve bulunan hataları kaydeder. Tüm komutlar sol sütundaki ikili sürümle (release APK) aynı kaynak ağacından çalıştırılmıştır.

## 1. Test matrisi — son durum

| Katman | Komut | Sonuç |
|:--|:--|:--|
| Domain birim testleri | `.\gradlew.bat test :core:data:testDebugUnitTest` | **44 / 44 geçti** |
| Simülasyon birim testleri | aynı komut | **20 / 20 geçti** |
| Veri kodeği JVM testleri | aynı komut | **3 / 3 geçti** |
| Compose + Activity instrumentasyon | `.\gradlew.bat :app:connectedDebugAndroidTest` | **5 / 5 geçti** |
| Room/Repository instrumentasyon | `.\gradlew.bat :core:data:connectedDebugAndroidTest` | **4 / 4 geçti** |
| Android lint (app debug) | `.\gradlew.bat :app:lintDebug` | **0 hata, 25 uyarı** |
| Android lint (app release) | `.\gradlew.bat :app:lintRelease` | **0 hata** |
| Android lint (core:data debug) | `.\gradlew.bat :core:data:lintDebug` | **0 hata, 8 uyarı** |
| İmzalı release derlemesi | `.\gradlew.bat :app:assembleRelease` | **başarılı** |
| APK imza doğrulaması | `apksigner verify --verbose --print-certs` | **v2 imza doğrulandı** |
| Release APK emülatör kurulumu + açılış | `adb install -r formikarya-v1.0.apk` | **başarılı, FATAL yok** |

**Toplam otomatik test: 76 (67 JVM + 9 instrumentasyon), 0 başarısız.**

### Lint uyarı kategorileri (hata değildir)

* `GradleDependency` (13) ve `NewerVersionAvailable` (2): bağımlılıkların daha yeni sürümleri var; v1.0'da bilinçli olarak test edilmiş sürümler sabitlendi.
* `PluralsCandidate` (9): İngilizce/Türkçe paragraf metinlerinde sayıdan sonra gelen sözcükler için yapılan heuristik öneri; metinler bilinçli olarak düz tümce.
* `ObsoleteSdkInt` (1): adaptive-icon klasöründeki `-v26` niteleyicisi; AAPT adaptive icon kaynaklarını `mipmap-anydpi` klasöründe çözümlemediği için bilinçli olarak korundu.

## 2. Bu turda bulunan ve düzeltilen hatalar

| Bulgu | Kaynak | Düzeltme |
|:--|:--|:--|
| `windowLightNavigationBar` API 27 isterken minSdk 26 temasında kullanılıyordu | Android lint (`NewApi`) | Öznitelik API 31 tema dosyasında bırakıldı; API 26–30'da uyumluluk `WindowInsetsControllerCompat` ile runtime'da ayarlanıyor. |
| `BROOD_EMERGED` açıklaması 2 format argümanı bekliyor, çağrı 4 gönderiyordu | Android lint (`StringFormatMatches`) | Çağrı `name, count` ile iki argümana indirildi; metin TR/EN sadeleştirildi. |
| Türkçe string dosyasında `detail_seed_count` eksikti (kaynak kullanılmıyordu) | Android lint (`MissingTranslation`) | Kullanılmayan kaynak kaldırıldı. |
| `core:data` instrumentasyon testleri hiç keşfedilmiyordu (`Starting 0 tests`) | `connectedDebugAndroidTest` | Kütüphane modülünün `defaultConfig`'ine `testInstrumentationRunner = AndroidJUnitRunner` eklendi; 4 test koşar hâle geldi. |
| UI testinde yuva etiketi `Nest cutaway` aranıyordu, arayüz büyük harfle `NEST CUTAWAY` gösteriyor | instrumentasyon testi (ilk koşu) | Test beklentisi arayüz metnine uyduruldu. |
| Kullanılmayan 19 string, 2 drawable, 1 renk ve fazladan bir ikon klasörü | Android lint (`UnusedResources`, `AppBundleLocaleChanges`) | Kullanılmayan kaynaklar temizlendi; bundle dil bölmesi kapatıldı; monochrome launcher icon eklendi; eski ikon klasörü geri alındı (AAPT gereksinimi). |
| Gradle `clean` iki lint cache JAR'ını sildiği sırada kilitli buldu | yerel Gradle daemon | `gradlew --stop` sonrası temiz `clean` ve tüm testler tekrar koşuldu. |

İlk başarısız instrumentasyon koşusu: 4/5 UI testi geçti, yalnız yukarıdaki etiket beklentisi kaldı; düzeltmeden sonra 5/5 ve 4/4 geçti.

## 3. Instrumentasyon testlerinin kapsamı

### `:app` — `FormikaryaUiTest` (gerçek `MainActivity`, gerçek Room, gerçek motor)

1. Bahçe ekranı: hero, hız seçenekleri (1×/60×/3600×), ortak alan başlığı ve yuvalanmış `LazyColumn` içinde koloni kartı.
2. Koloni detayı: ilk karta dokunma, `NestViewer` ve `NEST CUTAWAY` etiketi, geri dönüşte tekrar Bahçe.
3. Zaman Çizelgesi + Türler: başlıklar, çevrimdışı trivia kartı, “Another note” yüklenmesi, tür kartına kaydırma.
4. Dil geçişi: Ayarlar → Türkçe → Bahçe'de “Ortak dış alan” → Ayarlar → English → “Quiet controls”; Activity yeniden başlatılmadan.
5. Ayarlar: “Send a sample note” düğmesine kaydırma, tıklama, çökme olmaması.

### `:core:data` — `RepositoryInstrumentedTest` (gerçek Android SQLite, in-memory Room)

1. Yeni dünya kaydı, ikinci açılışta aynı SHA-256 parmak izi, snapshot sütunları (tick, seed, formatVersion, CRC32, payload) ve jurnal satırları.
2. Bir sim günü sonrası checkpoint: olay jurnalinde çoğaltma yok, tarihçe satırı REPLACE ediliyor, yeni gün eklenince artış var, geri yükleme aynı durumu veriyor.
3. Bozuk/kesik snapshot: reddediliyor, yeni dünya kuruluyor, `saveRecoveredFromCorruption=true`, yeni snapshot yazılıyor.
4. `wipeForTests` üç tabloyu da temizliyor.

## 4. Emülatör ve uçtan uca doğrulama

Cihaz: AVD `wyrm36`, Android 16 (API 36), x86_64, 1080×2340, 440 dpi.

- Release APK imzası: v2 şeması geçerli; sertifika SHA-256 `e25f61afec803c332fdfa085d7295fca140de2756fea12c62c9d835f6233a7f4`.
- `dumpsys activity services com.formicarium.app`: `SimulationService`, `isForeground=true`, `foregroundId=1101`, `observer_live` kanalı.
- `dumpsys notification`: `observer_live` (düşük önem) ve `ant_notes` (varsayılan) kanalları; “örnek not” bildirimi kaynaklı metinle görüntülendi.
- Room snapshot'ı: `tick`, `seed`, `savedAtEpochMs`, sıkıştırılmış payload ve CRC sütunları yazıldı; `event_journal` ve `history_journal` satırları oluştu.
- TR↔EN geçişi, Bahçe/Zaman Çizelgesi/Türler/Ayarlar/koloni detayı ekran görüntüleriyle kontrol edildi (`docs/screenshots/`).
- **Offline yakalama (son release APK, emülatör):** `force-stop` sonrası snapshot `tick=591, savedAt=1798376187851`; 15 saniye bekleme + yeniden açılış sonrası `tick=1286, savedAt=1798376222649`. Geçen duvar saati farkı 34.798 ms; 3600× hızda beklenen ≈696 tick, gerçekleşen 695 tick (yükleme penceresiyle uyumlu). Bu, zamanın açılışta gerçekten işlendiğini cihaz üzerinde kanıtlar.

## 5. Kapsam dışı / henüz otomatik olmayanlar

Bunlar “test geçti” diye raporlanmadı; bilinen sınırlardır:

* Gerçek Pixel 10 Pro XL'de 60 FPS render, 120 Hz ekran davranışı ve pil tüketimi ölçülmedi.
* 8 saatlik 3600× çevrimdışı yakalama (576.000 tick) cihaz süresi benchmark edilmedi.
* Pinch-zoom jesti otomatik UI testiyle sürülmedi; `NestViewer` derleniyor, ekranda çiziliyor ve sıfırdan sığdırma düğmesi çalışıyor.
* Widget, fotoğraf modu, home-screen widget ve Android Wear yok.
* Normalize delta tabanlı kalıcılık (tick başına fark kaydı) yok; checkpoint + jurnal modeli kullanılıyor.
* Bilimsel kalibrasyon ve düşük güvenli tür alanları için saha doğrulaması yapılmadı.
* WorkManager'ın uzun süreli Doze/cihaz yeniden başlatma davranışı; foreground service zorla öldürülmesi sonrası sistem yeniden başlatması gerçek cihazda ölçülmedi.

## 6. Artefaktlar

* Release APK: `artifacts/formikarya-v1.0.apk` (GitHub release asset ile aynı)
* Boyut: 12.541.866 bayt
* SHA-256: `3a06f300a5d9e3d604391c76adef665e28ad0324f6878d5c114e47a126bea08f`
* JUnit XML'leri: `core/domain/build/test-results/test`, `core/simulation/build/test-results/test`, `core/data/build/test-results/testDebugUnitTest`, `app/build/outputs/androidTest-results/connected/debug`, `core/data/build/outputs/androidTest-results/connected/debug`.
* Komut günlükleri: `artifacts/qa-unit-tests.log`, `artifacts/qa-lint.log`, `artifacts/qa-connected-tests.log`, `artifacts/qa-connected-data.log`, `artifacts/qa-release-build.log` (yerel, git'e dahil değil).
