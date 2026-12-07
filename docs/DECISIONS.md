# Anyversary — decisions and learnings

*Living record of what we've decided and why. Last updated 6 December 2026 (perspective card UI revised).*
*Design canvas: https://claude.ai/artifact/GMTMA68WDHWsQxto5h91Ua*

---

## 1. What Anyversary is

- Anyversary exists **because moments are meaningful**. It helps people remember, highlight and celebrate the moments that matter to them.
- It is a **moments tracker, not a progress tracker**. It only ever knows a date and the time elapsed since. It never asks how often, how far or how much.
- It **only counts up** from past dates. No countdowns, no events feed.
- It is **celebratory, not accountable**: no streaks, no resets, no badges, no scores.
- It is **not a journal**: no notes or memories logged, including for remembrances.

## 2. Language and copy rules

- Always **"moments"**, never "events" or "entries", in UI, code and docs.
- Copy is built from **sentence frames** the person finishes ("I started ___", "I ___", "The day we ___"). Their words sit in a fixed grammatical slot, so the app can safely flip first person to second person (I→you, my→your, we→you, our→your).
- Shared moments read "you & Alex" (the person's own edit).
- Timeline rows are natural sentences with the number highlighted: "6 years married", "Sam turns 10,000 days old", "8 years in our first home", "1 year since your first marathon", "11 years remembering Nana". Past milestones use past tense ("Sam turned 27").
- Never guess pronouns: "Thinking of Nana today", not "her".
- Remembrance copy never says "celebration" (the person removed "No celebrations").
- First setup question: **"What kind of moment is it?"** Birthday subtitle: "The day someone arrived".
- Moment card primary button: **"Share moment"**.

## 3. Scope: removed or rejected, and why

- **Time machine** — removed. Scrolling the timeline already shows what's coming; its only unique value (counts as of a chosen date) didn't earn a permanent button.
- **Hours and seconds milestones** — not for now. They need a time of day; moments are date-only.
- **Optional "how often" rhythm step** — rejected. It turned Anyversary into a progress tracker. Perspective must rely on time elapsed only.
- **Journaling / "Write down a memory"** — rejected.
- **The "Light" metaphor as the brand** — dropped as too limiting. The look stays (warm dark, serif numbers, restraint) but it's generic so any way of celebrating fits.
- **On-device AI to classify moments** — rejected. The setup flow asks the kind first instead; accurate, no dependency.
- **Rarity tiers (Common → Legendary)** — rejected as gamified. Replaced by cadence plus celebration size.

## 4. Kinds of moments

| Kind | Default colour | Default illustration | Ownership question |
|---|---|---|---|
| Birthday | Rose `#E98A9A` | Cake | "Whose birthday is it?" Mine / Someone else's |
| Anniversary | Lilac `#B8A4E8` | Rings | "Whose anniversary is it?" Ours / Someone else's |
| Started something | Amber `#F2B35C` | Sprout (or matched, e.g. keys for piano) | "Who started it?" I did / Someone else / We did |
| Achieved something | Sage `#9CC5A1` | Medal | "Who achieved it?" I did / Someone else / We did |
| Remembrance | Sand `#D9C3A0` | Sprig (never animated) | None — "Who are you remembering?" |
| Something else | Sky `#8DB8E8` | Sparkle (or matched) | "Whose moment is it?" Mine / Someone else's / Ours |

Kind-specific details:
- **Birthday:** year is optional (celebrate the day only). Someone else's birthday gets "Send to Sam" on the day.
- **Anniversary:** quick choices (wedding, getting together, engagement); copy follows ("When was the wedding?", "6 years married").
- **Remembrance:** "Which day would you like to remember?" (any day that matters). No share button, no progress bar, no perspective facts, quiet visuals, list titled "Days we'll mark".
- **Remembrance quotes (opt-in):** a setup step asks "Would you like a quote on the day?" with two equal choices: "Yes, include a quote" or "No thank you, just the name and date". Always call them **quotes** (not "lines"). Theme is **carrying someone with you** (love outlasting loss, memory keeping people close), never "moving on" or "resilience", which can read as "you should be over this". Rules: public-domain only with verified attribution (grief quotes are heavily misattributed); each links to its source on Wikiquote/Wikipedia, labelled "View source on Wikiquote" (not "Learn more", since it shows where the quote comes from rather than teaching something); no religious or culture-specific lines by default; one quote at a time with a quiet "Another quote" text button (kept apart from the source link), no deck animation; rotates so the same quote doesn't repeat every year. Shown on the remembrance day screen and on the moment card ("A quote for today"). Current quotes: Thomas Campbell, "Hallowed Ground" (1825); Emily Dickinson, "Unable are the Loved to die"; Shakespeare, Sonnet 18.

## 5. Setup flow

1. What kind of moment is it? (cards show each kind's illustration and colour, gently animated; the remembrance sprig stays still)
2. Who, what, when (ownership first, then the sentence frame, then the date; copy adapts to the answer). "Only know the month? We'll count from the 1st."
3. Colour (defaults to the kind's colour; live preview). Everything after this step wears the chosen colour.
4. "Would you like a heads-up?" No, just on the day / A day before / A week before. Android's notification permission prompt appears right after "Add to my timeline".
5. Reveal: "It's been 448 days since you started learning the piano." Perspective card, milestones already passed (oldest first), next up, close button, "See it on my timeline".

## 6. Milestone engine

- **Cadence:** the 1-2-5 series (1, 2, 5, 10, 20, 50, 100, 200…) in each enabled unit — frequent when new, thinning naturally with age.
- **Units:** days, weeks, months (calendar months), years (every anniversary), full moons. Default per moment: days and years; more can be turned on in the moment's settings.
- **Patterns:** repeated digits (1,111; 11,111) and counting runs (1,234; 12,345), four digits or more. No palindromes. No all-nines (9,999; 99,999): the round number arrives the next day, so two big celebrations would land back to back.
- **Celebration size:** Big = powers of ten from 100, every anniversary, every pattern → notification and full celebration. Small = everything else → quiet card in the app.
- **Same-day collisions** on one moment merge; the biggest leads.
- **Birthdays without a year:** only the day itself each year (29 February falls on 28 February outside leap years). No day, week, month or full-moon milestones, no age, no counts, and nothing "already passed" in the reveal.
- **Calendar rules:** months clamp to month end and are always counted from the original date; Feb 29 anniversaries fall on Feb 28 in non-leap years; dates are calendar dates, no times.
- **Full moons** use an astronomical calculation; the full moon's local date depends on time zone (the only place time zones matter).
- Each way of counting is a **pluggable module** with the same contract.

## 7. Notifications

- On the day for Big milestones, at a delivery time (default 9:00 am, changeable).
- Optional heads-up per moment. Defaults: your own → none; someone else's or shared → a week before; remembrance → none, always quiet.
- Small milestones never notify. Missed celebrations wait until the next app open.
- **How it's built (Phase 3):** one shared, tested planner in `core` decides what to notify and when; each platform only delivers. Android runs one inexact daily check at the delivery time (`AlarmManager`, allowed while idle, no exact-alarm permission) and re-arms after reboot, app update, clock and time-zone changes. iOS has no reliable daily background check, so it schedules the next notifications ahead as a rolling window of at most 60 (the system allows 64), refreshed on launch, on returning to the foreground, when moments change and on time-zone change. The milestone engine rebuilds itself when the time zone changes, because full-moon dates depend on it.
- **Wording:** every template, with an example for each kind of moment and owner, is in [NOTIFICATION-WORDING.md](NOTIFICATION-WORDING.md) (kept in step with the code by a test). Titles reuse the moment's timeline sentence ("6 years married", "Sam turns 10,000 days old", "11 years since Nana"); someone else's name sits inside the sentence ("100 weeks since Sam started learning the piano"), never as a "Sam:" prefix. Heads-ups read "Tomorrow: six years married" (day before) and "In a week: six years married" (week before), with the moment's title and the day as the body; a remembrance heads-up reads "Nana’s remembrance day is tomorrow" (or "is a week away"), with the milestone and the day as the body. Remembrance notifications are quiet: no "celebrate", no sound (Android "Remembrance days" channel at low importance; iOS passive interruption level). Someone else's moments use their name, never a pronoun.
- **Stacking:** notifications stack by type in the system list, on both platforms: celebrations, heads-ups and remembrance (a remembrance's heads-up stays in the remembrance stack, quiet). iOS uses one thread identifier per type; Android one notification group per type, each with a silent summary.
- **Checking on a device:** debug builds have a reminder test screen (Android: the "Anyversary tests" launcher icon; iOS: shake, or Device › Shake in the simulator). It adds test moments with something due today, sends a celebration, remembrance or heads-up in a minute, runs the daily check now, and on iOS lists what is scheduled. Release builds have no way in: Android's entry is in the debug source set, and iOS's in `#if DEBUG` Swift.
- **Permission** is asked once, right after "Add to my timeline" on the first moment (`Reminders.afterAddingMoment()`, wired to the add flow in Phase 6a).

## 8. Perspective: the fact engine

**Purpose:** answer "why is this meaningful?" using only the time elapsed. The world keeps you company; it never competes with you.

**Banned framings:** anything comparing the moment to how long someone else took to accomplish something ("longer than it took to build the Empire State Building", "as long as Michelangelo spent…"). Nothing that shrinks the moment ("only 2%…"). No wars, disasters or extinctions next to celebrations.

**Allowed framings:** "Since then…", "In that time…", "The light you'll see tonight…".

**Three families, mixed into one deck per moment:**
1. **Rate facts** — a constant × time elapsed. Endless and always correct. Examples: ISS orbits (~15.5/day), tides (~1.93/day), Earth's orbital distance, Moon drifting away (~3.8 cm/year), planets' laps (Mercury 88 days, Mars 1.88 years, Jupiter 11.9, Saturn 29.5).
2. **Calendar facts** — real events counted within the moment's exact dates, from bundled tables: total solar eclipses, Olympic Games, meteor showers, Friday the 13ths.
3. **Spotlight facts** — hand-written, individually sourced, valid for a duration range. Starlight (Proxima 4.2 ly, Sirius 8.6, Vega 25, Arcturus 37), periodical cicadas (13/17 years), Arctic tern migration (a year), monarch generations (a year).

**Rules:**
- Not themed by kind; one large mixed deck. The person can shuffle as often as they like; it loops when exhausted. Opening card should be a strong one (spotlight or calendar).
- Each template carries: valid duration range, rounding rule ("about", "nearly"), locale units, tone tag.
- Huge numbers are converted into something you can picture (trips to the Moon, laps of the Earth).
- Every card has **"How we know"**, revealing the constant or source. Sources live in the repo; FOSS contributors can check or add facts.
- Remembrance: off by default; if turned on, only gently tagged facts.
- No on-device text generation model: facts must be guaranteed true.
- One line, under ~15 words where possible, no exclamation marks.

**Card UI:**
- The title sits above the card and reads naturally: "The sky in perspective", "People in perspective", "Our planet in perspective", "The calendar in perspective", "The living world in perspective".
- The shuffle button sits beside the title, outside the card, so it never moves.
- The card is a stacked deck: two cards peek out behind the front one. Shuffling lifts the front card up and tucks it to the back while the next card slides forward (slow and gentle; off with "Remove animations").
- "How we know" turns the front card over to show its source; "Back to the fact" returns. The card never changes height.
- **Every fact links to a real, familiar source**, by default its Wikipedia article, so leaving the app never feels alarming. The link always reads "Learn more on Wikipedia" (never the topic name, which overflows), with an external-link icon; its accessible label names the topic. Links open in the browser. Facts covering several events link to an overview article (e.g. the list of 21st-century solar eclipses, Olympic Games).
- **Fixed positions:** "How we know" and "Back to the fact" always sit bottom-left; the Wikipedia link appears only on the source side, bottom-right, so flipping the card can never land a tap on the link.

**Sources for the facts used in the designs:**

| Fact | Source |
|---|---|
| Starlight from Vega | [Vega](https://en.wikipedia.org/wiki/Vega) |
| Starlight from Sirius | [Sirius](https://en.wikipedia.org/wiki/Sirius) |
| Planet laps (Mercury, Mars, Jupiter, Saturn) | [Mercury](https://en.wikipedia.org/wiki/Mercury_(planet)), [Mars](https://en.wikipedia.org/wiki/Mars), [Jupiter](https://en.wikipedia.org/wiki/Jupiter), [Saturn](https://en.wikipedia.org/wiki/Saturn) |
| ISS orbits, continuous crew since Nov 2000 | [International Space Station](https://en.wikipedia.org/wiki/International_Space_Station) |
| Moon drifting away ~3.8 cm/year | [Orbit of the Moon](https://en.wikipedia.org/wiki/Orbit_of_the_Moon) |
| Distance carried around the Sun | [Earth's orbit](https://en.wikipedia.org/wiki/Earth%27s_orbit) |
| Tides | [Tide](https://en.wikipedia.org/wiki/Tide) |
| Total solar eclipses | [List of solar eclipses in the 21st century](https://en.wikipedia.org/wiki/List_of_solar_eclipses_in_the_21st_century), [Solar eclipse of August 12, 2026](https://en.wikipedia.org/wiki/Solar_eclipse_of_August_12,_2026) |
| Olympic Games | [Olympic Games](https://en.wikipedia.org/wiki/Olympic_Games) |
| Friday the 13ths | [Friday the 13th](https://en.wikipedia.org/wiki/Friday_the_13th) |
| Arctic tern migration | [Arctic tern](https://en.wikipedia.org/wiki/Arctic_tern) |

## 9. Home

- Two tabs as large serif titles: **Timeline** (default, remembered) and **Tiles**.
- **Timeline:** one vertical thread of all moments; "Now" pinned in the middle; upcoming above, past below; edges fade; frosted translucent header and footer with content blurring underneath. Each row shows the moment's still illustration in place of a dot; past ones dimmed. Today's card has its illustration peeking in from the corner.
- **Tiles:** grid sized by closeness of the next milestone; scrolls past ~8 moments; illustration cropped into each tile's corner. Also the basis for future home-screen widgets.
- Bottom bar: one full-width **"Add a moment"** button. Top: settings button.
- Fun is tamed on home: only today's moment animates.

## 10. Moment card, celebration, share, remembrance

- **Moment card (deck):** swipe between moments; illustration bleeds boldly off the card edge (a birthday cake's candlelight warms the card); ways of counting switch the number; perspective card; "Coming up for Sam"; "Share moment" and "Remind me".
- **Celebration:** illustration staged boldly (e.g. the sneaker sprinting off the right edge with speed streaks); the number below; perspective card; "Share moment" or "Send to [name]" for someone else's or shared moments.
- **Share card:** Bold (moment colour) or Quiet (dark) styles; giant illustration behind the words, tone-on-tone; optional perspective line.
- **Remembrance day:** quiet screen, large still sprig at low contrast, "Thinking of Nana today", single Close button.

## 11. Onboarding

1. "Anyversary — because moments are meaningful." (Begin)
2. "Some moments happen once, but matter for a lifetime." (the person's line) with examples.
3. "Anyversary helps you hold on." Keep them close / Notice the milestones / Pause on the day.
4. "Your moments stay yours." Three promises (the person's wording): **No internet access** (the app can't connect, so nothing is sent anywhere), **No accounts**, **No paywalls or ads** (free and open source). → "Add your first moment" or "Look around first" (empty timeline with quick-start chips).

## 12. Visual design system

- **Colours:** background `#141210`, surface `#1E1B18`, hairline `#2A2621`, text `#F4EEE6`, secondary `#ADA295`; moment colours as in section 4.
- **Type:** Fraunces (upright, medium for titles; numbers) and Inter (body). Fraunces italic only for the wordmark — italic at title size reads busy.
- **Illustrations:** playful, slightly off-kilter, offset "printed" shadow in a deeper tone. Each takes its moment's colour in lighter and deeper tones; light sources (flames, windows) stay warm amber. Suggested from kind + simple word matching on the name; changeable in moment settings. Remembrance only ever gets the sprig. Current drawings are direction for an illustrator (public domain, CC0 1.0).
- **Motion:** slow and gentle (it's a reflection app): flames ~2.6s flicker, sneaker ~1.2s stride. Only today's moment moves on home. Everything stops with Android's "Remove animations". Built as native vector animation, no Lottie.

### Illustration library (agreed approach)

Draft categories and Wave 1: [motif library](https://claude.ai/artifact/TGZxSoJEdY1JitvC5CCeUk). All 64 Wave 1 graphics are drafted and organised by category on the canvas's [Motif library page](https://claude.ai/artifact/GMTMA68WDHWsQxto5h91Ua#page-library).

- **A kit, not one-offs:** one construction standard (grid, palette slots, offset shadow) and a fixed motion vocabulary of ~15 movements assigned to named parts. Source SVGs with tagged groups, converted by a build script into native vector animations. Automated checks: grid, palette, still frame present, legible at 30px and full screen.
- **Waves:** Wave 1 ~64 graphics (15 existing, 49 new) across 10 categories; Wave 2 ~150; then community contributions, also under CC0 1.0. A user-initiated "Suggest a graphic" link (pre-filled issue or email) replaces analytics.
- **Tags per graphic:** keywords, synonyms, phrases, exclusions, kind affinity, specificity rank, use flag (Celebratory / Everyday / Quiet), per-language tags.
- **Matching:** on-device tag matching (normalise → words and two-word phrases → weighted score × kind prior → specificity tie-break → kind default if not confident). Top five feed the picker. Remembrance only ever matches Quiet graphics. No diet/weight graphics. No people figures in Wave 1. A reference test set of realistic phrases runs on every build; revisit an on-device model only if accuracy plateaus.
- **Live match:** the illustration on the name step updates as the person types, with a Change link.
- **Picker:** live preview → Suggested for this moment (top five) → search (same matcher) → category chips with calm grids of still tiles (only the selection animates) → "No illustration" and "Suggest a graphic". **No "recently used"** — what someone logged last says nothing about what they'll log next. Remembrance opens on Quiet moments.
- **Picker design details:** reached from the Illustration row in a moment's settings. Live preview card at the top shows the graphic bleeding off the card in the moment's colour. Search hides suggestions and categories while active and shows match counts ("1 match for “jog”"). "No illustration" (left) and "Suggest an illustration" (right) sit apart at the bottom. Remembrance picker has no category chips, shows a one-line explanation, and only offers the Quiet set.

## 13. Accessibility

- Real buttons, links, inputs and labels; 44px touch targets; 4.5:1 text contrast; reduced-motion respected everywhere.

## 14. Technical decisions

- **Android and iOS together** with Kotlin Multiplatform and Compose Multiplatform (decided 7 December 2026, Phase 2.5). The engine, storage, facts, illustrations and all UI are shared. Modules: `core` (domain), `composeApp` (shared UI, the iOS framework), `androidApp` (Android entry point; AGP 9 doesn't allow an Android application inside a multiplatform module), `iosApp` (Xcode project). Platform code sits behind small seams: interfaces or `expect`/`actual`. Minimum iOS 15: Compose Multiplatform 1.13 supports iOS 14, but Xcode 27 only builds for iOS 15 and up.
- Minimal dependencies: Kotlin Multiplatform, Compose Multiplatform (with its resources library), the AndroidX the Android entry point needs, `kotlinx-datetime`, `kotlinx-serialization-json` and `kotlinx-coroutines` only. No network permission or entitlement, no analytics, no account.
- FOSS and F-Droid friendly. **Licences** (decided 7 December 2026 by the sole copyright holder, replacing GPL-3.0-or-later and CC BY-SA 4.0): code MPL-2.0; illustrations in `art/` CC0 1.0 Universal; bundled fonts stay SIL OFL 1.1. App ID `io.github.davinkaru.anyversary`. minSdk 26.
- Fonts bundled from google/fonts with OFL licences, as Compose Multiplatform resources.
- **Saving moments:** one version-stamped JSON file on the phone, written atomically (Android's `AtomicFile`). The file is read and written with kotlinx-serialization in `core` (not org.json), so it is unit-tested and shared with iOS; only the file access itself is platform code, behind a `MomentStore` interface. Export and import use the same file through the system file picker (Android now; iOS later). Format: `docs/MOMENTS-FILE.md`.
- **Backup:** moments never go to cloud backup. On Android they do move in a direct phone-to-phone transfer (Android 9 and later); Android 8 can't tell the two apart, so it backs up nothing. On iOS the file is excluded from backups altogether (iCloud and computer backups use the same flag, so there's no phone-to-phone-only option). The export file is the person's own backup.

## 15. Working with Claude Code

- Standalone phase specs with explicit **STOP** gates; never push or open PRs without approval. (Phase 0 was pushed — tighten stop gates next time.)
- Phase plan (revised for the handoff): 0 scaffold ✅ → 0.5 import design handoff → 1 milestone engine + tests → 2 saving moments (JSON file via built-in org.json is the default; confirm first) → 3 reminders and notifications (AlarmManager daily check) → 4 illustration converter, renderer and matcher → 5 perspective facts and quotes → 6 screens in four steps (setup, home, a moment, the moment arrives). Later: widgets, animated share export, app settings, Wave 2.
- Claude Code can't open the design canvas (it's private to the claude.ai account). The handoff package (`anyversary-handoff.zip`) carries everything instead: DECISIONS.md, SCREENS.md, MOTIF-LIBRARY.md, PHASES.md, the 64 illustrations as palette-slot SVGs with metadata and motion reference, seed facts, quotes and the matching test set. Screenshots of the canvas can be attached to Claude Code for visual reference.
- **Illustration storage:** never GIFs. Source SVGs with palette slots and named moving parts + metadata JSON → build step converts to a compact platform-neutral data file → Compose renderer recolours at draw time and runs the shared motion primitives. Raster images only at share time (PNG now, short video later) and still frames for widgets.

## 16. Open questions / next

- App-wide settings screen (delivery time, default heads-up, motion, backup/export, about/licences) — not designed.
- Fact engine: build the initial constant list, calendar tables and spotlight library with sources.
- Illustrator for the final motif set.
- Confirm the package name is final. (Licence settled: MPL-2.0 for code, CC0 1.0 for illustrations.)
