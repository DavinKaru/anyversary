# Anyversary — screen specifications

Written from the design canvas (which lives in the designer's claude.ai account and isn't accessible from here). Read `DECISIONS.md` first for principles, copy rules and the engines. Sample data below (Sam, Nana, "learning the piano", 6 December 2026 as "today") is illustrative.

---

## Shared foundations

**Tokens.** Background `#141210`, raised surface `#1E1B18`, hairline `#2A2621`, text `#F4EEE6`, secondary text `#ADA295` (also `#C9BFB2` on tinted surfaces). Moment colours: Amber `#F2B35C`, Rose `#E98A9A`, Sky `#8DB8E8`, Lilac `#B8A4E8`, Sage `#9CC5A1`, Sand `#D9C3A0`. Remembrance screens use background `#121110`.

**Type.** Fraunces (upright; 500 for titles, 400 for big numbers and sentences) and Inter (body, 400/500/600). Fraunces italic only for the "Anyversary" wordmark.

**Shape.** Cards 18–32 dp radius; pill buttons; 44 dp minimum touch targets; primary button 52–56 dp tall, full width, moment colour with dark text.

**Moment colour tinting.** After the colour step (and on every screen about one moment), the moment's colour tints the page background (about 7% over `#141210`), progress bars, primary buttons, accents and illustrations.

**Motion.** See `../art/README.md`. Everything respects Android's "Remove animations".

### Component: perspective deck (facts)
- Header row above the card: title "{Family} in perspective" (13 sp, 600, moment colour) on the left; round 44 dp shuffle button on the right (outside the card, never moves).
- Card stack: front card plus two cards peeking below it (translate 9 dp and 18 dp, scale 0.95 and 0.90, transform origin bottom centre). Fixed height (about 140 dp) so nothing jumps.
- Front card: fact in Fraunces 17–18 sp; bottom-left "How we know".
- Shuffle: front card lifts up about 38 dp, rotates −3°, then drops behind the stack while the next card moves forward (≈ 0.75 s). Loops through the deck forever.
- "How we know" turns the front card to its source text (13 sp) with "Back to the fact" in the same bottom-left spot; "Learn more on Wikipedia" (external-link icon) appears bottom-right only on the source side.

### Component: illustration bleed
Illustrations are placed boldly, cropped by their container edge (for example 220 dp wide, offset −70 dp past the right edge, rotated ~8°), drawn behind text. A cake's candles cast a pulsing warm radial glow (`#FFC46B`, ~40% → 0) into the card.

---

## 0 · Onboarding (first launch only)

All four screens: dark background, "Skip" top-right (goes to the empty timeline), four page dots top-left, full-width cream primary button at the bottom.

1. **Welcome.** Centre: thin vertical line with three dots (rose, amber with a soft glow, lilac). "Anyversary" (Fraunces italic, ~52 sp). Below: "because moments are meaningful." Button: **Begin**.
2. **Meaning.** Headline: "Some moments happen once, but matter for a lifetime." Body: "The morning you met. Your first run around the block. The night a house became home." A small timeline: "The day we met · A spring afternoon", "My first run · A cold Monday morning", "Our first home · The night we got the keys". Button: **Next**.
3. **What it does.** Headline: "Anyversary helps you hold on." Body: "Keep the moments that matter in one place, and let them be remembered." Three connected steps with tinted round icons: **Keep them close** — "Every moment, together on one timeline." / **Notice the milestones** — "1,000 days. 100 full moons. Ten years. We count, so you don't have to." / **Pause on the day** — "A gentle note when one arrives, so you can stop and feel it." Button: **Next**.
4. **Privacy.** Headline: "Your moments stay yours." Body: "What you keep here is personal, so it never leaves your phone." Rows with icons: **No internet access** — "Anyversary can't connect to the internet. No cloud, no servers, nothing sent anywhere." / **No accounts** — "Nothing to sign up for or sign in to." / **No paywalls or ads** — "Free and open source, so anyone can check how it works." Buttons: **Add your first moment** (to setup) and text button **Look around first** (to empty timeline).

## 0b · Empty timeline
Frosted header (as Timeline). Centre: "Now · 6 Dec 2026" pill on a horizontal line; "Your timeline starts here." (Fraunces 30); "Add a moment you want to remember. A birthday, a beginning, a day you share, someone you miss."; quick-start chips (each opens setup with the kind preselected): My birthday (rose), Something I started (amber), A day we share (lilac). Bottom bar: **Add a moment**.

---

## 1 · Setup (adding a moment)

Progress bar of short segments at the top (5 steps; 6 for remembrance because of the quote step). Back button top-left (close on step 1).

### 1.1 What kind of moment is it?
Headline "What kind of moment is it?", subline "Pick the closest fit. You can change it later." 2×3 grid of cards, each tinted in the kind's colour with its default illustration (gently animated; the remembrance sprig is still) and a subtitle:
- Birthday — "The day someone arrived" (rose, cake)
- Anniversary — "A day you share" (lilac, rings)
- Started something — "A habit or a new chapter" (amber, sprout)
- Achieved something — "A first, a finish line" (sage, medal)
- Remembrance — "Someone you carry" (sand, sprig)
- Something else — "Any moment that matters" (sky, sparkle)

### 1.2 Who, what, when (varies by kind; tinted in the kind's colour)
A chip shows the kind and its illustration. The illustration updates live as the person types (matcher), with a way to change it later.

| Kind | Ownership question | Then | Date label | Helper |
|---|---|---|---|---|
| Birthday | "Whose birthday is it?" Mine / Someone else's | "Their name" field | "When was Sam born?" (or "When were you born?") | "Don't know the year? Leave it out and we'll celebrate the day itself every year." |
| Anniversary | "Whose anniversary is it?" Ours / Someone else's | "You and…" name field; "What are you celebrating?" chips: Our wedding / Getting together / Our engagement / Something else | Follows the choice: "When was the wedding?" | "We'll mark every year, plus the round numbers in between." |
| Started something | "Who started it?" I did / Someone else / We did | "What did you start?" sentence field with fixed prefix "I started" (or "Sam started", "We started") | "When did you start it?" / "When did they start it?" | "Only know the month? Pick it and we'll count from the 1st." |
| Achieved something | "Who achieved it?" I did / Someone else / We did | "What did you do?" prefix "I" | "When did you do it?" | "We'll count from the day it happened." |
| Remembrance | none | "Who are you remembering?" — "Their name" | "Which day would you like to remember?" | "Any day that matters to you, such as the day they passed or their birthday." |
| Something else | "Whose moment is it?" Mine / Someone else's / Ours | "What happened?" prefix "The day we" / "The day I" | "When was it?" | "We'll pick an illustration from what you wrote. You can change it later." |

Button: **Continue**.

### 1.3 Remembrance only: "Would you like a quote on the day?"
Body: "A short quote about love and memory, from poets and writers of the past. Shown quietly beside Nana's name, nothing more." Example card: "To live in hearts we leave behind / Is not to die." — Thomas Campbell, "Hallowed Ground", 1825. Note: "Every quote comes from a verified, public source. You can turn this off at any time." Two equal buttons: **Yes, include a quote** / **No thank you, just the name and date**. Large still sprig at low opacity, bleeding off the right edge.

### 1.4 Pick a colour for it
Headline "Pick a colour for it". Body for Started: "Amber is the usual colour for something you started. Change it if another feels more like this moment." 3×2 swatches (68 dp circles, names below); default is the kind's colour. Live preview: a mini tile ("Learning the piano / 448 days" with progress) and a filled celebration chip ("500 days"). The page background tints to the chosen colour. Button: **Continue** in the chosen colour.

### 1.5 Would you like a heads-up?
Subline: "We'll always remind you on the day. A heads-up gives you time to plan something." Three radio cards: **No, just on the day** — "Big milestones only, when they land" / **A day before** — "The evening before, at the same time" / **A week before** — "Time to plan, book or buy something". Default: none for your own moments; a week before for someone else's or shared; none for remembrance. Row: "Reminders arrive at 9:00 am" + "Change time". Note above the button: "Next, Android will ask whether Anyversary can send you reminders." Button: **Add to my timeline** (then the system notification permission prompt, first time only).

### 1.6 Reveal (close button top-right)
Natural sentence, tinted page:
- Started: "It's been / **448 days** / since you started learning the piano."
- Birthday: "Sam is / **9,988 days** / old."
- Anniversary: "You and Alex have been married for / **2,185 days** / and counting."
- Achieved: "It's been / **312 days** / since you ran your first marathon."
- Something else: "It's been / **2,900 days** / since you & Alex got the keys to your first home."
- Remembrance: "Remembering Nana / **4,018 days** / since 6 December 2015." Then "We'll mark the day quietly each year, and a few gentle milestones along the way." No perspective, no passed list; "Next remembrance day" card.

Then (non-remembrance): perspective deck; "You've already passed" list, **oldest first**, with checkmarks and dates; "Next up" card ("500 days, in 7 weeks · Wednesday 27 January 2027"). Button: **See it on my timeline**.

---

## 2 · Home

### Shared chrome
- **Frosted header** (translucent surface ~55% with strong background blur; content scrolls underneath): "Anyversary" wordmark; settings button (top-right); tabs as two large Fraunces titles side by side — the active one bright (an h1), the other dimmed — **Timeline** and **Tiles**; date on the right ("Sun 6 Dec"). Last-used tab is remembered; Timeline is the default.
- **Frosted bottom bar:** one full-width cream button **+ Add a moment**.
- Only today's moment animates on home.

### 2.1 Timeline
- One vertical thread. "Now · 6 Dec 2026" pill sits mid-screen; upcoming milestones above (furthest at top), past below. Content fades towards the top and bottom edges (mask ~25% opacity at the edges, full in the middle 36%) and runs under the frosted bars.
- Each row: the moment's still illustration (30 dp, on a dark circle that masks the line) in a 34 dp gutter; a natural sentence with the number highlighted; right column relative time + date. Past rows dim (illustration 50%).
- Sentences: "6 years married", "Sam turns 10,000 days old", "8 years in our first home", "1 year since your first marathon", "100 full moons in our first home", "11 years remembering Nana". Past tense for past ("Sam turned 27"). Already-passed-since-today items (only relevant if scrolling) are fine to omit.
- Today's milestones appear as cards right under the Now line, filled with the moment colour: lead line if any ("Sam turns"), big number ("1,000 days"), continuation ("of running"), "Tap to celebrate"; illustration peeking from the top-right corner, animated, in poster tones. Remembrance today-card is dark and quiet with a still sprig and "Today".
- Tapping a row opens that moment's card; tapping a today card opens its celebration.

### 2.2 Tiles
Two-column grid. Tile size reflects closeness of the next milestone (today: 2×2 filled with the moment colour; next two: 1×2; then 1×1); remembrance tile 2×1, quiet, "Remembering". Each tile: title, number + unit, next milestone ("10,000 days in 12 days"), thin progress bar, illustration cropped into the bottom-right corner (still; today's animates in poster tones). Scrolls when there are more than ~8 moments.

---

## 3 · A moment

### 3.1 Moment card (deck — swipe between moments)
Top: back, page dots (current one long, in the moment colour), edit button (to settings). Card (32 dp radius, tinted): illustration bleeding off the top-right (cake with candle glow for birthdays); kicker ("Someone else's birthday"); title (Fraunces 500, 26 sp); pre-line ("Sam is"); big number (76 sp, cream); unit ("days old"); progress bar + next ("10,000 days in 12 days · 18 December 2026"); ways-of-counting chips (Days / Weeks / Months / Years / Full moons — tapping changes the number, progress and next line); perspective deck; "Coming up for Sam" (two rows). Buttons: **Share moment** + **Remind me**.
Remembrance version: no progress bar, no share, no perspective; "A quote for today" panel if quotes are on; list titled "Days we'll mark".

### 3.2 Moment settings
Header: back, title, "Save". Rows: Date / Kind ("Birthday · Someone else's") / **Illustration** (thumbnail + name → picker) / Heads-up. "Ways of counting" list with switches and the next milestone per unit as a hint. Colour swatches. "Delete this moment" (warm red text).

### 3.3 Choose an illustration
Header: back, "Illustration", "Done". Live preview card (moment colour) with the selected illustration bleeding off it, animated. Search field ("Search, like 'jog' or 'uni'") using the matcher; while searching, suggestions and categories hide and results show "1 match for 'jog'", or a no-results note. "Suggested for this moment" row of five. Horizontal category chips (10, picker order). Grid of still tiles (4 columns; selected tile has a 2 dp moment-colour border). Bottom: **No illustration** (left) and **Suggest an illustration** (right, opens a pre-filled GitHub issue or email). No "recently used".
Remembrance version: no category chips; one line "Remembrance moments use quiet illustrations that never move."; only quiet illustrations.

---

## 4 · The moment arrives

### 4.1 Notifications (system)
- Celebration: title "1,000 days of running", body "You started on 11 March 2024. Tap to celebrate."
- Remembrance: "11 years since Nana" / "Thinking of Nana today."
- Heads-up: "In 6 days: six years married" / "Our wedding · Saturday 12 December".

### 4.2 Celebration
Top-left "Today" + title. A stage (~230 dp) where the illustration performs boldly (the running shoe sprints in from the left with its toe running off the right edge, speed streaks sliding behind, a soft ground shadow, a few drifting confetti pieces; a birthday cake gets candle glow). Big number in the moment colour (96–100 sp), continuation ("days of running"), "since 11 March 2024". Perspective deck. "Next: 3 years on 11 March 2027". Buttons: **Share this moment** (or **Send to Sam** / **Send to Alex** for someone else's or shared moments) and **Done**.

### 4.3 Share card
Header "Share this moment". 300×375 card preview: Bold style (filled moment colour, giant illustration behind the words in light tone-on-tone) or Quiet style (dark card, dim illustration). Card content: title, big number, continuation, optional perspective line in first person ("Two total solar eclipses since my first run."), dates bottom-left, "Anyversary" wordmark bottom-right. Controls: Style (Bold / Quiet), switch "Include the perspective line". Buttons: **Share image** + **Save**. Rendered to PNG at share time.

### 4.4 Remembrance day
Background `#121110`, large still sprig at ~30% opacity resting in the bottom-left corner. Centre: "Today", name (Fraunces 500), "11 years" (64 sp, not in a bright colour), "since 6 December 2015", "Thinking of Nana today.", thin divider, then (if quotes are on) the quote (Fraunces 20, two lines), attribution, and "View source on Wikiquote". Bottom: quiet "Another quote" text button, then **Close**. No confetti, no animation, no share.

---

## Not built (removed during design)
Time machine, hours/seconds milestones, the "how often" rhythm step (a leftover frame may still exist on the canvas — ignore it), journaling/"write down a memory", rarity tiers.
