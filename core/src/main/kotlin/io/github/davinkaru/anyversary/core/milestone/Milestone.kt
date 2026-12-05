package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.LocalDate

/**
 * A milestone of a [Moment]: the day a round count in one unit is reached,
 * for example 1,000 days since "learning the piano".
 *
 * @property moment the moment the milestone belongs to.
 * @property date the day the milestone is reached.
 * @property unit the unit the milestone is counted in.
 * @property value the count reached in [unit], for example `1000`. Must be positive.
 * @property size how much of a celebration the milestone deserves.
 */
data class Milestone(
    val moment: Moment,
    val date: LocalDate,
    val unit: CountingUnit,
    val value: Long,
    val size: MilestoneSize,
) {
    init {
        require(value > 0) { "A milestone's value must be positive, was $value." }
    }
}

/** How much of a celebration a [Milestone] deserves. */
enum class MilestoneSize {
    /** A quiet, everyday milestone, for example 300 days. */
    SMALL,

    /** A milestone worth a real celebration, for example 1,000 days or 10 years. */
    BIG,
}
