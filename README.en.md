# Formikarya

**A world that runs on its own.** A real-time colony simulation of six real ant species that you cannot interfere with — only observe, closely.

[![Version](https://img.shields.io/badge/version-1.4.0-E3AC56?style=flat-square&labelColor=1C231A)](https://github.com/Edipcm-hash/formikarya/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20%C2%B7%20API%2026%2B-44543A?style=flat-square&labelColor=1C231A)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-B56243?style=flat-square&labelColor=1C231A)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-E3AC56?style=flat-square&labelColor=1C231A)](#architecture)
[![Tests](https://img.shields.io/badge/tests-95%20passing-44543A?style=flat-square&labelColor=1C231A)](#tests)
[![License](https://img.shields.io/badge/license-MIT-E3AC56?style=flat-square&labelColor=1C231A)](LICENSE)

[Türkçe README](README.md) · [All screenshots](docs/screenshots) · [Architecture](docs/architecture.md) · [Species parameters](docs/species-parameters.md) · [QA report v1.4 (Turkish)](docs/qa-v1.4.0.md) · [Release notes](docs/release-notes-v1.4.0.md) · **[2.0 plan (Turkish)](docs/formikarya-2.0-plan.md)**

![Formikarya promotional banner](docs/media/banner.png)

> **Formikarya is an observation world.** You cannot found a colony, start a war or replace a queen. You watch, choose a language, change the speed of time, zoom into the nest cutaway and — since v1.4 — may **leave a small food offering in the living world by tapping**. The neighbourhoods, border scuffles, truces and individual ants keep going while you are away.

## Why Formikarya?

- **Real-time, yet gentle.** A driver wakes 20 times a second to advance the engine, while the screen renders at 60 FPS on its own rhythm. Observation speeds: 1×, 60× and 3600×.
- **Time survives a closed app.** When you return, elapsed real time is converted into simulation time and the same deterministic ticks are applied in batches. No estimates; the same engine runs.
- **Six real species.** *Messor barbarus, Camponotus ligniperda, Formica rufa, Lasius niger, Pheidole pallidula, Tetramorium caespitum* — each with its own diet, life spans, temperature window, nest, nuptial-flight season and temperament.
- **Real nests.** Every colony owns a 200×120 grid of excavated tunnels, queen/brood chambers, a food store and a midden. Workers dig new cells day by day; temperature and humidity vary cell by cell.
- **A vast living world (v1.2).** “Watch live in full screen” on the Garden opens one dark, mossy soil map: **six colonies, six species, six different nests** side by side. Pinch to zoom in and out of the 1400×2520 world and drag to explore; the − / + / fit controls and six colony chips below do the same with one finger. Harvest Terrace's deep granary galleries, Carpenter Hollow's horizontal tunnels, Red Mound's broad chamber ring, Midnight Garden's compact fan, Soldier Hollow's three-armed satellite network and Pavement Labyrinth's cross-linked grid are each drawn separately. Foragers patrol around the entrance; inside, the queen and traced individuals walk between real chambers. **Tap an ant** to see its real role, task, age, energy and health in an inspection card. Simulated day/night, stars and fireflies, real food patches (seeds, honeydew, prey, fungus), species-coloured territory halos and detailed jointed ant sprites complete the scene. Old v1.1 worlds have their single-plan nests upgraded automatically while colony statistics are kept.
- **Neighbourhood network and peacetime interactions (v1.3).** Fifteen pair relations now live by real rules: patrol friction from entrance proximity and species aggression grows into **first contact → tension → border scuffle → war → truce**. Border scuffles are fought by a few workers/soldiers with real casualties; a war winner plunders **6% of the loser's food**. War weariness brings a 4–9 day truce; scuffles stop and tension cools faster. The live world's **Neighbour book** shows each pair's phase, tension bar, scuffle/battle counts, plunder and last contact; tap a row to focus that border. The map draws the selected colony's tense/scuffling neighbours, all active wars and truces as coloured, pulsing arcs. The same summary appears as a **Neighbour book** card in colony detail; the Timeline shows new “First contact”, “Border scuffle” and “Truce” events plus plunder details. Initial pressure differs per pair: close, aggressive neighbours start tense while distant pairs start calm.
- **Livelier movement and tap-to-feed (v1.4).** Ants now walk through a four-phase gait: each of their three leg pairs lifts and reaches in turn while their pace gently rises and falls. The living world's **Drop food** button lets you choose Seeds / Honeydew / Prey and tap a point on the map; the offering becomes a real engine food patch that colonies discover and harvest by their own rules. **Long-pressing a nest** opens a 3× live close-up inside it. A quiet **cricket ambience** plays in the living world (toggle with ♪ at the top). **Small notes** now show only curated, genuinely interesting facts; the open card advances every three minutes, and a chained three-minute trivia notification is attempted. A true 3D nest engine, more colonies / a 1 km galaxy cluster, and “4× intelligence” are out of v1.4's scope and on the roadmap.
- **Exact population, traced individuals.** Population is kept precisely as cohort counts. Every queen is a real individual; up to 48 workers are shown as a “traced sample” with age, energy, task and position. This avoids simulating a hundred thousand moving sprites, without making the observation shallow.
- **Hunger, disease, warfare, a queen duel.** Stress, protein debt, fungal/mite outbreaks, waste load, adaptive soldier production, territorial fights, orphaning and colony collapse are modelled by explicit rules.
- **Offline science.** **2,214 offline notes** ship inside the app: 14 curated species notes + 2,200 GBIF Backbone records for 1,100 accepted ant species. Every fact carries its source. No network request is ever made.
- **Two languages, instant switch.** Every screen, event log, notification, species sheet and note exists in Turkish and English. The language changes immediately in Settings; the colony does not notice.
- **Local and private.** The world lives only on your device. No accounts, no servers, no ads, no network permission.

## Screenshots

| Living world — Turkish | Living world — English | Neighbour book — real tension, scuffles and truces |
|:--:|:--:|:--:|
| <img src="docs/screenshots/world_tr.png" width="270" alt="Turkish living world map with six colonies" /> | <img src="docs/screenshots/world_en.png" width="270" alt="English living world map with six colonies" /> | <img src="docs/screenshots/world_relations_en.png" width="270" alt="Neighbour book: pair phases, tension, battle and truce records" /> |
| **Neighbourhood arcs focused from Garden** | **Colony detail: Neighbour book summary** | **Tap an ant: real individual card** |
| <img src="docs/screenshots/world_border_en.png" width="270" alt="Selected colony's neighbourhood arcs and border marker" /> | <img src="docs/screenshots/detail_relations_tr.png" width="270" alt="Neighbour summary card in colony detail (Turkish interface)" /> | <img src="docs/screenshots/world_inspect_tr.png" width="270" alt="Worker ant inspection card with role, task, age, energy and health" /> |
| **Garden — living field map** | **Species — with confidence** | **Timeline — with new neighbourhood events** |
| <img src="docs/screenshots/home_en.png" width="270" alt="English Garden screen" /> | <img src="docs/screenshots/species_en.png" width="270" alt="Species sheet" /> | <img src="docs/screenshots/timeline_tr.png" width="270" alt="Timeline" /> |

**Small notes:** occasional true facts about ants. Each notification carries its source and asks nothing of you. Try “Send a sample note” in Settings.

## Install

1. Download `formikarya-v1.4.0.apk` from the [latest release](https://github.com/Edipcm-hash/formikarya/releases/latest).
2. Allow installation from this source if Android asks; install the APK.
3. On first launch Android asks for notification permission. If you decline, the world still runs; only the small notes stay quiet.
4. You may close the app. On your return Formikarya has already caught up with the elapsed time.

**Requirements:** Android 8.0 (API 26) or later. Built against API 36 (Android 16). Building from source needs JDK 21 and Android SDK 36.

## Tests

```text
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest
BUILD SUCCESSFUL

95 tests, 0 failed, 0 skipped (84 JVM + 11 Android instrumentation)
  JVM
    :core:domain      49 tests — model, species catalog, calendar, physiology, nests, pheromones, disease, combat; six nests + rivalry phases and truce-day calculation
    :core:simulation  24 tests — engine, brood flow, queen death/collapse, war, starvation, 180-day run, offline batch; neighbourhood interactions + v1.4 offered food
    :core:data         3 tests — binary codec (v2 neighbourhood fields), exact round-trip, same-future restoration, corrupt input rejected
    :app               8 tests — live route planner (BFS, surface/underground roles, chamber targets) + world geometry (entrance alignment, surface patrol, movement inside real nest bounds, role scales)
  Android instrumentation (API 36 emulator)
    :app               7 tests — Garden, speed controls, colony detail + NestViewer + Neighbour book card, Timeline, Species/trivia, TR↔EN, sample-note button, live world open/colony switch/exit, Neighbour book open/close, zoom controls, two-finger pinch zoom
    :core:data         4 tests — Room checkpoint + journal, advancing a day, corrupt-snapshot recovery, wipe

Android lint (app debug + app release + core:data): 0 errors.
  app: 28 warnings; data: 8 warnings (dependency/plural/icon notes only; includes plural suggestions for new %d strings)
```

Full QA matrix, bugs found/fixed, and offline catch-up evidence from the release APK: [v1.4 QA](docs/qa-v1.4.0.md) · [v1.3 QA (archive)](docs/qa-v1.3.0.md) · [v1.2 QA (archive)](docs/qa-v1.2.0.md) · [v1.1 QA (archive)](docs/qa-v1.1.0.md) · [v1.0 QA (archive)](docs/qa-v1.0.md) (Turkish).

**Verified on an emulator (Android 16, 1080×2340):** debug and release APK install; Garden, Timeline, Species, Settings, colony detail and the living world; six different nests, day/dawn/night, fireflies, real food patches, two-finger pinch zoom, one-finger drag, − / + / fit buttons, focusing a colony chip, tapping an ant for its real role/task/age/energy/health card; **in v1.3 opening the Neighbour book, switching colonies inside it, reading phase/tension/last-contact/scuffle rows, tapping a row to focus its border arc; the colony-detail Neighbour book card; varied tense/calm starting neighbourhoods; and after elapsed offline time first-contact and border-scuffle counts (e.g. `Scuffles: 2`) and phase changes updating in the panel**; war plunder and truce were verified by deterministic simulation tests; instant TR↔EN switching and restoring system bars on exit; Room checkpoint written (tick, seed, CRC); foreground service and both notification channels; sample trivia notification; offline catch-up after `force-stop` (tick 591→1286, 34,798 ms wall-clock delta).

**Not yet measured / missing:** 60 FPS rendering and battery on a real Pixel 10 Pro XL; device time for an 8-hour 3600× offline catch-up; automated pinch-zoom test for the colony-detail `NestViewer` (the living-world pinch zoom is tested automatically); widget and photo mode; scientific calibration and detailed field calibration of the neighbourhood parameters. Full risk list: [architecture](docs/architecture.md#10-açık-riskler).

## Architecture

```
:app          Compose · Material 3 · ViewModel · 20 Hz driver · Service · WorkManager · TR/EN
   │
:core:data    Room · SimulationRepository · SimulationStateCodec (gzip, versioned binary)
   │
:core:simulation   SplitMix64 · SimulationEngine · WorldInitializer · OfflineCatchUp · Fingerprint
   │
:core:domain  Pure Kotlin: species, calendar, environment, physiology, nest, pheromones, disease, combat
```

- **Time:** the engine tick is 180 simulated seconds (3 sim minutes); 480 ticks per day. At 3600× one real second is one simulated hour = 20 ticks. Fractional time is carried in `carrySimSeconds`.
- **Determinism:** the only source of randomness is SplitMix64; the engine never reads the wall clock. Same seed + same tick count = same SHA-256 fingerprint. `WorldInitializer` draws each colony's traits from its species ranges with a seeded RNG.
- **Persistence:** Room stores `simulation_snapshot` (compressed full state), `event_journal` (new events only) and `history_journal` (daily population rows). There is no database write per tick; a full checkpoint is written every 20 seconds or ≥480 ticks in one transaction. On launch, `now - savedAtEpochMs` is processed by `BatchCatchUp`. This is a **checkpoint + journal** model; a fully normalized delta schema is not part of v1.0.
- **Background:** `SimulationService` keeps the process alive with a low-importance ongoing notification (`specialUse` foreground service). `CheckpointWorker` saves a safety-net checkpoint every 15 minutes; `TriviaWorker` sends a note every four hours at most (at least three hours apart) when permitted and enabled.
- **More:** [Architecture](docs/architecture.md) · [Data model](docs/data-model.md) · [Tick algorithm](docs/tick-algorithm.md) · [Species parameters](docs/species-parameters.md).

### Build from source

```powershell
# from the Formicarya folder
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot'
.\gradlew.bat test :core:data:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk

# Signed release (keystore and passwords via environment variables):
# FORMIKARYA_KEYSTORE, FORMIKARYA_KEYSTORE_PASSWORD, FORMIKARYA_KEY_ALIAS, FORMIKARYA_KEY_PASSWORD
.\gradlew.bat :app:assembleRelease
```

## Six real species

| Species | Diet | Worker life (days) | Queen (years) | Egg→worker (days) | Mature colony | Soldiers? |
|:--|:--|:--|:--|:--|:--|:--|
| *Messor barbarus* | Granivore | 180–365 | 15–20 | 42–70 | 8,000–23,000 | Yes (majors) |
| *Camponotus ligniperda* | Honeydew + prey | 365–1,460 | 10–15 | 95–112 | 1,000–6,000 | Yes (majors) |
| *Formica rufa* | Honeydew + prey | 365–1,825 | 20–25 | 42–56 | 100,000–400,000 | No |
| *Lasius niger* | Honeydew + prey | 365–1,095 | 15–30 | 28–42 | 4,000–40,000 | No |
| *Pheidole pallidula* | Omnivore | 120–365 | 8–12 | 28–35 | 600–6,000 | Yes (majors) |
| *Tetramorium caespitum* | Omnivore | 180–365 | 10–15 | 49–56 | 3,000–31,000 | No |

Nest depth, temperature, humidity, aggression, foraging style, diapause, nuptial-flight months, queen egg rates and all source URLs are in the [species document](docs/species-parameters.md) (Turkish). Every cell is marked `[D]` direct/secondary source, `[T]` inferred, `[M]` model assumption.

> **Important:** The original brief's generalisations “worker life 30–180 days” and “queen lays ~1000–2000 eggs per day” do not hold for most of these species. *Formica rufa* workers can live up to five years; a four-digit daily egg count is plausible only for large or multi-queen colonies as a total. Published ranges were kept rather than trimming the biology. Some fields (nest depth, humidity, temperature, aggression) are working ranges/model inferences, not measurements.

## Science, sources and licence

- **App and simulation code:** MIT — [LICENSE](LICENSE).
- **Species parameters:** ranges compiled from AntScout, AntWiki, Wikipedia and Bruder & Gupta (1972); links and confidence marks are in [docs/species-parameters.md](docs/species-parameters.md).
- **Offline notes:** 14 curated notes (species sources) + 2,200 taxonomy/authorship records for 1,100 accepted GBIF species. Data: [GBIF Backbone Taxonomy](https://www.gbif.org/dataset/d7dddbf4-2cf0-4f39-9b2a-bb099caae36c), **CC BY 4.0**. Generator: [tools/build_trivia.py](tools/build_trivia.py). Each note shows its source; the app makes no network calls.
- **“90% realism” is a target, not a verified claim.** Model assumptions, ecological calibration and field validation are still required.

## Known limits

- Food abundance and growth feedbacks are calibrated from model assumptions; long runs can show boom and bust. This is an observational simulation, not an ecological forecast.
- Queen duels are a rare “nest raid” abstraction, not a daily event in real ants.
- **The neighbourhood model is a stylised observational abstraction:** entrance proximity, species aggression, border-scuffle, war-plunder and truce rules are hand-calibrated game rules, not field measurements for each species. Border scuffles reduce real counts; queen duel only appears rarely in large wars.
- v1.3 persistence is checkpoint + journal, not fully normalized delta tables. Codec version 2 reads v1.2 saves with default values for new neighbourhood fields. An 8-hour 3600× catch-up is 576,000 ticks; device duration has not been measured.
- The foreground service runs a 20 Hz loop in the background; Doze/battery behaviour still needs testing on real hardware.
- Ants walking in the living world follow **render-layer visual routes**; those routes do not change the engine's numeric individuals. They are BFS paths over real excavated cells, and role/task determine the target chamber. Role, task, age, energy and health shown when an ant is tapped are read directly from the real individual.
- Widget and photo mode are out of scope for v1.3.
- Low-confidence `[T]`/`[M]` species fields need field/measurement data.

## Project layout

```text
Formicarium/
├── app/                       Android app (Compose, MainActivity, Service, WorkManager, TR/EN resources)
│   └── src/main/assets/trivia.tsv     2,214 offline notes
├── core/
│   ├── domain/                Pure Kotlin model + rules
│   ├── simulation/            Engine, RNG, batch catch-up, world initializer
│   └── data/                  Room + repository + binary codec
├── docs/                      Architecture, data model, tick, species, screenshots, media
├── tools/                     build_trivia.py · make_visuals.py
├── gradlew / gradlew.bat
└── README.md · README.en.md · LICENSE
```

---

**Formikarya** — *watch; do not interfere.* · [Türkçe](README.md)
