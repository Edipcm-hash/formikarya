# Gerçek v1.4.0 snapshot fixture’ı

`core/data/src/test/resources/legacy-v14-snapshot.bin` dosyası, Formikarya’nın gerçek v1.4.0 kodundan üretilmiş bir codec v2 kaydıdır.

## Üretim

- Kaynak: `v1.4.0` etiketi (`0c49406`) — geçici git worktree.
- Dünya: `WorldInitializer.create(seed = 424242L)` (altı koloni, eski 6 tür düzeni).
- İlerleme: `SimulationEngine().advance(initial, 480L)` — bir sim günü, tick 480.
- Kodlayıcı: v1.4.0’ın `SimulationStateCodec.encode(state)`; bu sürümde `VERSION = 2`.
- Kayıt boyutu: **78.515 bayt**
- SHA-256: `8dbd4874e5bd77ec37c993414eefbff0a1fbe95500129ca0311b9ea183f64e3a`

Fixture üretildikten sonra geçici worktree kaldırıldı; ikili kayıt test kaynağı olarak depoda kalır.

## Doğrulama

`SimulationStateCodecTest` içindeki “real v1_4 codec v2 snapshot is read and upgraded to twenty four colonies” testi şunları doğrular:

1. Kayıt `SimulationStateCodec.decode` tarafından kabul edilir.
2. Tick 480’dir.
3. Dünya 24 koloniye yükseltilir; her türden 4 koloni vardır.
4. Her koloninin 23 rakiplik kaydı olur.
5. Besin etki haritası 24 koloniliktir.
6. Olay günlüğünde 24 `COLONY_FOUNDED` vardır.
7. Kayıt iki kez çözüldüğünde fingerprint aynıdır (deterministik göç).
8. Bir motor adımı 24 koloniyle çalışır.

Bu, göç yardımcısının yalnız doğrudan çağrılarak değil, gerçek eski kodek baytlarından uçtan uca sınandığı ilk testtir.
