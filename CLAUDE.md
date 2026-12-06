# Anyversary: brief for Claude Code

Anyversary is a FOSS Android app for remembering, highlighting and celebrating meaningful moments. A person logs a past date and the app finds the milestones in it (1,000 days, 100 weeks, 10 years, 100 full moons) and celebrates them when they arrive. It only counts **up** from past dates; it is never a countdown app.

## Sources of truth

Read these before changing anything. They win over this file and over the existing code when they disagree.

- [`docs/DECISIONS.md`](docs/DECISIONS.md): every product, copy, design and technical decision, with reasons.
- [`docs/SCREENS.md`](docs/SCREENS.md): screen-by-screen specification with exact copy.
- [`docs/MOTIF-LIBRARY.md`](docs/MOTIF-LIBRARY.md): illustration categories, tags and matching rules.
- [`art/README.md`](art/README.md): palette slots, fixed colours and motion rules for the illustrations in `art/motifs/` (metadata in `art/motifs.json`, motion reference in `art/motion.css`).
- [`docs/claude-code/PHASES.md`](docs/claude-code/PHASES.md): the build phases, one prompt each, with STOP gates.
- `data/`: seed facts with sources, remembrance quotes and the illustration matching test set.

## Product language

Say **moments**, never "events" or "entries": in UI copy, code identifiers, comments and docs. A moment has **milestones**. Owners are "mine", "someone's" or "ours".

## Principles (non-negotiable)

- **On-device only.** No server, account, analytics, crash reporting or network permission. Never add `android.permission.INTERNET`.
- **Minimal dependencies.** Platform SDK, Kotlin stdlib and AndroidX/Jetpack Compose only. The only third-party libraries allowed are `kotlinx-datetime` and `kotlinx-serialization-json` (in `core`) and `kotlinx-coroutines` (declared in `app` now; added to `core` in Phase 2.5). No DI frameworks, navigation libraries, image loaders, Room or anything else; ask before adding any dependency, including test libraries beyond JUnit 4.
- **Ready for Kotlin Multiplatform.** Domain logic lives in `core` with zero Android or JVM-only imports, so it can become KMP `commonMain` with mechanical changes only. Prefer stdlib, `kotlinx-datetime` and `kotlinx-serialization` over `java.*`.
- **FOSS and F-Droid friendly.** GPL-3.0-or-later. No proprietary blobs, no Google Play Services.
- **Respect "Remove animations".** Every animation reads `LocalReducedMotion` (or uses `motionSpec(...)`) and has a still alternative.

## Modules

- `core/`: pure Kotlin/JVM library. Depends only on `kotlinx-datetime` and `kotlinx-serialization-json`.
  - `core.moment`: `Moment` and its parts, and the `MomentRepository` interface (suspend functions plus a listener; no coroutines library).
  - `core.milestone` and `core.counting`: the milestone engine and its pluggable ways of counting.
  - `core.storage`: the moments file (`MomentsFile`, with its shape in `MomentsFileFormat.kt`, on kotlinx-serialization) and `StoredMomentRepository` over any `MomentStore`. Format in `docs/MOMENTS-FILE.md`.
- `app/`: Android app, Jetpack Compose and Material 3 (heavily themed), dark theme only for now. Depends on `core`.
  - `AnyversaryApplication`: holds the app's `MomentRepository` (no DI framework).
  - `data`: `AtomicFileMomentStore`, `LockedMomentRepository` (one call at a time, off the main thread), export and import.
  - `ui/theme`: palette, Fraunces (display and numbers) and Inter (body) type, `LocalReducedMotion`.
  - `ui/navigation`: a sealed `Screen` type and a `Navigator` back stack held in Compose state (no navigation library).
  - `ui/screens`: Home (Timeline and Tiles tabs), Moment, Add a moment, Celebration, Settings.

Versions live in `gradle/libs.versions.toml`. AGP 9 compiles Kotlin itself, so `app` applies only the Compose compiler plugin, not `org.jetbrains.kotlin.android`. minSdk 26.

## Commands

```bash
./gradlew assembleDebug test lint   # what CI runs
./gradlew :core:test                # domain tests only
```

## Working rules

- Work only on the current phase's scope; don't start the next phase.
- Real-world occurrences used by the fact engine (eclipses, Olympic Games) are called calendar occurrences in code, never events, so "moment" is the only word for what people log.
- **STOP gate 1:** when the work builds and all tests pass, show a summary, the file list and anything uncertain, then wait for approval.
- **STOP gate 2:** after approval, make one local commit with the phase's message. Never run `git push`, never create or change remotes, never open a pull request.

## Phase plan

Full prompts are in [`docs/claude-code/PHASES.md`](docs/claude-code/PHASES.md).

- 0 Scaffold and app shell (done)
- 0.5 Import the design handoff
- 1 Milestone engine (core): 1-2-5 cadence, anniversaries, patterns, full moons, calendar rules
- 2 Saving moments: repository, on-device storage, export and import
- 3 Reminders and notifications: daily `AlarmManager` check, heads-ups
- 4 Illustration system: SVG converter, Compose renderer, matcher
- 5 Perspective facts and remembrance quotes
- 6 Screens, in four steps: 6a onboarding and setup, 6b home, 6c a moment, 6d the moment arrives
- Later (not yet): home-screen widgets, animated share export, app-wide settings, Wave 2 illustrations, more fact tables, translations
