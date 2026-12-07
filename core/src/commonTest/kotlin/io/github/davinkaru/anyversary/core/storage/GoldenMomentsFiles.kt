/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

/**
 * The golden copy of version 1 of the moments file, byte for byte. Kept in code rather than as a
 * resource file so the test runs the same way on every platform. Never edit it: a format change
 * needs a new version, a migration and a new golden file.
 */
internal const val GOLDEN_MOMENTS_FILE_V1: String = """{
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
      "owner": {
        "type": "mine"
      },
      "colour": "amber",
      "illustration": "keys",
      "countingIn": [
        "days",
        "years"
      ],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false
    },
    {
      "id": "sam",
      "title": "Sam’s birthday",
      "phrase": null,
      "date": "2000-08-02",
      "datePrecision": "no_year",
      "kind": "birthday",
      "owner": {
        "type": "someone",
        "name": "Sam"
      },
      "colour": "rose",
      "illustration": "cake",
      "countingIn": [
        "years"
      ],
      "headsUp": "week_before",
      "anniversaryOf": null,
      "remembranceQuotes": false
    },
    {
      "id": "wedding",
      "title": "Our wedding",
      "phrase": null,
      "date": "2020-12-12",
      "datePrecision": "day",
      "kind": "anniversary",
      "owner": {
        "type": "ours",
        "with": "Alex"
      },
      "colour": "lilac",
      "illustration": "rings",
      "countingIn": [
        "days",
        "weeks",
        "months",
        "years",
        "full_moons"
      ],
      "headsUp": "day_before",
      "anniversaryOf": "wedding",
      "remembranceQuotes": false
    },
    {
      "id": "nana",
      "title": "Remembering Nana",
      "phrase": null,
      "date": "2015-12-01",
      "datePrecision": "month",
      "kind": "remembrance",
      "owner": {
        "type": "someone",
        "name": "Nana"
      },
      "colour": "sand",
      "illustration": null,
      "countingIn": [
        "years"
      ],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": true
    }
  ]
}
"""

/**
 * The golden copy of version 2 of the moments file, byte for byte: the version 1 moments as they
 * are written now (their own units kept, kinds and extras null), plus one that follows the app's
 * default units and makes its own choice of kinds and extras. Never edit it: a format change
 * needs a new version, a migration and a new golden file.
 */
internal const val GOLDEN_MOMENTS_FILE_V2: String = """{
  "format": "anyversary-moments",
  "version": 2,
  "moments": [
    {
      "id": "piano",
      "title": "Learning the piano",
      "phrase": "learning the piano",
      "date": "2025-09-14",
      "datePrecision": "day",
      "kind": "started",
      "owner": {
        "type": "mine"
      },
      "colour": "amber",
      "illustration": "keys",
      "countingIn": [
        "days",
        "years"
      ],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneKinds": null,
      "milestoneExtras": null
    },
    {
      "id": "sam",
      "title": "Sam’s birthday",
      "phrase": null,
      "date": "2000-08-02",
      "datePrecision": "no_year",
      "kind": "birthday",
      "owner": {
        "type": "someone",
        "name": "Sam"
      },
      "colour": "rose",
      "illustration": "cake",
      "countingIn": [
        "years"
      ],
      "headsUp": "week_before",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneKinds": null,
      "milestoneExtras": null
    },
    {
      "id": "wedding",
      "title": "Our wedding",
      "phrase": null,
      "date": "2020-12-12",
      "datePrecision": "day",
      "kind": "anniversary",
      "owner": {
        "type": "ours",
        "with": "Alex"
      },
      "colour": "lilac",
      "illustration": "rings",
      "countingIn": [
        "days",
        "weeks",
        "months",
        "years",
        "full_moons"
      ],
      "headsUp": "day_before",
      "anniversaryOf": "wedding",
      "remembranceQuotes": false,
      "milestoneKinds": null,
      "milestoneExtras": null
    },
    {
      "id": "nana",
      "title": "Remembering Nana",
      "phrase": null,
      "date": "2015-12-01",
      "datePrecision": "month",
      "kind": "remembrance",
      "owner": {
        "type": "someone",
        "name": "Nana"
      },
      "colour": "sand",
      "illustration": null,
      "countingIn": [
        "years"
      ],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": true,
      "milestoneKinds": null,
      "milestoneExtras": null
    },
    {
      "id": "running",
      "title": "Running",
      "phrase": "running",
      "date": "2024-03-11",
      "datePrecision": "day",
      "kind": "started",
      "owner": {
        "type": "mine"
      },
      "colour": "amber",
      "illustration": "shoe",
      "countingIn": null,
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneKinds": [],
      "milestoneExtras": [
        "repeating",
        "sequences"
      ]
    }
  ]
}
"""

/**
 * The golden copy of version 3 of the moments file, byte for byte: the version 2 moments as they
 * are written now (milestone kinds gone; the wedding, which counted months both ways, keeps full
 * moons). Never edit it: a format change needs a new version, a migration and a new golden file.
 */
internal const val GOLDEN_MOMENTS_FILE_V3: String = """{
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
      "owner": {
        "type": "mine"
      },
      "colour": "amber",
      "illustration": "keys",
      "countingIn": [
        "days",
        "years"
      ],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneExtras": null
    },
    {
      "id": "sam",
      "title": "Sam’s birthday",
      "phrase": null,
      "date": "2000-08-02",
      "datePrecision": "no_year",
      "kind": "birthday",
      "owner": {
        "type": "someone",
        "name": "Sam"
      },
      "colour": "rose",
      "illustration": "cake",
      "countingIn": [
        "years"
      ],
      "headsUp": "week_before",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneExtras": null
    },
    {
      "id": "wedding",
      "title": "Our wedding",
      "phrase": null,
      "date": "2020-12-12",
      "datePrecision": "day",
      "kind": "anniversary",
      "owner": {
        "type": "ours",
        "with": "Alex"
      },
      "colour": "lilac",
      "illustration": "rings",
      "countingIn": [
        "days",
        "weeks",
        "years",
        "full_moons"
      ],
      "headsUp": "day_before",
      "anniversaryOf": "wedding",
      "remembranceQuotes": false,
      "milestoneExtras": null
    },
    {
      "id": "nana",
      "title": "Remembering Nana",
      "phrase": null,
      "date": "2015-12-01",
      "datePrecision": "month",
      "kind": "remembrance",
      "owner": {
        "type": "someone",
        "name": "Nana"
      },
      "colour": "sand",
      "illustration": null,
      "countingIn": [
        "years"
      ],
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": true,
      "milestoneExtras": null
    },
    {
      "id": "running",
      "title": "Running",
      "phrase": "running",
      "date": "2024-03-11",
      "datePrecision": "day",
      "kind": "started",
      "owner": {
        "type": "mine"
      },
      "colour": "amber",
      "illustration": "shoe",
      "countingIn": null,
      "headsUp": "none",
      "anniversaryOf": null,
      "remembranceQuotes": false,
      "milestoneExtras": [
        "repeating",
        "sequences"
      ]
    }
  ]
}
"""
