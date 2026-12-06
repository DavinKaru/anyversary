# Anyversary

Anyversary is a free and open-source Android app for remembering, highlighting and celebrating the meaningful moments in your life. Log a past date ("I started learning the piano on 14 September 2025", "Sam's birthday", "Our wedding") and Anyversary finds the milestones hiding in it (1,000 days, 100 weeks, 10 years, 100 full moons) and celebrates them when they arrive. It only ever counts up from moments that have happened; it is not a countdown app.

> **Status:** early scaffold. The app shell runs, but milestones, storage and notifications are still to come.

## On-device only

Everything you add stays on your phone. Anyversary has no server, no account, no analytics and no crash reporting, and it does not ask for network access at all: the app has no `INTERNET` permission, so it cannot send your moments anywhere.

## Building

You need JDK 17 or newer (21 recommended) and the Android SDK with API level 37 installed. Android Studio's bundled JDK works.

```bash
./gradlew assembleDebug        # build a debug APK into app/build/outputs/apk/debug/
./gradlew test                 # run unit tests
./gradlew lint                 # run Android lint
```

The project has two modules:

- `core`: pure Kotlin domain model (moments, milestones), with no Android code.
- `app`: the Android app, built with Jetpack Compose.

## Licence

Anyversary is licensed under the [GNU General Public License v3.0 or later](LICENSE).

The illustrations in [`art/`](art/) are licensed under [Creative Commons Attribution-ShareAlike 4.0](https://creativecommons.org/licenses/by-sa/4.0/) (CC BY-SA 4.0), which is compatible with the app's GPL; see [`art/LICENSE`](art/LICENSE).

It bundles the [Fraunces](https://github.com/google/fonts/tree/main/ofl/fraunces) and [Inter](https://github.com/google/fonts/tree/main/ofl/inter) typefaces, both under the SIL Open Font License 1.1; see [`fonts/`](fonts/).
