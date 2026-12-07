/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

import kotlinx.datetime.LocalDate

/**
 * A meaningful moment in someone's life that Anyversary counts up from.
 *
 * A moment is always anchored to a past (or present) [date]; Anyversary never counts down.
 * The milestones hiding in a moment (1,000 days, 100 weeks, 10 years, 100 full moons) are
 * found by a [io.github.davinkaru.anyversary.core.milestone.MilestoneEngine] from its milestone
 * choices ([countingIn], [milestoneExtras]), each falling back to the app's
 * defaults when null.
 *
 * Construction validates the moment's own fields only. Whether [date] is in the past depends
 * on "today", so that check belongs to whoever creates the moment, not to this type.
 *
 * @property id stable identifier.
 * @property title display name, for example "Learning the piano". Must not be blank.
 * @property phrase the person's own words in the moment's sentence frame, for example
 *   "learning the piano" after "I started", used to build copy such as "since you started
 *   learning the piano". `null` for moments without a sentence (a birthday, a remembrance, or an
 *   anniversary picked from the quick choices). Must not be blank when given.
 * @property date the day the moment happened. With [DatePrecision.MONTH] it is the 1st of the
 *   month; with [DatePrecision.NO_YEAR] its year is a placeholder (use 2000, a leap year, so that
 *   29 February works).
 * @property datePrecision how much of [date] the person actually knows.
 * @property kind what sort of moment this is; also picks the default [colour] and illustration.
 * @property owner whose moment this is. For a remembrance, [Owner.Someone] holds the name of the
 *   person being remembered.
 * @property colour the colour the moment is shown in. Defaults to [MomentKind.defaultColour].
 * @property illustrationId the illustration's id from `art/motifs.json`, or `null` for
 *   "No illustration". Defaults to [MomentKind.defaultIllustrationId].
 * @property countingIn this moment's own choice of units, or `null` to follow the app's defaults.
 *   Years are always counted, listed or not. Months are counted by the calendar
 *   ([CountingUnit.MONTHS]) or by full moons ([CountingUnit.FULL_MOONS]), never both. Must not be
 *   empty when given.
 * @property milestoneExtras this moment's own choice of extras (repeating numbers, sequences), or
 *   `null` to follow the app's defaults.
 * @property headsUp whether, and how early, to give a heads-up before a milestone.
 * @property anniversaryOf for an anniversary, which quick choice the person picked, if any.
 * @property remembranceQuotes for a remembrance, whether to show a quote on the day.
 */
data class Moment(
    val id: MomentId,
    val title: String,
    val phrase: String?,
    val date: LocalDate,
    val datePrecision: DatePrecision = DatePrecision.DAY,
    val kind: MomentKind,
    val owner: Owner,
    val colour: MomentColour = kind.defaultColour,
    val illustrationId: String? = kind.defaultIllustrationId,
    val countingIn: Set<CountingUnit>? = null,
    val headsUp: HeadsUp,
    val anniversaryOf: AnniversaryOccasion? = null,
    val remembranceQuotes: Boolean = false,
    val milestoneExtras: Set<MilestoneExtra>? = null,
) {
    init {
        require(title.isNotBlank()) { "A moment needs a title." }
        require(phrase == null || phrase.isNotBlank()) { "A moment's phrase must not be blank." }
        require(countingIn == null || countingIn.isNotEmpty()) { "A moment's own units can't be empty; use null for the defaults." }
        require(countingIn == null || !(CountingUnit.MONTHS in countingIn && CountingUnit.FULL_MOONS in countingIn)) {
            "Months are counted by the calendar or by full moons, never both."
        }
        require(illustrationId == null || illustrationId.isNotBlank()) { "An illustration id must not be blank." }
        require(datePrecision != DatePrecision.MONTH || date.day == 1) {
            "A month-only date counts from the 1st, was $date."
        }
        require(datePrecision != DatePrecision.NO_YEAR || kind == MomentKind.BIRTHDAY) {
            "Only a birthday can leave out the year."
        }
        require(anniversaryOf == null || kind == MomentKind.ANNIVERSARY) {
            "Only an anniversary has an occasion."
        }
        require(!remembranceQuotes || kind == MomentKind.REMEMBRANCE) {
            "Only a remembrance can have quotes."
        }
        require(kind != MomentKind.REMEMBRANCE || owner is Owner.Someone) {
            "A remembrance needs the name of the person remembered."
        }
    }
}

/** How much of a moment's date the person knows. */
enum class DatePrecision {
    /** The exact day. */
    DAY,

    /** Only the month: "Only know the month? We'll count from the 1st." */
    MONTH,

    /** A birthday without the year: "we'll celebrate the day itself every year." */
    NO_YEAR,
}

/** The quick choices for an anniversary, which shape its copy. */
enum class AnniversaryOccasion {
    /** "Our wedding": "When was the wedding?", "6 years married". */
    WEDDING,

    /** "Getting together". */
    GETTING_TOGETHER,

    /** "Our engagement". */
    ENGAGEMENT,

    /** "Something else": the person's own words are in [Moment.phrase]. */
    OTHER,
}
