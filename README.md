# Anyversary

Anyversary is a free and open-source app for Android and iPhone for remembering, highlighting and celebrating the meaningful moments in your life. Log a past date ("I started learning the piano on 14 September 2025", "Sam's birthday", "Our wedding") and Anyversary finds the milestones hiding in it (1,000 days, 100 weeks, 10 years, 100 full moons) and celebrates them when they arrive. It only ever counts up from moments that have happened; it is not a countdown app.

> **Status:** early. The milestone engine and on-device storage work; the screens are still placeholders.

## On-device only

Everything you add stays on your phone. Anyversary has no server, no account, no analytics and no crash reporting, and it does not ask for network access at all: the Android app has no `INTERNET` permission and the iOS app has no network entitlement, so it cannot send your moments anywhere.

## Your data

All your moments are in one file on your phone, `moments.json`, in the app's private storage (on iPhone it is also kept out of iCloud and computer backups). Export saves a copy of that same file wherever you choose; import reads one back. It is plain JSON, so you can open your export in any text editor:

```json
{
  "format": "anyversary-moments",
  "version": 1,
  "moments": [
    {
      "id": "piano",
      "title": "Learning the piano",
      "phrase": "learning the piano",
      "date": "2025-09-14",
      "datePrecision": "day",
      "kind": "started",
      "owner": { "type": "mine" },
      "colour": "amber",
      "illustration": "keys",
      "countingIn": ["days", "years"],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false
    }
  ]
}
```

- Each moment has its date (`YYYY-MM-DD`; `datePrecision` is `day`, `month` or, for birthdays, `no_year`), its kind (`birthday`, `anniversary`, `started`, `achieved`, `remembrance`, `other`), whose it is (`mine`, `someone` with a name, or `ours` with a name), and how you like it shown and counted. `illustration` is an id from [`art/motifs.json`](art/motifs.json).
- Import adds moments with new ids and replaces those with the same id; it never deletes. A file is read whole or not at all, and a file from a newer version of Anyversary is refused rather than guessed at.
- The format is versioned. Newer versions of the app keep reading older files.

## Building

Anyversary is one Kotlin Multiplatform project: the engine, storage and all screens are shared between Android and iOS (Compose Multiplatform).

You need JDK 17 or newer (21 recommended; Android Studio's bundled JDK works) and the Android SDK. For iOS you also need a Mac with Xcode 27.

```bash
./gradlew check                        # all tests and Android lint (also the iOS simulator tests on a Mac)
./gradlew :androidApp:assembleDebug    # Android debug APK, in androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug     # install on a running emulator or connected phone
```

To run on the iOS simulator, open `iosApp/iosApp.xcodeproj` in Xcode, pick the `iosApp` scheme and an iPhone simulator, and press Run. Xcode builds the shared code through Gradle on the way.

The modules:

- `core`: the shared domain (moments, the milestone engine, the moments file).
- `composeApp`: the shared UI.
- `androidApp`: the Android app.
- `iosApp`: the Xcode project for the iOS app.

## Licence

Anyversary's code is licensed under the [Mozilla Public License 2.0](LICENSE) (MPL-2.0).

The illustrations in [`art/`](art/) are dedicated to the public domain under [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/); see [`art/LICENSE`](art/LICENSE).

It bundles the [Fraunces](https://github.com/google/fonts/tree/main/ofl/fraunces) and [Inter](https://github.com/google/fonts/tree/main/ofl/inter) typefaces, both under the SIL Open Font License 1.1; see [`fonts/`](fonts/).
