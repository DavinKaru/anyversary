# Anyversary

Anyversary is a free and open-source app for Android and iPhone for remembering, highlighting and celebrating the meaningful moments in your life. Log a past date ("I started learning the piano on 14 September 2025", "Sam's birthday", "Our wedding") and Anyversary finds the milestones hiding in it (1,000 days, 100 weeks, 10 years, 100 full moons) and celebrates them when they arrive. It only ever counts up from moments that have happened; it is not a countdown app.

> **Status:** early. The milestone engine and on-device storage work; the screens are still placeholders.

## On-device only

Everything you add stays on your phone. Anyversary has no server, no account, no analytics and no crash reporting, and it does not ask for network access at all: the Android app has no `INTERNET` permission and the iOS app has no network entitlement, so it cannot send your moments anywhere. The only ways out are ones you start yourself: a link you tap (a fact's "Learn more on Wikipedia", a quote's source) opens in your phone's browser, feedback ("Report a problem", "Send an idea", "Suggest an illustration") opens an email in your own mail app for you to read and send, and a share card goes only where you send it from your phone's share sheet.

## Your data

All your moments are in one file on your phone, `moments.json`, in the app's private storage (on iPhone it is also kept out of iCloud and computer backups). Export saves a copy of that same file wherever you choose; import reads one back. It is plain JSON, so you can open your export in any text editor:

```json
{
  "format": "anyversary-moments",
  "version": 3,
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
      "countingIn": null,
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneExtras": ["repeating"]
    }
  ]
}
```

- Each moment has its date (`YYYY-MM-DD`; `datePrecision` is `day`, `month` or, for birthdays, `no_year`), its kind (`birthday`, `anniversary`, `started`, `achieved`, `remembrance`, `other`), whose it is (`mine`, `someone` with a name, or `ours` with a name), and how you like it shown and counted. `illustration` is an id from [`art/motifs.json`](art/motifs.json).
- Milestones: `countingIn` (any of `days`, `weeks`, and months as either `months` (by the calendar) or `full_moons`, never both; years and round numbers are always counted) and `milestoneExtras` (`repeating`, `sequences`) are the moment's own choices, or `null` to follow the defaults in Settings › Milestones.
- Import adds moments with new ids and replaces those with the same id; it never deletes. A file is read whole or not at all, and a file from a newer version of Anyversary is refused rather than guessed at.
- The format is versioned. Newer versions of the app keep reading older files: a version 1 file keeps each moment's units as its own choice.

## Perspective facts and quotes

Each moment gets a deck of facts that put its time in perspective, worked out from its date alone: "The International Space Station has circled Earth about 15,500 times since then." They are never generated; every fact is a written template checked against a Wikipedia article, all in [`data/facts.json`](data/facts.json):

- **Rate facts** multiply a constant by the time elapsed (ISS orbits, tides, planets' laps of the Sun).
- **Calendar facts** count real calendar occurrences between the moment and today, from tables in the same file (every total solar eclipse of the 21st century; every Olympic Games since 1992) or from the calendar itself (Friday the 13ths).
- **Spotlight facts** fit a particular span of time (starlight, periodical cicadas, the Arctic tern).

Every constant and every row of a table quotes the line of its source it was checked against (`checked`, `line`), so anyone can check it or add another. A build check fails 90 days before any fact's end date (when a table runs out, say), naming what to update. Facts never compare a moment with how long someone else took to do something, never make it sound small, and never set it beside wars, disasters or extinctions; the app refuses to load a fact that does. Remembrances get no facts.

Remembrances can have a quote on the day instead, from [`data/quotes.json`](data/quotes.json). A quote ships only if its author died more than 70 years ago and it was published before 1929, checked word for word against a public source it links to. A quote that couldn't be traced (`"verified": false`) is kept in the file but never shown.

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

- `core`: the shared domain (moments, the milestone engine, the moments file, perspective facts and quotes).
- `composeApp`: the shared UI.
- `androidApp`: the Android app.
- `iosApp`: the Xcode project for the iOS app.

## Releasing

Work happens on the `development` branch, and pull requests go there. `main` holds only released code: it moves forward once per release, when that release goes to the stores.

Each release has a GitHub milestone (`0.1.1`, `0.1.2`, …), and an issue's milestone says which release it ships in. Until a release is complete, only pull requests for its milestone are merged into `development`. Pull requests for a later release are reviewed but wait. When a release is complete, cut `release/<version>` from `development`. Only fixes for that release go into it, each merged back into `development` as well, and `development` opens for the next milestone.

One command per store builds, signs and uploads a release ([fastlane](https://fastlane.tools); the lanes are in [`fastlane/Fastfile`](fastlane/Fastfile)). Neither submits for review or releases to the public; that stays a button you press in App Store Connect or Play Console.

Before the first run, `bundle install`, then copy [`fastlane/.env.example`](fastlane/.env.example) to `fastlane/.env` and fill it in: an App Store Connect API key and your Apple team ID for iOS; the upload keystore and a Google Play service-account key for Android. Keep those files outside the repository. Google Play only accepts uploads from a key after the app's first bundle has been uploaded by hand in Play Console; `bundle exec fastlane android build` builds and signs one without uploading it.

To release, for example, version 0.1.1:

```bash
git switch -c release/0.1.1 development     # when 0.1.1 is complete; fixes for it land here
bundle exec fastlane bump version:0.1.1     # sets the version in both apps and commits it
git switch main
git merge --ff-only release/0.1.1           # main catches up with what is being released
git tag -s v0.1.1 -m "Anyversary 0.1.1"
git push origin main v0.1.1
bundle exec fastlane ios beta               # to TestFlight
bundle exec fastlane android beta           # to Google Play closed testing, as a draft
git switch development
git merge --no-ff release/0.1.1             # the version bump and any release fixes come back
```

The build number is the release count: v0.1.0 was release 1, so v0.1.1 is build 2. The lanes work it out from the `v*` tags and refuse to build anything that isn't a release: committed, on `main`, and tagged with the version in the build files. Both stores refuse a build number they have already seen for a version, so if a build is refused, fix it and release the next patch version rather than uploading the same one again.

## Licence

Anyversary's code is licensed under the [Mozilla Public License 2.0](LICENSE) (MPL-2.0).

The illustrations in [`art/`](art/) are dedicated to the public domain under [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/); see [`art/LICENSE`](art/LICENSE).

The Anyversary name and app icon are not covered by the MPL-2.0 or CC0 licences: all rights reserved, used to identify the official app, and forks must use a different name and icon; see [`branding/LICENSE`](branding/LICENSE).

It bundles the [Fraunces](https://github.com/google/fonts/tree/main/ofl/fraunces) and [Inter](https://github.com/google/fonts/tree/main/ofl/inter) typefaces, both under the SIL Open Font License 1.1; see [`fonts/`](fonts/).
