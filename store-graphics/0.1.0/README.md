# Store graphics for 0.1.0

What went into the App Store listing for Anyversary 0.1.0, and how to make it again.

## App Store (iOS)

| Slot in App Store Connect | What | Source |
|---|---|---|
| Subtitle | Moments worth counting | |
| Header (product page) | `ios/header-3840x1646.mp4`: 30 s loop, 3840 × 1646, 30 fps, H.264 | Canvas frame "Header motion F5" |
| App screenshots, iPhone with Dynamic Island (medium display) | Five framed slides at 1206 × 2622, exported from the canvas | `ios/screenshots/` holds the raw shots inside them |

The framed slides, the header designs and the search result live on the store graphics canvas
(claude.ai artifact "Anyversary store graphics"). This folder keeps the real-app material they
are built from and the final header.

### The five slides

| # | Heading | Line | Shot |
|---|---|---|---|
| 1 | Some moments happen once, | Log a moment that has already happened. Anyversary keeps count. | `01-home.png` |
| 2 | but matter for a lifetime. | It surfaces the milestones hidden in your moments, like 1,000 days or 100 full moons since. | `02-milestone.png` |
| 3 | Anyversary helps you hold on. | Reflect on the time that has passed, with perspective cards from this world and beyond. | `03-perspective.png` |
| 4 | Birthdays, beginnings and those we remember | Some days are harder than others. For someone you have lost, Anyversary keeps the day gently. | `04-add.png` |
| 5 | Fully local. Fully yours. | Anyversary has no internet access and no accounts, so your moments never leave your phone. | `05-privacy.png` |

## How the shots were taken

- Simulator: a 6.3″ iPhone (1206 × 2622), standard contrast, status bar set to 9:41.
- Data: `demo-moments.json`, built for 18 December 2026 and imported on that day. The milestones
  depend on the date, so make a new file for the day you shoot:
  `python3 store-graphics/make_demo_moments.py --release <version> --date <YYYY-MM-DD>`.
- Slide 2 was taken with Perspective facts turned off, so no card is cut off under the celebration.
- Slide 5 is the onboarding privacy page, reached by setting `onboardingSeen` to false in the
  app's `settings.json`.

## Google Play

Not yet. When it goes ahead, its graphics go in `android/` beside `ios/`.
