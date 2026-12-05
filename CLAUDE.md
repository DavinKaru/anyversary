# Anyversary: brief for Claude Code

Anyversary is a FOSS Android app for remembering, highlighting and celebrating meaningful moments. A person logs a past date and the app finds the milestones in it (1,000 days, 100 weeks, 10 years, 100 full moons) and celebrates them when they arrive. It only counts **up** from past dates; it is never a countdown app.

## Product language

Say **moments**, never "events" or "entries": in UI copy, code identifiers, comments and docs. A moment has **milestones**. Owners are "mine", "someone's" or "ours".

## Principles (non-negotiable)

- **On-device only.** No server, account, analytics, crash reporting or network permission. Never add `android.permission.INTERNET`.
- **Minimal dependencies.** Platform SDK, Kotlin stdlib and AndroidX/Jetpack Compose only. The single third-party library allowed is `org.jetbrains.kotlinx:kotlinx-datetime` (in `core`). No DI frameworks, navigation libraries, image loaders, Room or anything else; ask before adding any dependency, including test libraries beyond JUnit 4.
- **Ready for Kotlin Multiplatform.** Domain logic lives in `core` with zero Android or JVM-only imports, so it can become KMP `commonMain` with mechanical changes only. Prefer `kotlinx-datetime` and stdlib over `java.*`.
- **FOSS and F-Droid friendly.** GPL-3.0-or-later. No proprietary blobs, no Google Play Services.
- **Respect "Remove animations".** Every animation reads `LocalReducedMotion` (or uses `motionSpec(...)`) and has a still alternative.

## Modules

- `core/`: pure Kotlin/JVM library. Domain types in `core.moment` (`Moment`, `MomentKind`, `Owner`, `CountingUnit`, `HeadsUp`, `MomentColour`) and `core.milestone` (`Milestone`, `MilestoneEngine`). Depends only on `kotlinx-datetime`.
- `app/`: Android app, Jetpack Compose and Material 3 (heavily themed), dark theme only for now. Depends on `core`.
  - `ui/theme`: palette, Fraunces (display and numbers) and Inter (body) type, `LocalReducedMotion`.
  - `ui/navigation`: a sealed `Screen` type and a `Navigator` back stack held in Compose state (no navigation library).
  - `ui/screens`: Home (Timeline and Tiles tabs), Moment, Add a moment, Celebration, Settings.

Versions live in `gradle/libs.versions.toml`. AGP 9 compiles Kotlin itself, so `app` applies only the Compose compiler plugin, not `org.jetbrains.kotlin.android`. minSdk 26.

## Commands

```bash
./gradlew assembleDebug test lint   # what CI runs
./gradlew :core:test                # domain tests only
```

## Phase plan

0. Scaffold and app shell (done)
1. Milestone engine and tests (`MilestoneEngine` implementation in `core`)
2. Storage
3. Notifications
4. UI screens
5. Widgets and share cards
