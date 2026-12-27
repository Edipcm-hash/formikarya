# Formikarya

**A world that runs on its own.** A real-time colony simulation of six real ant species that you cannot interfere with — only observe, closely.

[![Version](https://img.shields.io/badge/version-1.1.0-E3AC56?style=flat-square&labelColor=1C231A)](https://github.com/Edipcm-hash/formikarya/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20%C2%B7%20API%2026%2B-44543A?style=flat-square&labelColor=1C231A)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-B56243?style=flat-square&labelColor=1C231A)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-E3AC56?style=flat-square&labelColor=1C231A)](#architecture)
[![Tests](https://img.shields.io/badge/tests-81%20passing-44543A?style=flat-square&labelColor=1C231A)](#tests)
[![License](https://img.shields.io/badge/license-MIT-E3AC56?style=flat-square&labelColor=1C231A)](LICENSE)

[Türkçe README](README.md) · [All screenshots](docs/screenshots) · [Architecture](docs/architecture.md) · [Species parameters](docs/species-parameters.md) · [QA report v1.1 (Turkish)](docs/qa-v1.1.0.md) · [Release notes](docs/release-notes-v1.1.0.md)

![Formikarya promotional banner](docs/media/banner.png)

> **Formikarya is not a game.** You cannot add food, found a colony, start a war or replace a queen. You can only watch, choose a language, change the speed of time, zoom into the nest cutaway, and **watch the colony on a live full-screen stage**. The world keeps running while you are away.

## Why Formikarya?

- **Real-time, yet gentle.** A driver wakes 20 times a second to advance the engine, while the screen renders at 60 FPS on its own rhythm. Observation speeds: 1×, 60× and 3600×.
- **Time survives a closed app.** When you return, elapsed real time is converted into simulation time and the same deterministic ticks are applied in batches. No estimates; the same engine runs.
- **Six real species.** *Messor barbarus, Camponotus ligniperda, Formica rufa, Lasius niger, Pheidole pallidula, Tetramorium caespitum* — each with its own diet, life spans, temperature window, nest, nuptial-flight season and temperament.
- **Real nests.** Every colony owns a 200×120 grid of excavated tunnels, queen/brood chambers, a food store and a midden. Workers dig new cells day by day; temperature and humidity vary cell by cell.
- **Live full-screen observation (v1.1).** Open it from the “Watch live in full screen” button on the Garden or on a colony sheet. The sky follows the simulated hour and weather with a sun or moon, stars, hills and grass. Foragers patrol the surface around the nest entrance while the queen and traced ants walk between real chambers below. Drag sideways to travel through the nest; switch between all six colonies from the bottom strip. There are no controls except leaving.
- **Exact population, traced individuals.** Population is kept precisely as cohort counts. Every queen is a real individual; up to 48 workers are shown as a “traced sample” with age, energy, task and position. This avoids simulating a hundred thousand moving sprites, without making the observation shallow.
- **Hunger, disease, warfare, a queen duel.** Stress, protein debt, fungal/mite outbreaks, waste load, adaptive soldier production, territorial fights, orphaning and colony collapse are modelled by explicit rules.
- **Offline science.** **2,214 offline notes** ship inside the app: 14 curated species notes + 2,200 GBIF Backbone records for 1,100 accepted ant species. Every fact carries its source. No network request is ever made.
- **Two languages, instant switch.** Every screen, event log, notification, species sheet and note exists in Turkish and English. The language changes immediately in Settings; the colony does not notice.
- **Local and private.** The world lives only on your device. No accounts, no servers, no ads, no network permission.

## Screenshots

| Live full-screen observation — Turkish | Live full-screen observation — English | Nest cutaway — drag & pinch |
|:--:|:--:|:--:|
| <img src="docs/screenshots/live_tr.png" width="270" alt="Turkish live full-screen observation" /> | <img src="docs/screenshots/live_en.png" width="270" alt="English live full-screen observation" /> | <img src="docs/screenshots/detail_en.png" width="270" alt="Nest cutaway" /> |
| **Garden — living field map** | **Colonies** | **Species — with confidence** |
| <img src="docs/screenshots/home_en.png" width="270" alt="English Garden screen" /> | <img src="docs/screenshots/colonies_en.png" width="270" alt="Colony cards" /> | <img src="docs/screenshots/species_en.png" width="270" alt="Species sheet" /> |
| **Timeline** | **Settings** | **A small note** |
| <img src="docs/screenshots/timeline_tr.png" width="270" alt="Timeline" /> | <img src="docs/screenshots/settings_en.png" width="270" alt="Settings" /> | <img src="docs/screenshots/notif_tr.png" width="270" alt="A small note notification" /> |

**Small notes:** occasional true facts about ants. Each notification carries its source and asks nothing of you. Try “Send a sample note” in Settings.

## Install

1. Download `formikarya-v1.1.0.apk` from the [latest release](https://github.com/Edipcm-hash/formikarya/releases/latest).
2. Allow installation from this source if Android asks; install the APK.
3. On first launch Android asks for notification permission. If you decline, the world still runs; only the small notes stay quiet.
4. You may close the app. On your return Formikarya has already caught up with the elapsed time.

**Requirements:** Android 8.0 (API 26) or later. Built against API 36 (Android 16). Building from source needs JDK 21 and Android SDK 36.

## Tests

```text
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest
BUILD SUCCESSFUL

81 tests, 0 failed, 0 skipped (71 JVM + 10 Android instrumentation)
  JVM
    :core:domain      44 tests — model, species catalog, calendar, physiology, nest, pheromones, disease, combat
    :core:simulation  20 tests — engine, brood flow, queen death/collapse, war, starvation, 180-day run, offline batch
    :core:data         3 tests — binary codec, exact round-trip, same-future restoration, corrupt input rejected
    :app               4 tests — live route planner: BFS paths on excavated cells, surface/underground roles, different chamber targets
  Android instrumentation (API 36 emulator)
    :app               6 tests — Garden, speed controls, colony detail + NestViewer, Timeline, Species/trivia, TR↔EN, sample-note button, live view open/switch/exit
    :core:data         4 tests — Room checkpoint + journal, advancing a day, corrupt-snapshot recovery, wipe

Android lint (app debug + app release + core:data): 0 errors.
  app: 26 warnings; data: 8 warnings (dependency-update hints, plural suggestions, one icon-folder note)
```

Full QA matrix, bugs found/fixed, and offline catch-up evidence from the release APK: [v1.1 QA](docs/qa-v1.1.0.md) · [v1.0 QA (archive)](docs/qa-v1.0.md) (Turkish).

**Verified on an emulator (Android 16, 1080×2340):** debug and release APK install; Garden, Timeline, Species, Settings, colony detail and live full-screen observation; real nest rendering; live day/night sky, walking individuals, sideways drag, switching all six colonies and restoring system bars on exit; instant TR↔EN switching; Room checkpoint written (tick, seed, CRC); foreground service and both notification channels; sample trivia notification; offline catch-up after `force-stop` (tick 591→1286, 34,798 ms wall-clock delta).

**Not yet measured / missing:** 60 FPS rendering and battery on a real Pixel 10 Pro XL; device time for an 8-hour 3600× offline catch-up; automated pinch-zoom gesture test (code and reset button exist); widget and photo mode; scientific calibration. Full risk list: [architecture](docs/architecture.md#10-açık-riskler).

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
- v1.0 persistence is checkpoint + journal, not fully normalized delta tables. An 8-hour 3600× catch-up is 576,000 ticks; device duration has not been measured.
- The foreground service runs a 20 Hz loop in the background; Doze/battery behaviour still needs testing on real hardware.
- Ants walking in the live view follow **render-layer visual routes**; those routes do not change the engine's numeric individuals. They are BFS paths over real excavated cells, and role/task determine the target chamber.
- Widget and photo mode are out of scope for v1.0.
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
