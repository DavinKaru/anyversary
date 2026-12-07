/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.LocalDate

/**
 * Finds the milestones hiding in a [Moment].
 *
 * Implementations must be pure: the same moment and dates always give the same result, with no
 * clock, storage or platform access. "Today" is always passed in.
 *
 * Functions that list milestones use only the moment's enabled ways of counting
 * (its [MilestoneRules]). Functions that take a [CountingUnit] work for any unit, so a moment card
 * can switch between days, weeks, months, years and full moons.
 *
 * **Birthdays without a year** ([io.github.davinkaru.anyversary.core.moment.DatePrecision.NO_YEAR])
 * only have their day each year: one yearly milestone with no count (no age), whatever ways of
 * counting are enabled. They have no day, week, month or full-moon milestones, and no counts.
 */
interface MilestoneEngine {
    /** The milestone rules [moment] is counted by: its own choices where it has them, the defaults otherwise. */
    fun rulesFor(moment: Moment): MilestoneRules

    /**
     * Returns the milestones of [moment] whose dates fall within [range], inclusive at both
     * ends, under the moment's [rulesFor] (its own milestone choices, or the app's defaults).
     *
     * Milestones are never on or before [Moment.date], except for a birthday without a year, whose
     * day comes round in every year of [range]. Counts that land on the same day are merged
     * into one [Milestone], biggest first. The result is ordered by [Milestone.date] and is empty
     * when no milestone falls in [range].
     */
    fun milestonesIn(moment: Moment, range: ClosedRange<LocalDate>): List<Milestone>

    /**
     * How many whole [unit]s have been reached by [date], for example 9,988 days or 98 full moons.
     * `null` for a birthday without a year, which has no count.
     */
    fun countAt(moment: Moment, unit: CountingUnit, date: LocalDate): Long?

    /**
     * The first milestone strictly after [date]: in [unit] if given, otherwise across the moment's
     * enabled ways of counting (merged if several land on that day). `null` when there is none:
     * a birthday without a year only has yearly milestones.
     */
    fun nextMilestone(moment: Moment, after: LocalDate, unit: CountingUnit? = null): Milestone?

    /**
     * Milestones already passed before [asOf] (not including [asOf] itself, which is "today"),
     * oldest first, across the moment's enabled ways of counting. Used for the reveal after adding
     * a moment. Empty for a birthday without a year, whose past can't be counted.
     */
    fun passedMilestones(moment: Moment, asOf: LocalDate): List<Milestone>

    /**
     * Where [date] sits between the previous and next milestone in [unit]. `null` when there are no
     * milestones in [unit]: a birthday without a year has progress in years only.
     */
    fun progress(moment: Moment, unit: CountingUnit, date: LocalDate): MilestoneProgress?
}
