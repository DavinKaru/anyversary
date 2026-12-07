# Anyversary — Claude Code build phases (v2.1: Android + iOS at launch)

Paste **one phase at a time** into Claude Code, in order. Each prompt is standalone. Do not start a phase until the previous one is reviewed and committed. Phases 0–2.5 are done. v2.1 updates: kotlinx-coroutines approved, module layout as built (`core`, `composeApp`, `androidApp`, `iosApp`), iOS minimum 15, licence settled (MPL-2.0 code, CC0 illustrations), app settings and iOS export/import added to Phase 6, and a doc refresh before Phase 6.

---

## Ground rules (included in every prompt)

> **Ground rules.** You are working in the Anyversary repository: a Kotlin Multiplatform app for Android and iOS: a shared `core` module, a Compose Multiplatform `composeApp` module, an `androidApp` module holding the Android entry point, and an `iosApp` Xcode project (iOS 15+). Code is MPL-2.0; illustrations are CC0. Read `CLAUDE.md`, `docs/DECISIONS.md` and `docs/SCREENS.md` before changing anything; they are the source of truth. The product language is **moments**, never "events" or "entries".
> - On-device only: no internet permission or entitlement, no network calls, no analytics, no accounts.
> - Approved dependencies only: Kotlin Multiplatform, Compose Multiplatform (including its resources library), AndroidX needed by the Android entry point, `kotlinx-datetime`, `kotlinx-serialization`, `kotlinx-coroutines`. Anything else: **stop and ask**.
> - Shared code (`commonMain`) must not use JVM-, Android- or Apple-only APIs. Platform code goes in `androidMain` / `iosMain` behind small interfaces or `expect`/`actual`.
> - Work only on this phase's scope. Do not start the next phase.
> - **STOP gate 1:** when everything builds and all tests pass on both platforms, show a summary, the file list, the full dependency list if it changed, and anything you were unsure about. Wait for approval.
> - **STOP gate 2:** after approval, make one local commit with the message given (or give me the commands if your sandbox can't write to `.git`). **Never run `git push`, never create or change remotes, never open a pull request.**

---

## Phase 2.5 — Go multiplatform ✅ (done; kept for reference)

**Ground rules:** as above (some modules below don't exist yet; you're creating them).

Context: the app was scaffolded Android-only (`app` + pure-Kotlin `core`). We're launching on Android and iOS together using Kotlin Multiplatform and Compose Multiplatform, sharing the engine, storage, facts, illustrations and all UI.

1. **`core` → Kotlin Multiplatform library.** Targets: Android, `iosArm64`, `iosSimulatorArm64`. Move code to `commonMain`, tests to `commonTest` using `kotlin.test`. Fix anything that was JVM-only. All existing tests must still pass, on JVM/Android and on the iOS simulator target.
2. **UI → `composeApp`** (Compose Multiplatform). Move the theme, typography, tokens, placeholder screens and state-based navigation into `commonMain`. Android entry point (`MainActivity`) in `androidMain`. Delete the old `app` module once everything has moved. Keep the application ID `io.github.davinkaru.anyversary`.
3. **Fonts:** move Fraunces and Inter into Compose Multiplatform resources; keep the OFL licence files.
4. **`iosApp`:** an Xcode project that hosts the shared UI (`ComposeUIViewController`), bundle ID `io.github.davinkaru.anyversary`, minimum iOS version the latest stable Compose Multiplatform supports (state which). No signing or provisioning setup; no network entitlements.
5. **Platform seams** (interfaces in common, implementations per platform):
   - `MomentStore` (file read/write with atomic replace): Android app files dir; iOS Application Support.
   - Reduced motion: Android's animator duration scale / "Remove animations"; iOS "Reduce Motion".
   - Leave notifications, share sheet and haptics for later phases, but note where they'll plug in.
6. **Storage from Phase 2:** keep the JSON model and encoding in `core` with `kotlinx-serialization`; only file access is platform-specific.
7. **CI:** keep the Android job; add a macOS job that builds the iOS framework and runs the iOS simulator tests. No signing.
8. **Docs:** update `CLAUDE.md` (module layout, platform-seam rule) and replace `docs/claude-code/PHASES.md` with this file.
9. **Remove the time-machine button** from the home shell while you're there (it was removed from the design; see `docs/DECISIONS.md` §3); the bottom bar is one full-width "Add a moment" button.

Verify: `./gradlew check` green; tell me exactly how to open and run `iosApp` on the simulator so I can confirm it launches on my Mac. Do not change the licence.

STOP gate 1, then commit: `build: move to Kotlin Multiplatform and Compose Multiplatform (Android + iOS)`.

---

## Phase 3 — Reminders and notifications (both platforms)

**Ground rules:** as above.

Implement `docs/DECISIONS.md` § "Notifications".

- **Shared (`core`):** a pure function that, given all moments, settings (delivery time, heads-up per moment) and "now", returns the upcoming notifications in order: Big milestones on the day (merged per moment per day) and heads-ups (a day or a week before, Big only). Copy from `docs/SCREENS.md` § 4.1, built with the sentence rules (never guess pronouns; remembrance copy is quiet).
- **Android:** one daily check at the delivery time using `AlarmManager` (inexact, allow-while-idle; no exact-alarm permission). Re-arm after reboot, time change and time-zone change.
- **iOS:** iOS has no reliable daily background check, so **pre-schedule** the next notifications with `UNUserNotificationCenter` as a rolling window (stay under the system's 64 pending limit; use up to ~60). Refresh the window on app launch, on returning to the foreground, whenever moments change, and on time-zone change.
- **Both:** rebuild the milestone engine when the device time zone changes (full-moon dates depend on it). Record unseen celebrations so they wait for the next app open. Ask for notification permission only right after "Add to my timeline" on the first moment. Tapping a notification opens the right screen (a placeholder is fine until Phase 6).

Tests: the shared scheduling function (ordering, merging, heads-up timing, the 60-item window, time-zone change).

STOP gate 1, then commit: `feat: milestone notifications on Android and iOS`.

---

## Phase 4 — Illustration system

**Ground rules:** as above.

Read `art/README.md` and `docs/MOTIF-LIBRARY.md`.
1. **Converter:** a small JVM build tool (Gradle task, no third-party libraries) that turns `art/motifs/*.svg` into one compact data file in shared resources (shapes, palette slots, moving parts with primitive, delay and pivot). Allow `#fff`/`#000` only inside `<mask>`/`<clipPath>`. Fail the build on unknown colours, missing or duplicate ids, or motion on a `quiet` illustration.
2. **Renderer** (`composeApp` common): draws an illustration at any size, fills slots from a moment colour in normal / poster / dim mode (formulas in `art/README.md`), plays the motion primitives with the timings in `art/motion.css`. A `still` flag and the platform reduced-motion seam freeze it.
3. **Matcher** (`core`): normalise text (lowercase, simple stemming), match words and two-word phrases against tags, phrases and exclusions, weight exact phrase > keyword > synonym, multiply by kind leaning, tie-break by specificity, fall back to the kind default below a confidence threshold, return the top five. Remembrance only ever returns `quiet` illustrations.
4. **Test set:** run `data/matching-test-set.csv` as a shared unit test; report accuracy and every miss (`QUIET_ANY` = any quiet illustration).

Check rendering on both an Android emulator and the iOS simulator (a debug screen listing all 64 is fine).

STOP gate 1, then commit: `feat: illustration converter, renderer and matcher`.

---

## Phase 5 — Perspective facts and remembrance quotes

**Ground rules:** as above.

Implement `docs/DECISIONS.md` § "Perspective: the fact engine" in `core` using `data/facts-seed.json` and `data/quotes.json`:
- Three families (rate, calendar, spotlight), each fact with a valid duration range, rounding rule, locale units and a Wikipedia source. Deck per moment: strong opener (spotlight or calendar) first, then the rest, looping forever.
- **Complete the calendar tables** (total solar eclipses; Olympic Games with closing dates) from the cited Wikipedia pages. List every value you add with its source line so I can verify it. Do not invent values. In code these are *calendar occurrences*, never "events".
- Enforce the banned framings; nothing for remembrance moments.
- Quotes rotate so the same quote doesn't repeat for the same moment each year.
- Links open in the system browser on each platform (platform seam).

Tests: the example facts in `docs/SCREENS.md` produce the same numbers ("about 15,500" ISS orbits for 1,000 days; "nearly 2,000" tides; "five times" Mercury for 448 days).

STOP gate 1, then commit: `feat: perspective fact engine and remembrance quotes`.

---

## Phase 6 — Screens (shared UI)

**Ground rules:** as above.

**Before starting, make sure `docs/SCREENS.md` and `docs/DECISIONS.md` are the latest versions I've given you** (the design changed after the handoff: settings flow, fog bottom bar, "Today" marker, quotes wording, accessibility audit). Ask me if unsure.

Build `docs/SCREENS.md` in shared Compose code, in five steps, **each with its own STOP gates and commit.** Wire to the real engines. Use the tokens, type and components exactly as specified.

Platform seams to add as you go: share sheet (Android intent / iOS share sheet), haptics, notification permission prompt, opening links, rendering the share card to PNG.

**Frosted header and bottom bar:** use real background blur where the platform supports it; elsewhere fall back to a more opaque surface (about 90%) with no blur. Edge fades on the timeline work everywhere.

- **6a — Onboarding and setup:** §0, §0b, §1 (all kind variants, remembrance quote step, colour tinting, live illustration match, reveal). Commit: `feat(ui): onboarding and add-a-moment flow`.
- **6b — Home:** §2 Timeline and Tiles with remembered tab. Commit: `feat(ui): timeline and tiles`.
- **6c — A moment:** §3 moment card deck, settings, illustration picker (and quiet version). Commit: `feat(ui): moment card, settings and illustration picker`.
- **6d — The moment arrives:** §4 celebration, share card, remembrance day, notification taps opening the right screen. Commit: `feat(ui): celebration, sharing and remembrance day`.
- **6e — App settings:** the Settings flow in `docs/SCREENS.md` (reminders, motion and display with Follow my phone / Gentle / Still and Higher contrast, perspective facts, back up and restore, delete-all confirmation with a 10-second Undo, about). Includes **export and import on iOS** (document picker and share sheet behind the existing platform seam); iOS has no backup at all, so this must work before release. Commit: `feat(ui): app settings, backup and restore`.

Every step: check on both the Android emulator and the iOS simulator. Accessibility: TalkBack and VoiceOver labels and order, 44 dp/pt targets, 4.5:1 contrast, reduced motion respected.

---

## Phase 7 — Platform polish and release preparation

**Ground rules:** as above.

The licence is settled (MPL-2.0 code, CC0 illustrations). Check every source file carries the MPL-2.0 notice if we've adopted per-file headers, and that store listings name the licences correctly.

- **iOS feel:** edge-swipe back everywhere, safe areas and the Dynamic Island, keyboard handling, Dynamic Type, haptics, share sheet, app icon set, launch screen.
- **Android feel:** predictive back, edge-to-edge, themed icon, Material You off by default (brand palette) with system theming as a setting only if `DECISIONS.md` says so.
- **Store preparation (no submission):**
  - App Store: privacy details ("Data Not Collected"), screenshots list, description draft, review notes; TestFlight steps for me.
  - F-Droid: `fastlane/metadata` descriptions and screenshots structure; reproducible-build notes; confirm no proprietary dependencies.
- **Final checks:** no network permission/entitlement on either platform; reduced motion everywhere; remembrance never animates or celebrates.

STOP gate 1, then commit: `chore: platform polish and store preparation`. I'll handle signing, submission and pushing.

---

## Later (not yet)
Home-screen widgets (Glance on Android, WidgetKit/SwiftUI on iOS, still frames), animated share export, app-wide settings screen (not designed yet), Wave 2 illustrations, more fact tables, translations.
