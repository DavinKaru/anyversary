# Anyversary app icon: final asset set (master: iteration 2f)

"The thread": three moments on one line, today glowing. Warm ink palette. Source SVGs are the masters; the PNGs are renders for places that need bitmaps.

## Geometry (100-unit square = the visible icon)

| Element | Spec |
|---|---|
| Background | `#141314` |
| Thread | vertical line at x = 50, full height (runs off both edges), width 3, cream `#F3F0EC` at 35% |
| Today's glow | circles at (50, 50): radius 23, amber `#F2B35C` at 14%; radius 15, amber at 25% |
| Moments | top (50, 17) radius 5, rose `#E98A9A` · today (50, 50) radius 8, amber `#F2B35C` · bottom (50, 83) radius 5, lilac `#B8A4E8` |
| One-colour version | same shapes in one colour: line at 55%, glow radius 22 at 16% and radius 14.5 at 34%, dots solid |

Amber appears only as today's light, matching the app's palette rule.

## Android (`android/`)

- `ic_launcher_background.svg` (108 dp, solid `#141314`), `ic_launcher_foreground.svg` and `ic_launcher_monochrome.svg` (108 dp). The art is scaled to the 72 dp visible area (×0.72, centred); the thread bleeds the whole 108 dp canvas. Moments and glow sit inside the 66 dp always-visible zone, so every mask shape (Pixel circle, Samsung squircle, others) keeps them.
- Convert the three SVGs to vector drawables and reference them from `mipmap-anydpi-v26/ic_launcher.xml` (`<background>`, `<foreground>`, `<monochrome>`). minSdk 26, so no legacy bitmaps are needed.
- `ic_notification.svg`: 24 dp status-bar glyph, white solid shapes (soft layers blur at this size).
- `play-store-512.png`: Google Play listing icon (full square; Play applies its own mask).
- `*-xxxhdpi.png`: previews of the foreground and monochrome layers.

## iOS (`ios/`)

- `AppIcon-default`: 1024 px square, opaque. Xcode generates every size from it; Apple applies the rounded mask.
- `AppIcon-dark`: the same art on a transparent background, so the system's dark background shows through.
- `AppIcon-tinted`: grayscale version (white shapes, soft glow layers) on black, for the system tint.
- `layers/`: background, glow and thread as separate layers, for Apple's layered icon format (build it in Icon Composer on the Mac). Keep the PNG/SVG app icon as the fallback for older iOS versions the app supports.
- Check the dark and tinted variants against the current Xcode / Icon Composer requirements before submission; Apple's exact rules for these appearances have changed between releases.

## Splash

- The launch screen on both platforms is the icon's mark alone (no background tile or outline) on `#141314`, centred, 192 dp/pt across with the thread running its full height.
- Android: `androidApp/src/main/res/drawable/splash_mark.xml` is the foreground layer on a 288 dp canvas (Android 12+ `windowSplashScreenAnimatedIcon`, no icon background colour; Android 8–11 a window background of the same mark). The thread stops at the 192 dp circle.
- iOS: `iosApp/iosApp/Assets.xcassets/LaunchMark.imageset/LaunchMark.svg`, 192 pt, named in `Info.plist` (`UILaunchScreen`).
- The app draws the same frame in Compose while it starts, then animates from it; change all three together.

## Inside the app

- Settings → About shows the app icon (88 pt, rounded square) from the real asset, never a redrawn copy, with a faint cream edge (12%) so it doesn't vanish into the matching background.

## Checks before shipping

- At real size on dark and light wallpapers on a physical phone: if the icon gets lost on very dark wallpapers, lighten the icon background slightly (icon only, not the app).
- Themed (Android 13+) and tinted (iOS): the glow should read as light, not grey haze, on pale system colours.
- Licence: the app icon and the Anyversary name are **not** covered by the MPL-2.0 or CC0 licences (all rights reserved; forks use their own name and icon). Keep these files in `branding/`, not `art/`. The illustrations stay CC0.
