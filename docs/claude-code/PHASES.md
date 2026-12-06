# Anyversary — Claude Code build phases

Paste **one phase at a time** into Claude Code, in order. Each prompt is standalone. Do not start a phase until the previous one is reviewed and committed.

---

## Rules for every phase (included in each prompt)

> **Ground rules.** You are working in the Anyversary Android repository (Kotlin, Jetpack Compose; a pure-Kotlin `core` module and an `app` module). Read `CLAUDE.md`, `docs/DECISIONS.md` and `docs/SCREENS.md` before changing anything; they are the source of truth for product, copy and design. The product language is **moments**, never "events" or "entries".
> - On-device only: no internet permission, no network calls, no analytics, no accounts.
> - No new dependencies beyond AndroidX/Compose and `kotlinx-datetime`. If you think one is needed, **stop and ask**.
> - `core` must stay free of Android imports.
> - Work only on this phase's scope. Do not start the next phase.
> - **STOP gate 1:** when the work builds and all tests pass, show me a summary, the file list, and anything you were unsure about. Wait for my approval.
> - **STOP gate 2:** after approval, make one local commit with the message given. **Never run `git push`, never create or change remotes, never open a pull request** — even if a remote exists. I push myself.

---

## Phase 0.5 — Import the design handoff

**Ground rules:** as above.

The folder I've placed at `handoff/` in the repo root (or that I'll give you) contains `art/`, `data/` and `docs/` from the design work.

1. Move `handoff/art` → `art/`, `handoff/data` → `data/`, `handoff/docs/*` → `docs/` (keep `docs/claude-code/PHASES.md`). Delete the empty `handoff/` folder.
2. Add `art/LICENSE` with the CC BY-SA 4.0 notice for the illustrations, and mention it in `README.md`.
3. Update `CLAUDE.md`: point to `docs/DECISIONS.md`, `docs/SCREENS.md`, `docs/MOTIF-LIBRARY.md`, `art/README.md`; replace the old phase plan with the one in this file.
4. Validate: every `file` in `art/motifs.json` exists; every SVG uses only the documented placeholder colours plus the fixed colours listed in `art/README.md`; report any exceptions rather than fixing art.

STOP gate 1, then commit: `docs: import design handoff (screens, decisions, Wave 1 illustrations, seed data)`.

---

## Phase 1 — Milestone engine (core)

**Ground rules:** as above.

Implement the `MilestoneEngine` in `core` exactly as specified in `docs/DECISIONS.md` § "Milestone engine":

- Inputs: a `Moment` (date-only), a date range, the moment's enabled ways of counting (days, weeks, months, years, full moons).
- Cadence: the 1-2-5 series (1, 2, 5, 10, 20, 50, 100 …) per unit; every yearly anniversary; patterns (repeated digits like 1,111 / 11,111; counting runs like 1,234 / 12,345); no palindromes.
- Size: BIG = powers of ten from 100, every anniversary, every pattern; SMALL otherwise.
- Same-day collisions on one moment merge; the biggest leads.
- Calendar rules: months clamp to month end and are always counted from the original date (Jan 31 → Feb 28/29 → Mar 31); Feb 29 anniversaries fall on Feb 28 in non-leap years.
- Full moons: implement a standard astronomical full-moon calculation (e.g. Meeus) in pure Kotlin; the date of a full moon depends on a supplied time zone. Make each way of counting a pluggable module behind one interface.
- Also expose: count at a date (e.g. 9,988 days; 98 full moons), next milestone after a date, milestones already passed (for the reveal), and progress between the previous and next milestone.

Tests (JUnit, no Android): the sample moments in `docs/SCREENS.md` with these exact expectations — Mar 11 2024 → 1,000 days on Dec 6 2026; Aug 2 1999 → 10,000 days on Dec 18 2026; Dec 12 2020 → 6 years on Dec 12 2026; Sep 14 2025 → 500 days on Jan 27 2027; month clamping; Feb 29; collision merging; series boundaries; full moons within ±1 day of published dates for 2024–2027 (cite your reference in the test).

STOP gate 1, then commit: `feat(core): milestone engine with 1-2-5 cadence, patterns and full moons`.

---

## Phase 2 — Saving moments

**Ground rules:** as above.

1. In `core`: a `MomentRepository` interface (list, get, add, update, delete, observe changes) and the `Moment` fields needed by the screens (kind, owner and names, sentence phrase, colour, illustration id, ways of counting, heads-up, remembrance-quotes on/off).
2. In `app`: an implementation with **no new dependencies**. Propose before building: (a) a JSON file in app storage written atomically using Android's built-in `org.json`, or (b) Android's built-in SQLite. My default is (a) because it also makes backup/export trivial. **STOP and confirm the choice with me before implementing.**
3. Export and import of all moments as a single JSON file (Android's file picker / share sheet), version-stamped.
4. Tests for serialisation round-trips and migration from version 1.

STOP gate 1, then commit: `feat: save moments on device with export and import`.

---

## Phase 3 — Reminders and notifications

**Ground rules:** as above.

Implement `docs/DECISIONS.md` § "Notifications":
- One daily check at the delivery time (default 9:00 am, user-changeable) using `AlarmManager` (inexact, allow-while-idle; no exact-alarm permission). Re-arm after reboot, time change and time-zone change.
- When the device time zone changes, rebuild the milestone engine (`DefaultMilestoneEngine(timeZone)`) at the same point reminders are re-armed: full-moon dates depend on the time zone.
- On the day: notify for BIG milestones only, one notification per moment (merge same-day milestones). Heads-up per moment: none / day before / week before, Big milestones only.
- Copy from `docs/SCREENS.md` § 4.1, built with the sentence rules (never guess pronouns).
- Remembrance: quiet copy, no celebratory wording, no emoji.
- Missed celebrations wait for the next app open (record unseen celebrations).
- Request the notification permission only right after "Add to my timeline" on the first moment.

Tests for scheduling logic (pure functions in `core` where possible).

STOP gate 1, then commit: `feat: daily milestone check, heads-ups and notifications`.

---

## Phase 4 — Illustration system

**Ground rules:** as above.

Read `art/README.md` and `docs/MOTIF-LIBRARY.md`.
1. **Converter:** a small JVM tool (Gradle task, no third-party libraries) that turns `art/motifs/*.svg` into one compact platform-neutral data file (shapes, palette slots, moving parts with their primitive, delay and pivot). Fail the build on: unknown colours, missing ids, duplicate ids, motion on a `quiet` illustration.
2. **Renderer:** a Compose component that draws an illustration at any size, fills slots from a moment colour in normal / poster / dim mode (formulas in `art/README.md`), and plays the motion primitives using the timings in `art/motion.css`. A `still` flag and the system "Remove animations" setting freeze it.
3. **Matcher** (in `core`): normalise text (lowercase, simple stemming), match words and two-word phrases against tags, phrases and exclusions, weight exact phrase > keyword > synonym, multiply by kind leaning, break ties by specificity, fall back to the kind default below a confidence threshold, return the top five. Remembrance only ever returns `quiet` illustrations.
4. **Test set:** run `data/matching-test-set.csv` as a unit test; report the accuracy and every miss. (`QUIET_ANY` means any quiet illustration is acceptable.)

STOP gate 1, then commit: `feat: illustration converter, renderer and matcher`.

---

## Phase 5 — Perspective facts and remembrance quotes

**Ground rules:** as above.

Implement `docs/DECISIONS.md` § "Perspective: the fact engine" using `data/facts-seed.json` and `data/quotes.json`:
- Three families (rate, calendar, spotlight), each fact with a valid duration range, rounding rule, locale units and a Wikipedia source. Build the deck per moment: strong opener (spotlight or calendar) first, then the rest, looping forever.
- **Complete the calendar tables** (total solar eclipses; Olympic Games with closing dates) from the cited Wikipedia pages. List every value you add with its source line so I can verify it. Do not invent values.
- Enforce the banned framings; nothing for remembrance moments.
- Quotes: rotate so the same quote doesn't repeat for the same moment each year.

Tests: the example facts in `docs/SCREENS.md` produce the same numbers ("about 15,500" ISS orbits for 1,000 days; "nearly 2,000" tides; "five times" Mercury for 448 days).

STOP gate 1, then commit: `feat: perspective fact engine and remembrance quotes`.

---

## Phase 6 — Screens

**Ground rules:** as above.

Build the UI in `docs/SCREENS.md` in four steps. **Each step has its own STOP gates and commit.** Wire to the real engines from earlier phases. Use the tokens, type and components exactly as specified (perspective deck, illustration bleed, frosted header and bottom bar, edge fades).

- **6a — Onboarding and setup:** §0, §0b and §1 (all kind variants, remembrance quote step, colour tinting, live illustration match, reveal). Commit: `feat(ui): onboarding and add-a-moment flow`.
- **6b — Home:** §2 Timeline and Tiles with remembered tab. Commit: `feat(ui): timeline and tiles`.
- **6c — A moment:** §3 moment card deck, settings, illustration picker (and quiet version). Commit: `feat(ui): moment card, settings and illustration picker`.
- **6d — The moment arrives:** §4 celebration, share card (PNG rendering), remembrance day, notification taps opening the right screen. Commit: `feat(ui): celebration, sharing and remembrance day`.

Accessibility for every screen: content descriptions, 44 dp targets, 4.5:1 contrast, TalkBack order matching the visual order, reduced motion.

---

## Later (not yet)
Home-screen widgets (still frames), animated share export, app-wide settings screen (not designed yet), Wave 2 illustrations, more fact tables, translations.
