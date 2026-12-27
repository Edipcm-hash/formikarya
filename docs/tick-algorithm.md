# Formikarya (Formicarium) — Tick ve batch catch-up algoritması

## 1. Zaman birimleri

| Sabit | Değer | Anlam |
|:--|:--|:--|
| `SimulationTiming.TICK_SECONDS` | 180 sn | Bir motor tick'inin simülasyon süresi (3 sim dakikası) |
| `SimulationTiming.TICKS_PER_DAY` | 480 | Bir sim günü |
| `SimulationTiming.SECONDS_PER_DAY` | 86.400 | |
| `SimulationTiming.ENGINE_HZ` | 20 | Dış sürücünün hedef tick çağrı ritmi |
| Başlangıç | Yıl 1, 15 Nisan, 00:00 | `START_DAY_OF_YEAR=105` |
| `ObservationRate` | 1× = 1, 60× = 60, 3600× = 3600 | Gerçek saniye başına sim saniyesi çarpanı |

* 3600×: 1 gerçek saniye = 3600 sim saniyesi = 1 sim saati = **20 motor tick'i**. 20 Hz dış döngüde her çağrı bir tick'tir.
* 60×: 1 gerçek saniye = 60 sim saniyesi; bir tick 3 gerçek saniyede birikir.
* 1×: 1 gerçek saniye = 1 sim saniyesi; bir tick 3 gerçek dakikada bir çalışır.
* Render 60 FPS'tir; motor tick'i render karelerine kilitlenmez. Dış sürücü 20 Hz accumulator çalıştırır; gerektiğinde birden fazla tick'i aynı çağrıda işler.

## 2. Tek tick pseudocode'u

```
fun step(state):
    w = state.world
    rng = SplitMix64(state.rngState)
    w.tick += 1
    cal = CalendarRules.at(w.tick)
    newDay = cal.dayIndex != w.lastDayIndex

    if newDay:
        EnvironmentRules.startDay(w.environment, cal, rng)   // hava, günlük ortalama
        w.lastDayIndex = cal.dayIndex
        w.lastSimYear = cal.year
        for c in alive(w.colonies):
            flushDailyEggs(w, c)                             // dünkü birikmiş yumurtalar → EGG kohortu
    else:
        EnvironmentRules.applyHour(w.environment, cal)       // sıcaklık/nem, derin toprak

    for c in alive(w.colonies):
        tickColony(w, c, cal, rng)

    if newDay:
        dailyWorld(w, cal, rng)

    return SimulationState(w, rng.state, state.carrySimSeconds)
```

`rng.state` her tick sonunda `SimulationState.rngState`'e geri yazılır. Dünya mutasyonları tek iş parçacığında ve sabit liste sırasıyla yapılır (koloniler oluşturulma sırasında; yamalar id sırasında; ilişkiler id sıralı).

### 2.1 `tickColony` — 3 dakikalık sürekli süreçler

```
dtDays = 180 / 86400

pendingEggs += eggProductionTargetPerDay(c, env, cal) * dtDays
forageTick(w, c, cal, dtDays)
consumeTick(w, c, cal, dtDays)
developBrood(w, c, cal, dtDays, rng)
clampColonyFood(c)     // toplam stok > günlük talep * storageDays ise orantılı kırp
```

#### 2.1.1 `forageTick`

```
capacity = grossForagingCapacityPerDay(c, env, cal) * dtDays
           // workers*0.60 forager payı × strateji verimi × scout bonusu × activityFactor
for (kind, share) in dietShares(profile.diet):       // paylar toplamı 1.0
    effort = capacity * share
    repeat en fazla 3 kez:
        patch = argmax_{(p,index)} (0.25 + 0.10 * trailAround(p.x,p.y)) / (1 + 0.20 * mesafe)
                where p.kind==kind && p.amountWde > 0.02
        if patch yok: break
        harvested = min(effort, patch.amountWde)
        patch.amountWde -= harvested
        c.food.add(kind, harvested)
        c.stats.foodCollectedWde += harvested
        ground.registerHarvest(patchIndex, c.id)
        path = Bresenham(c.entrance → patch.position)
        ground.depositInfluence(cIndex, path, 0.15 + harvested/path.size * 0.14)
        for cell in path: c.pheromones.depositTrail(cell.x, cell.y, 0.25 + harvested/path.size * 0.55)
        effort -= harvested
```

Strateji verimleri (brüt WDE / toplayıcı-gün): `SOLO=12.5`, `TRAIL=11.0`, `GROUP_RAID=14.5`.

#### 2.1.2 `consumeTick`

```
diapause = diapauseFactor(profile, env, cal)
metabolic = 0.08 + 0.92*diapause        // kışın depo tüketimi %8–17'ye iner
energyNeed  = energyDemandPerDay(c)  * dtDays * metabolic
proteinNeed = proteinDemandPerDay(c) * dtDays * metabolic

proteinTaken = food.take(PREY, proteinNeed)       // FUNGUS diyetinde FUNGUS
proteinStress += shortRatio * dtDays * 0.65 - (iyiyse) dtDays * 0.06

energyNeed -= proteinTaken
for kind in foodPriority(diet):
    energyNeed -= food.take(kind, energyNeed)

stats.foodConsumedWde += gerçekten tüketilen
if energyNeed > 0:
    hungerDays += (shortRatio * dtDays * 0.90)
    stress += shortRatio * dtDays * 0.40       // shortRatio > 0.15 ise
else:
    hungerDays -= dtDays * 0.05
```

Günlük talep (WDE/gün): `workers×1.0 + nurses×1.05 + scouts×1.15 + soldiers×1.5 + queens×8.0 + egg×0.05 + larva×0.45 + pupa×0.18`.

Protein talebi: `larva×0.15 + pupa×0.05 + queen×0.35`. Bunlar modelin ortak enerji birimi dönüşümleridir.

#### 2.1.3 `developBrood`

```
thermal = broodThermalFactor(profile, env)     // alt eşik altında 0.04, referansta 1.0
care    = broodCareFactor(c)                   // 0.35 + 0.65 × nurseCoverage (0.35..1.2)
winterSlow = if (diapauseRequired && diapause < 0.40) 0.10 else 1.0
developmentPerDay = thermal * care * winterSlow

total = c.traits.developmentDays                // tür aralığından örneklenmiş
eggT  = total * shares.egg
larvaT = total * (shares.egg + shares.larva)

for cohort in c.brood (kopya üzerinde):
    cohort.effectiveDays += dtDays * developmentPerDay * (0.5 + 0.5*cohort.health)
    cohort.ageDays += dtDays
    EGG   → if effectiveDays >= eggT   ⇒ LARVA
    LARVA → if effectiveDays >= larvaT ⇒ PUPA
    PUPA  → if effectiveDays >= total  ⇒ çıkış
       survivors = count (sağlık >= 0.45 değilse sağlığa bağlı azalır)
       ColonyBiology.recruitAdults(c, survivors, proteinAvailable = proteinStress < 0.60)
       BROOD_EMERGED olayı (count + rol dağılımı)
```

`recruitAdults`: asker hedefi `(0.05 + 0.06×aggression/10 + 0.12×recentAttackPressure)`; asker polimorfizmi olmayan türde sıfır. Kalan açıklar bakıcı → kaşif → işçi sırasıyla kapatılır.

#### 2.1.4 Günlük yumurta birikimi

```
eggProductionTargetPerDay =
    eggRateCapacityPerDay × queens × (popNonQueen / matureTarget)^0.30 × (1 - oran)
    × thermalSuitability(profile, airTemp) × diapauseFactor × (sağlık, moral, protein, açlık)
    × queenFecundity(age/lifespan) × kış refracter × broodFeedback × reserveFactor

broodFeedback = clamp((nurses×12×0.92 - broodCount) / (nurses×12), 0, 1)
reserveFactor = clamp((depoGünü - 0.6) / 2.4, 0.05, 1.0)
```

Böylece hem yumurta üretimi bakıcı kapasitesini aşmaz hem depo azalınca kraliçe yatırımı kısılır.

### 2.2 `dailyWorld` — gün dönümü

Yeni gün `cal.dayIndex != lastDayIndex` olduğunda, tick'in sürekli kısmından sonra çalışır.

```
1. for (a,b,patchId) in ground.dailySharedPatches():
       pressure = (aggrA + aggrB) / 20
       rivalry(a,b).hostility += 0.0025 + 0.003*pressure   (iki yön, 0..1)

2. for c in alive(colonies): dailyColony(c)
       a. Kraliçeler: yaş++, sağlık güncelle; yaşa bağlı hazard + stres/hastalık/açlık çarpanı;
          ölürse QUEEN_DIED (CRITICAL), queens--; son kraliçe ise orphanedTick = tick, moral düşer.
       b. DiseaseRules.advanceDay(c, env, rng):
          - salgın riski = 0.00022 × (1+1.8×kalabalık) × (1+5×nemFazlası) × (1+2.2×çöp) × (1+1.5×stres)
          - aktif enfeksiyon: taşıma kapasitesi K ve lojistik hız; sağlık kaybı = yük×0.009/0.012
          - uygun koşul + RNG: iyileşme
          - olaylar: DISEASE_OUTBREAK / DISEASE_RECOVERED
       c. Arka plan ölümleri (rol başına):
          hazard = (1/yaşamÖmrü) × (1 + 2.5×açlık + 2×stres + 1.5×(1-sağlık) + 0.25×kalabalık
                                      + kışEkisi + 0.5×yetimlik) × DiseaseRules.mortalityMultiplier(yük)
          beklenen = bireySayısı × hazard; deathCarry[rol] birikimi; floor kadar birey ölür
          ölüm kategorisi (açlık/hastalık/yaşlılık) seçilir; middenLoad += ölü sayısı
       d. Gözlem bireyleri yaşlanır; enerji/sağlık koloni durumuna sürüklenir.
       e. Sağlık, stres, moral, çöp temizliği (workers×0.12 + nurses×0.025 / gün) güncellenir.
       f. Yuva genişlemesi:
requiredCells = min(0.60×alan, 60 + 9.0×nonQueenWorkforce)   # v1.2: daha zengin tür yuvaları için yeniden kalibre
          if countAll < requiredCells && kuyruk dolu:
              excavationUnits += workers×0.35×activity
              her 25 birimde: nest.excavateNext(); EXCAVATION olayı (ilk hücre için)
       g. Uçuş mevsimi: ay profildeki uçuş aylarındaysa, ayın 1'i, yıl ilk kez,
          kraliçe var ve işçi sayısı eşiği aşmışsa NUPTIAL_FLIGHT olayı.

3. dailyNeighbourContacts()   [v1.3 — barış zamanı komşuluk etkileşimleri]
       her canlı çift için (aktif savaş veya ateşkes içindeyse atla):
           proximity = 1 − girişler arası uzaklık / saha köşegeni
           aggression = (aggrA + aggrB) / 20
           season = İlkbahar 1.0, Yaz 1.15, Sonbahar 0.85, Kış 0.35
           hostility = max(ra.hostility, rb.hostility)
           hostility += (0.0004 + 0.013 × proximity² × (0.35+0.85×aggression)) × season
           iki yönü eşitle
           firstContactTick < 0 ve hostility ≥ 0.08 ise:
               p = (0.35 + 0.30×proximity) × season → FIRST_CONTACT; first/lastContactTick = tick
           hostility ≥ 0.24 ve tick − lastSkirmishTick ≥ 7 gün ise:
               p = (0.06 + 0.12×proximity) × (0.55 + 0.45×aggression) × season
               rng < p ⇒ resolveBorderSkirmish:
                   her taraftan en fazla 2 asker + 2 işçi; CombatRules.resolve
                   kayıplar, midden, moral/stres/recentAttackPressure, influence 0.025
                   hostility += 0.030; skirmishes++; lastSkirmishTick=lastContactTick=tick
                   BORDER_SKIRMISH (kazanan/kaybeden, taraflar, kayıplar); activeWar başlatmaz

4. resolveBattles():
       her canlı çift için hostility >= 0.80 ve bekleme >= 18 gün ise:
           p = (aggrA+aggrB)/20 × hostility × 0.06
           rng < p ⇒ saldıran/defans rolü, gönderilen kuvvetler, CombatRules.resolve
           kayıpları uygula, moral/stres/recentAttackPressure güncelle, influence transferi (0.20)
           galip, yenilenin her besin türünden %6'sını alır (FoodInventory.take → add);
               winner.rivalryWith(loser).foodStolenWde += alınan; BATTLE verisine foodTaken
           BATTLE; ilk savaş ise WAR_STARTED; dominance>=0.80, karşı asker<=2 ve rng<0.07 ise QUEEN_DUEL
           p=0.30 veya yenilen %35'ten küçükse WAR_ENDED (activeWar=false);
               truceDays = 4 + rng.nextInt(6); truceUntilTick = tick + truceDays×480;
               iki yöne yaz; TRUCE_SIGNED (days)
           temsilci örneklemleri yenile

5. Aktif olmayan çiftlerde hostility *= (ateşkes sürüyorsa 0.965, değilse 0.992)

6. ground.decayInfluence(0.992); territoryShares = ground.territoryShares()
   seasonFactor = İlkbahar 1.0, Yaz 1.1, Sonbahar 0.7, Kış 0.2
   ground.regeneratePatches(seasonFactor, rainRegen(weather))
   ground.clearDailyHarvesters()

7. Çöküş: kraliçe yok + işçi yok + kuluçka yok ⇒ alive=false, COLLAPSED olayı
8. Tüm canlı koloniler: temsilci örneklem senkronu, günlük ColonySample (historyCapacity ile sınırlı)
```

> Günlük yumurta kohortu: her gün başında `pendingEggs` içindeki tam sayı `EGG` kohortuna aktarılır. Kraliçe yoksa sıfırlanır.

### 2.3 Olaylar, sınırlar, bellek

* `SimEvent`'ler `eventLogCapacity` (600) ile sınırlıdır; en eski düşer.
* `ColonySample` halkası `historyCapacity` (400) ile sınırlıdır.
* Gözlem bireyleri `focalAntsPerColony` (48) + kraliçelerle sınırlıdır.
* Yuva 200×120 sabittir; kuyruk tükenince kazı durur. Yeni koloni oluşturma/klonlama yoktur (altı türün tohumlu kurucu kolonileri).
* Koloni tamamen tükenirse `alive=false`; kayıtlar ve istatistikler kalır, simülasyon ona işlem uygulamaz. Yeni koloni kendiliğinden eklenmez (bu, gelecekte “koloni kurma/dağılma” fazının kapsamıdır).

## 3. Batch catch-up

### 3.1 Planlama

```
fun plan(elapsedRealMillis, rate, carrySimSeconds):
    simSeconds = elapsedRealMillis / 1000.0 * rate.multiplier + carrySimSeconds
    ticks = floor(simSeconds / TICK_SECONDS)
    carry = simSeconds - ticks * TICK_SECONDS
    return CatchUpPlan(ticks, carry, simSeconds)
```

Ardışık parçalı çağrılar tick kaybetmez; `carrySimSeconds` `SimulationState` içinde taşınır. Örnek: 3600×'te 8 saat = 576.000 tick = 1.200 sim günü.

### 3.2 Uygulama

```
fun OfflineCatchUp.apply(engine, state, elapsedRealMillis, rate):
    plan = BatchCatchUp.plan(elapsedRealMillis, rate, state.carrySimSeconds)
    advanced = engine.advance(state, plan.ticksToRun)   // gerçek for döngüsü, her tick step(state)
    return advanced.copy(carrySimSeconds = plan.carrySimSeconds)
```

Bu bir “tahmin” değildir: canlı motorla aynı `step` fonksiyonu, aynı sırada, `ticksToRun` kez çağrılır. Batch ile açık `advance(n)` aynı parmak izini verir (testli). `SimulationController.loadAndCatchUp` bu döngüyü `Dispatchers.Default` üzerinde 4.000 tick'lik iptal edilebilir parçalara böler, `CatchUpOverlay` her parçadan sonra güncellenir; ardından Room checkpoint'i yazılır. Büyük çevrimdışı sürelerde cihaz süresi henüz ölçülmemiştir.

### 3.3 Canlı sürücü accumulator (uygulanan: `SimulationController`)

```
while (appScope isActive):
    delay(50 ms)
    mutex.withLock:
        current = state ?: return
        elapsedMs = (System.nanoTime() - lastLoopNanos) / 1_000_000
        lastLoopNanos = now
        plan = BatchCatchUp.plan(elapsedMs, currentRate, current.carrySimSeconds)
        next = current.copy(carrySimSeconds = plan.carrySimSeconds)
        if plan.ticksToRun > 0: next = engine.advance(next, plan.ticksToRun)
        state = next
        _uiState.update { it.copy(simulation = next, revision = it.revision + 1) }
        if (next.tick - lastCheckpointTick >= 480 || now - lastCheckpointNanos >= 20 s):
            repository.checkpoint(next, clock())
```

3600×'te 20 Hz'de her çağrı 180 ms sim süresi = bir tick; 60×'te tick 3 gerçek saniyede, 1×'te 3 gerçek dakikada birikmelidir. Döngü uygulama süreci yaşadıkça çalışır; foreground service süreci ayakta tutar. `elapsedMs` yapay olarak kırpılmaz; uygulama duraklatıldıysa oluşan fark da motor tarafından işlenir. Compose ekranları 60 FPS'te çizilir; `revision` arttıkça aynı mutable dünya referansı yeni hâliyle yeniden okunur.

## 4. Kalibrasyon parametreleri (model sabitleri)

Aşağıdakiler literatür ölçümü değil, modelin açıkça belgelenmiş politika/ölçek sabitleridir. Faz 5 kalibrasyonunda duyarlılık analiziyle ayarlanacaktır.

| Sabit | Değer | Gerekçe |
|:--|:--|:--|
| `WORKER_FORAGER_FRACTION` | 0.60 | Genel işçilerin dış toplayıcılık payı (model). |
| `NURSE_CARE_CAPACITY_PER_NURSE` | 12 kuluçka | Tam bakım eşiği (model). |
| `grossYieldPerForagerDay` | SOLO 12.5, TRAIL 11.0, GROUP_RAID 14.5 WDE/gün | Diyet/strateji verim ölçeği; türler arası göreli fark için. |
| Depo `storageDays` | 10–30 gün | Tür yaşam biçimine göre kalori tamponu politikası. |
| Başlangıç tohum miktarları | tür diyetine göre günlük talebin katı | Kurucu koloni başlangıç stoğu; nüfus değil başlangıç koşulu. |
| Besin yama kapasite/yenilenme | 3 yama × 3 tür; toplam ~40.000 WDE/gün | Kapalı ortak alanın taşıma kapasitesi; saha verisiyle kalibre edilmeli. |
| `metabolicFactor` | 0.08 + 0.92×diapause | Kış metabolizması %8–100 arası. |
| Çöp temizleme | workers×0.12 + nurses×0.025 ölü/gün | Hijyen hızı modeli. |
| Kraliçe yaş hazard'ı | yaşam ömrünün %78'ine kadar ~3e-5/gün; sonra artan; >%100'de 0.12/gün | Yaşlanma eğrisi modeli. |
| Savaş eşiği | hostility ≥ 0.80; bekleme 18 gün; p≈%3–6/gün | Saldırganlık düzeyine göre. |
| Komşuluk evre eşikleri (v1.3) | TENSION ≥ 0.08, SKIRMISH ≥ 0.24, WAR ≥ 0.80 | Barış zamanı sürtüşmesi savaştan ayrı tutulur. |
| Günlük devriye sürtünmesi | `(0.0004 + 0.013×yakınlık²×(0.35+0.85×saldırganlık)) × mevsim` | Uzak komşular seyrek, yakın agresif çiftler hızlı ısınır. |
| Sınır sürtüşmesi | bekleme 7 gün; p=(0.06+0.12×yakınlık)×(0.55+0.45×saldırganlık)×mevsim; en fazla 2 asker+2 işçi/taraf; hostility +0.030 | Küçük, sonuç doğuran barış zamanı etkileşimi; `activeWar` başlatmaz. |
| Ateşkes | savaş bitiminde 4–9 gün; bu sürede sürtüşme yok; gerilim ×0.965/gün | Savaş yorgunluğu ve toparlanma. |
| Savaş yağması | galip, yenilenin her besin türünden %6 alır | Gerçek stok transferi; `foodStolenWde` ve `foodTaken` olay verisi. |
| Başlangıç koloni sayıları | `WorldInitializer.starters` | Test/gözlem için genç kurucu koloniler; yabani olgun koloni büyüklüğü değil. |

Bu sabitler testlerde kolayca değiştirilebilsin diye ağırlıklı olarak `object`/`companion` alanlarındadır; Faz 2'de ayar tablosuna taşınabilir.
