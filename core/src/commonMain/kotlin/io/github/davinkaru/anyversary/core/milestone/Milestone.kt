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
 * A milestone of a [Moment]: the day a round count in one unit is reached,
 * for example 1,000 days since "learning the piano".
 *
 * When several counts land on the same day for one moment they are merged into one milestone:
 * the biggest leads ([unit], [value], [size]) and the rest are listed in [alsoReached].
 *
 * @property moment the moment the milestone belongs to.
 * @property date the day the milestone is reached.
 * @property unit the unit of the leading count.
 * @property value the leading count reached in [unit], for example `1000`. Must be positive.
 *   `null` only for a birthday without a year: the day comes round every year, with no count.
 * @property size how much of a celebration the milestone deserves.
 * @property alsoReached other counts reached on the same day, biggest first.
 */
data class Milestone(
    val moment: Moment,
    val date: LocalDate,
    val unit: CountingUnit,
    val value: Long?,
    val size: MilestoneSize,
    val alsoReached: List<MilestoneCount> = emptyList(),
) {
    init {
        require(value == null || value > 0) { "A milestone's value must be positive, was $value." }
        require(value != null || unit == CountingUnit.YEARS) { "Only a yearly milestone can have no count." }
    }

    /** The leading count as a [MilestoneCount]. */
    val lead: MilestoneCount get() = MilestoneCount(unit, value, size)

    /** Every count reached on this day, the lead first. */
    val counts: List<MilestoneCount> get() = listOf(lead) + alsoReached
}

/**
 * One count reached on a milestone's day, for example 100 full moons.
 *
 * @property unit the unit counted in.
 * @property value the count reached. Must be positive; `null` as for [Milestone.value].
 * @property size how much of a celebration this count deserves on its own.
 */
data class MilestoneCount(
    val unit: CountingUnit,
    val value: Long?,
    val size: MilestoneSize,
) {
    init {
        require(value == null || value > 0) { "A milestone count must be positive, was $value." }
    }
}

/** How much of a celebration a [Milestone] deserves. */
enum class MilestoneSize {
    /** A quiet milestone shown as a card in the app, for example 300 days. Never notifies. */
    SMALL,

    /** A milestone worth a notification and a full celebration, for example 1,000 days or 10 years. */
    BIG,
}

/**
 * Where a moment stands between two milestones in one unit, for a progress bar such as
 * "10,000 days in 12 days".
 *
 * @property unit the unit being counted.
 * @property date the day this progress is for.
 * @property count the count reached on [date], for example 9,988 days; `null` for a birthday
 *   without a year, which has no count.
 * @property previous the latest milestone on or before [date] in [unit], or `null` if none yet.
 * @property next the next milestone after [date] in [unit].
 * @property fraction how far [date] is from [previous] (or the moment's date if there is none) to
 *   [next], measured in days, from 0.0 up to (but not including) 1.0.
 */
data class MilestoneProgress(
    val unit: CountingUnit,
    val date: LocalDate,
    val count: Long?,
    val previous: Milestone?,
    val next: Milestone,
    val fraction: Double,
)
