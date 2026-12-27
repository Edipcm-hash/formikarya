# Formikarya

**A world that runs on its own.** A living colony simulation of six real ant species that you can watch but cannot control.

[![Version](https://img.shields.io/badge/version-2.0.12-E3AC56?style=flat-square&labelColor=1C231A)](https://github.com/Edipcm-hash/formikarya/releases)
[![Tests](https://img.shields.io/badge/tests-111%20passing-44543A?style=flat-square&labelColor=1C231A)](#tests)

[Türkçe README](README.md) · [Release notes 2.0.12](docs/release-notes-v2.0.12.md) · [QA 2.0.3 (Turkish)](docs/qa-v2.0.3.md) · [2.0 scope contract (Turkish)](docs/formikarya-2.0-kapsam-sozlesmesi.md)

![Formikarya promotional banner](docs/media/banner.png)

## What is in 2.0?

- **A 24-colony new world:** new worlds begin with four colonies from each of six species. Nests occupy 24 sites in a 4×6 constellation over a 1 km² field; every colony has 23 neighbours. v1.4 saves remain readable; their six colonies are kept and the world is completed to 24.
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

Download `formikarya-v2.0.12.apk` from [Releases](https://github.com/Edipcm-hash/formikarya/releases). Android 8.0 (API 26)+. Build from source with JDK 21 and Android SDK 36.

## Tests

```powershell
.\gradlew.bat test :core:data:testDebugUnitTest :app:testDebugUnitTest :core:snapshot:test --console=plain
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
.\gradlew.bat :core:data:connectedDebugAndroidTest --console=plain
.\gradlew.bat :app:lintDebug :core:data:lintDebug --console=plain
```

Latest local run: **99 JVM tests + 12 emulator instrumentation tests, 0 failures; lint 0 errors.** GitHub Actions runs JVM tests, lint and an API 36 emulator job.

## Known limits

The full 2.0 scope contract is **not** complete in this release. See [release notes](docs/release-notes-v2.0.0.md#known-limits-honest-delivery-note) and [QA](docs/qa-v2.0.0.md):

- Nest Lens is a Compose perspective 3D diorama, not a Filament polygonal mesh.
- LOD is mostly at render level; the engine simulates all 24 colonies in detail.
- WorldFrame migration covers the Field home, Atlas, the Journal (timeline + notes) and Settings; the live world, colony detail and Lens still read the mutable world. The design system now lives in a separate `:designsystem` module (theme + tokens); a dedicated tablet/landscape navigation component is still missing.
- The interesting-note pool grew to 122 sourced notes in 2.0.1 (it was 32 in the 2.0.0 APK).
- Macrobenchmark is now included: emulator cold-start **first frame** median is 1,120 ms, which is not the full world-load time. A 20-second emulator run with a software GPU averaged ~41.2 FPS at p50 44 ms, still missing the 60 FPS target. Details: [Macrobenchmark](docs/macrobenchmark-v2.0.6.md), [performance measurement (Turkish)](docs/performance-v2.0.5.md). The world took 30–40 s to become ready on the emulator; that duration is not measured.
- Upgrading a v1.4 save to 24 colonies is covered by a real v1.4.0 codec-v2 snapshot fixture test.
- Widget, PNG export, clip recording, keyboard shortcuts and extra species are deferred to 2.1.

## APK

`artifacts/formikarya-v2.0.12.apk` · 14,159,017 bytes

SHA-256: `a236d1e21a2dc3e2ae9617157dfc0f127e8ec7f96daab88a3f2f081de14e4539`

Package `com.formicarium.app` · versionName `2.0.12` · versionCode `18` · minSdk 26 · targetSdk 36 · APK Signature Scheme v2. The 2.0.0 build remains under [previous releases](https://github.com/Edipcm-hash/formikarya/releases/tag/v2.0.0).

## License

MIT — [LICENSE](LICENSE).
