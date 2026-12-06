package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.LocalDate

/**
 * Finds the milestones hiding in a [Moment] (docs/DECISIONS.md § "Milestone engine").
 *
 * Implementations must be pure: the same moment and dates always give the same result, with no
 * clock, storage or platform access. "Today" is always passed in.
 *
 * Functions that list milestones use only the moment's enabled ways of counting
 * ([Moment.countingIn]). Functions that take a [CountingUnit] work for any unit, so a moment card
 * can switch between days, weeks, months, years and full moons.
 */
interface MilestoneEngine {
    /**
     * Returns the milestones of [moment] whose dates fall within [range], inclusive at both
     * ends, counted only in the units listed in [Moment.countingIn].
     *
     * Milestones are never on or before [Moment.date]. Counts that land on the same day are merged
     * into one [Milestone], biggest first. The result is ordered by [Milestone.date] and is empty
     * when no milestone falls in [range].
     */
    fun milestonesIn(moment: Moment, range: ClosedRange<LocalDate>): List<Milestone>

    /** How many whole [unit]s have been reached by [date], for example 9,988 days or 98 full moons. */
    fun countAt(moment: Moment, unit: CountingUnit, date: LocalDate): Long

    /**
     * The first milestone strictly after [date]: in [unit] if given, otherwise across the moment's
     * enabled ways of counting (merged if several land on that day). `null` only when no way of
     * counting is enabled.
     */
    fun nextMilestone(moment: Moment, after: LocalDate, unit: CountingUnit? = null): Milestone?

    /**
     * Milestones already passed before [asOf] (not including [asOf] itself, which is "today"),
     * oldest first, across the moment's enabled ways of counting. Used for the reveal after adding
     * a moment.
     */
    fun passedMilestones(moment: Moment, asOf: LocalDate): List<Milestone>

    /** Where [date] sits between the previous and next milestone in [unit]. */
    fun progress(moment: Moment, unit: CountingUnit, date: LocalDate): MilestoneProgress
}
