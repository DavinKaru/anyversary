# Anyversary: brief for Claude Code

Anyversary is a FOSS app for Android and iOS for remembering, highlighting and celebrating meaningful moments. A person logs a past date and the app finds the milestones in it (1,000 days, 100 weeks, 10 years, 100 full moons) and celebrates them when they arrive. It only counts **up** from past dates; it is never a countdown app. It is built with Kotlin Multiplatform and Compose Multiplatform: the engine, storage, facts, illustrations and all UI are shared.

## Sources of truth

Read these before changing anything. They win over this file and over the existing code when they disagree.

- [`docs/DECISIONS.md`](docs/DECISIONS.md): every product, copy, design and technical decision, with reasons.
- [`docs/SCREENS.md`](docs/SCREENS.md): screen-by-screen specification with exact copy.
- [`docs/MOTIF-LIBRARY.md`](docs/MOTIF-LIBRARY.md): illustration categories, tags and matching rules.
- [`art/README.md`](art/README.md): palette slots, fixed colours and motion rules for the illustrations in `art/motifs/` (metadata in `art/motifs.json`, motion reference in `art/motion.css`).
- [`docs/MOMENTS-FILE.md`](docs/MOMENTS-FILE.md): the moments file format.
- [`docs/NOTIFICATION-WORDING.md`](docs/NOTIFICATION-WORDING.md): every notification template with examples. Generated from the code; `NotificationWordingSheetTest` fails when it's out of date and writes the fresh sheet to `core/build/`.
- [`docs/claude-code/PHASES.md`](docs/claude-code/PHASES.md): the build phases, one prompt each, with STOP gates.
- `data/`: seed facts with sources, remembrance quotes and the illustration matching test set.

## Product language

Say **moments**, never "events" or "entries": in UI copy, code identifiers, comments and docs. A moment has **milestones**. Owners are "mine", "someone's" or "ours".

## Principles (non-negotiable)

- **On-device only.** No server, account, analytics, crash reporting, network calls, Android `INTERNET` permission or iOS network entitlement.
- **Approved dependencies only:** Kotlin Multiplatform, Compose Multiplatform (including its resources library), the AndroidX the Android entry point needs, `kotlinx-datetime`, `kotlinx-serialization` and `kotlinx-coroutines`. No DI frameworks, navigation libraries, image loaders, databases or anything else; ask before adding any dependency, including test libraries beyond `kotlin.test`.
- **Shared code stays shared.** `commonMain` must not use JVM-, Android- or Apple-only APIs. Platform code goes in `androidMain` / `iosMain` behind a small interface or `expect`/`actual` (see "Platform seams").
- **FOSS and F-Droid friendly.** Code: MPL-2.0. Illustrations in `art/`: CC0 1.0. Fonts: SIL OFL 1.1. No proprietary blobs, no Google Play Services.
- **Respect reduced motion.** Every animation reads `LocalReducedMotion` (or uses `motionSpec(...)`) and has a still alternative. It follows Android's "Remove animations" and iOS's "Reduce Motion".

## Modules

- `core/`: Kotlin Multiplatform library (Android, `iosArm64`, `iosSimulatorArm64`). The domain.
  - `commonMain`:
    - `core.moment`: `Moment` and its parts, and the `MomentRepository` interface (suspend functions plus a listener).
    - `core.milestone` and `core.counting`: the milestone engine and its pluggable ways of counting.
    - `core.storage`: the moments file (`MomentsFile`, its shape in `MomentsFileFormat.kt`, on kotlinx-serialization) and `StoredMomentRepository` over any `MomentStore`.
    - `core.reminder`: which notifications to show and when (`ReminderPlanner`), their wording (`MomentWording`) and the saved reminder state.
  - `androidMain`: `AtomicFileMomentStore`. `iosMain`: `FileMomentStore`.
  - Tests: `commonTest` (`kotlin.test`, runs on the JVM and the iOS simulator), `androidHostTest` (JVM-only checks against repository files), `iosTest` (the iOS file store).
- `composeApp/`: Kotlin Multiplatform library with the shared UI (Compose Multiplatform), built as the `ComposeApp` framework for iOS.
  - `commonMain`:
    - `App.kt`: `App(services)` and `AppServices`, which each platform builds once (no DI framework).
    - `data`: `LockedMomentRepository` (one call at a time, off the main thread) and the file-picker seam.
    - `reminders`: `Reminders`, which keeps each platform's notifications in step with the moments, and the `NotificationPlatform` seam.
    - `debug`: the reminder test screen (`ReminderTestTools`, `ReminderTestApp`). Debug builds only: opened from `androidApp/src/debug` ("Anyversary tests" launcher icon) and from `#if DEBUG` Swift on iOS (shake).
    - `ui/theme`: palette, Fraunces (display and numbers) and Inter (body), `LocalReducedMotion`.
    - `ui/navigation`: a sealed `Screen` type and a `Navigator` back stack held in Compose state (no navigation library).
    - `ui/screens`: Home (Timeline and Tiles tabs), Moment, Add a moment, Celebration, Settings.
  - `commonMain/composeResources`: fonts (licences in `fonts/`) and all UI strings.
  - `androidMain` / `iosMain`: the platform side of each seam. `iosMain/MainViewController.kt` is the iOS entry point.
- `androidApp/`: the Android application: `MainActivity`, `AnyversaryApplication`, manifest, launcher icon, backup rules. AGP 9 doesn't allow an Android application inside a multiplatform module, so it is its own module.
- `iosApp/`: the Xcode project that hosts the shared UI (`ComposeUIViewController`). Its "Compile Kotlin Framework" build phase runs Gradle.

Versions live in `gradle/libs.versions.toml`. Android minSdk 26, compileSdk 37.2. iOS 15 or later: Compose Multiplatform 1.13 supports iOS 14, but Xcode 27 only builds for iOS 15 and up.

## Platform seams

Shared code talks to the platform only through these. Add a new seam the same way: an interface or `expect` declaration in `commonMain`, one implementation per platform.

| Seam | Common side | Android | iOS |
|---|---|---|---|
| Moments file | `MomentStore` (core) | `AtomicFileMomentStore`, app files folder | `FileMomentStore`, Application Support, excluded from backup |
| Reduced motion | `rememberSystemReducedMotion()` | animator duration scale | Reduce Motion |
| System back | `PlatformBackHandler` | back button and gesture | none (screens have a Back button) |
| Export / import | `rememberMomentsFilePicker()` | Storage Access Framework | not built yet (buttons hidden) |
| Notifications | `NotificationPlatform` (composeApp), driven by `Reminders` | one inexact daily `AlarmManager` check, re-armed by `RearmReceiver` | rolling window of up to 60 scheduled `UNUserNotificationCenter` requests |
| Share sheet, haptics | to come in Phase 6d, as `AppServices` properties | | |

## Commands

```bash
./gradlew check                                     # all tests (JVM, plus the iOS simulator on a Mac) and Android lint
./gradlew :androidApp:assembleDebug                 # the Android app
./gradlew :core:iosSimulatorArm64Test               # shared tests on the iOS simulator
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64   # the iOS framework
open iosApp/iosApp.xcodeproj                        # then run the iosApp scheme on a simulator
```

## Working rules

- Work only on the current phase's scope; don't start the next phase.
- Every source file (Kotlin, Gradle scripts, Swift, shell) starts with the MPL-2.0 header (Exhibit A). `scripts/check-mpl-headers.sh` checks it, and CI runs it.
- Real-world occurrences used by the fact engine (eclipses, Olympic Games) are called calendar occurrences in code, never events, so "moment" is the only word for what people log.
- **STOP gate 1:** when everything builds and all tests pass on both platforms, show a summary, the file list, the dependency list if it changed, and anything uncertain, then wait for approval.
- **STOP gate 2:** after approval, make one local commit with the phase's message (or give the commands if the sandbox can't write to `.git`). Never run `git push`, never create or change remotes, never open a pull request.

## Phase plan

Full prompts are in [`docs/claude-code/PHASES.md`](docs/claude-code/PHASES.md).

- 0 Scaffold and app shell (done)
- 0.5 Import the design handoff (done)
- 1 Milestone engine (core): 1-2-5 cadence, anniversaries, patterns, full moons, calendar rules (done)
- 2 Saving moments: repository, on-device storage, export and import (done)
- 2.5 Go multiplatform: Kotlin Multiplatform and Compose Multiplatform, Android and iOS (done)
- 3 Reminders and notifications on both platforms: shared scheduling, Android daily check, iOS rolling window
- 4 Illustration system: SVG converter, Compose renderer, matcher
- 5 Perspective facts and remembrance quotes
- 6 Screens, in five steps: 6a onboarding and setup, 6b home, 6c a moment, 6d the moment arrives, 6e app settings, backup and restore (including iOS export and import)
- 7 Platform polish and release preparation (no submission)
- Later (not yet): home-screen widgets, animated share export, app-wide settings, Wave 2 illustrations, more fact tables, translations
