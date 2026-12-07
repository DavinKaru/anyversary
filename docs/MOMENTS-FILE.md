# The moments file

Anyversary keeps every moment in one JSON file on the phone (`moments.json` in the app's private storage). An export is the same file, saved wherever the person chooses. Import reads it back.

Anyversary keeps it in the app's private files folder on Android and in Application Support on iOS. The reader and writer are `core/src/commonMain/kotlin/.../core/storage/MomentsFile.kt`, using kotlinx-serialization; the file's shape is the serializable classes in `MomentsFileFormat.kt` next to it. A golden copy of version 1 lives in `core/src/commonTest/kotlin/.../core/storage/GoldenMomentsFiles.kt`, and the tests make sure it always loads, on Android and iOS.

## Version 1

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

| Field | Values |
|---|---|
| `format` | Always `anyversary-moments`. |
| `version` | Format version, a whole number. |
| `id` | Any non-empty text, unique in the file. |
| `title` | Display name. |
| `phrase` | The person's words in the sentence frame, or `null`. |
| `date` | ISO date, `YYYY-MM-DD`. |
| `datePrecision` | `day`, `month` (date is the 1st), `no_year` (birthdays only; the year is a placeholder, 2000). |
| `kind` | `birthday`, `anniversary`, `started`, `achieved`, `remembrance`, `other`. |
| `owner` | `{"type": "mine"}`, `{"type": "someone", "name": "Sam"}` or `{"type": "ours", "with": "Alex"}`. A remembrance is always `someone`: the person remembered. |
| `colour` | `amber`, `rose`, `sky`, `lilac`, `sage`, `sand`. |
| `illustration` | An `id` from `art/motifs.json`, or `null` for no illustration. |
| `countingIn` | One or more of `days`, `weeks`, `months`, `years`, `full_moons`. |
| `headsUp` | `none`, `day_before`, `week_before`. |
| `anniversaryOf` | Anniversaries only: `wedding`, `getting_together`, `engagement`, `other`; otherwise `null`. |
| `remembranceQuotes` | Remembrances only: `true` to show a quote on the day. |

The names in the file are fixed and never follow code renames.

## Reading rules

- Fields the reader doesn't know are ignored. Optional fields that are missing take their defaults.
- A file from a newer version is refused, not guessed at.
- A file is read whole or not at all: one bad moment means nothing is imported, and a damaged file on the phone is never overwritten.
- Import adds moments with new ids and replaces moments with the same id. It never deletes.

## Changing the format

Add a field with a default when old files can still be read as they are. Otherwise bump `CURRENT_VERSION`, add a migration from the previous version in `MomentsFile.migrations`, add a golden file for the new version, and keep the old golden file loading.
