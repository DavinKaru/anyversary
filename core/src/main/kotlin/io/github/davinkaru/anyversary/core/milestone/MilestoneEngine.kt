package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.LocalDate

/**
 * Finds the milestones hiding in a [Moment].
 *
 * Implementations must be pure: the same moment and range always give the same result,
 * with no clock, storage or platform access.
 */
interface MilestoneEngine {
    /**
     * Returns the milestones of [moment] whose dates fall within [range], inclusive at both
     * ends, counted only in the units listed in [Moment.countingIn].
     *
     * Milestones are never before [Moment.date]. The result is ordered by [Milestone.date],
     * and is empty when no milestone falls in [range].
     */
    fun milestonesIn(moment: Moment, range: ClosedRange<LocalDate>): List<Milestone>
}
