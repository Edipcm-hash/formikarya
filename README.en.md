# Formikarya

**A world that runs on its own.** A living colony simulation of six real ant species that you can watch but cannot control.

[![Version](https://img.shields.io/badge/version-2.0.0-E3AC56?style=flat-square&labelColor=1C231A)](https://github.com/Edipcm-hash/formikarya/releases)
[![Tests](https://img.shields.io/badge/tests-108%20passing-44543A?style=flat-square&labelColor=1C231A)](#tests)

[Türkçe README](README.md) · [Release notes 2.0](docs/release-notes-v2.0.0.md) · [QA 2.0 (Turkish)](docs/qa-v2.0.0.md) · [2.0 scope contract (Turkish)](docs/formikarya-2.0-kapsam-sozlesmesi.md)

![Formikarya promotional banner](docs/media/banner.png)

## What is in 2.0?

- **A 24-colony new world:** new worlds begin with four colonies from each of six species. Nests occupy 24 sites in a 4×6 constellation over a 1 km² field; every colony has 23 neighbours. v1.4 saves remain readable and keep their six-colony world.
- **Field · Atlas · Journal · Settings:** Field is the live observation space; Atlas lists the 24 colonies and species dossiers; Journal holds the diary timeline and sourced notes. Full Turkish/English interface.
- **Ecosystem:** one weather model with its own RNG stream; rain, drought, heatwave, cold snap and snow. Diapause and truces, rain-triggered nuptial flights, aphid farms only for Lasius/Formica, queen succession and food spoilage.
- **WorldFrame + command queue:** the engine publishes an immutable world frame on every change; external feeding goes through `WorldCommand.OfferFood`. Some legacy screens still read the live world; migration is incomplete.
- **Feeding 2.0:** at most three offerings per simulation day with a quota HUD and limit message. The **Safe observation** setting locks field feeding completely.
- **Nest Lens:** long-press a nest for a perspective 3D diorama: drag to orbit, pinch to zoom/rotate, reset, live sampled ants. This is not a Filament mesh.
- **Cinematic director:** event-scored shots, smooth camera, four-second subtitles, tap to exit.
- **Layered sound:** wind, rain, dawn birds, nest soil and crickets crossfaded over two seconds by weather, hour and zoom.
- **Follow camera, photo mode, category filters, pheromone heatmap, “while you were away” summary.** The tick loop pauses in background, checkpoints, and catches up on return.
- **Safe persistence:** codec v3 stores the new ecosystem fields; v1/v2 readers remain. Room’s destructive fallback was removed.

## Install

Download `formikarya-v2.0.0.apk` from [Releases](https://github.com/Edipcm-hash/formikarya/releases). Android 8.0 (API 26)+. Build from source with JDK 21 and Android SDK 36.

## Tests

```powershell
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest :core:snapshot:test --console=plain
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
.\gradlew.bat :core:data:connectedDebugAndroidTest --console=plain
.\gradlew.bat :app:lintDebug :core:data:lintDebug --console=plain
```

Latest local run: **97 JVM tests + 11 emulator instrumentation tests, 0 failures; lint 0 errors.** GitHub Actions runs JVM tests, lint and an API 36 emulator job.

## Known limits

The full 2.0 scope contract is **not** complete in this release. See [release notes](docs/release-notes-v2.0.0.md#known-limits-honest-delivery-note) and [QA](docs/qa-v2.0.0.md):

- Nest Lens is a Compose perspective 3D diorama, not a Filament polygonal mesh.
- LOD is mostly at render level; the engine simulates all 24 colonies in detail.
- WorldFrame migration, a separate design-system module and tablet layouts are incomplete.
- The interesting-note pool is 32, not 120–150.
- No Macrobenchmark, FPS/battery measurement or real v1.4 snapshot fixtures; first launch took 30–40 s on the emulator.
- Upgraded v1.4 saves remain at six colonies.
- Widget, PNG export, clip recording, keyboard shortcuts and extra species are deferred to 2.1.

## APK

`artifacts/formikarya-v2.0.0.apk` · 14,133,078 bytes

SHA-256: `afe0297e263e16d517eb43ca07e2db0084c63df53357c0e3f2fb7f6355720027`

Package `com.formicarium.app` · versionName `2.0.0` · versionCode `6` · minSdk 26 · targetSdk 36 · APK Signature Scheme v2.

## License

MIT — [LICENSE](LICENSE).
