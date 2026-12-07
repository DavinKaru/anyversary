/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.home

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.reminder.MilestoneSentence
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * One milestone on the timeline, with its sentence ("6 years married") and how far it is from
 * today: positive ahead, negative behind, 0 today.
 */
data class TimelineEntry(val milestone: Milestone, val sentence: MilestoneSentence, val daysFromToday: Long) {
    val moment: Moment get() = milestone.moment
}

/**
 * Every moment's milestones on one thread around today.
 *
 * @property upcoming milestones after today, the furthest first (it sits at the top).
 * @property today milestones landing today, the biggest first.
 * @property past milestones before today, the most recent first (just below today).
 */
data class TimelineSections(
    val upcoming: List<TimelineEntry>,
    val today: List<TimelineEntry>,
    val past: List<TimelineEntry>,
) {
    val isEmpty: Boolean get() = upcoming.isEmpty() && today.isEmpty() && past.isEmpty()
}

/** Builds the home timeline from the moments and the milestone engine. */
object HomeTimeline {
    /** How far ahead the timeline looks at first. Each moment's next milestone shows even when it's further. */
    const val HORIZON_DAYS: Int = 365

    /** The furthest the timeline reaches as it is scrolled up: a hundred years. */
    const val MAX_HORIZON_DAYS: Int = 36_525

    /**
     * How far ahead to look once the person scrolls near the top of what's there: twice as far, up
     * to [MAX_HORIZON_DAYS]; null when the timeline already reaches that far.
     */
    fun widerHorizon(days: Int): Int? = if (days >= MAX_HORIZON_DAYS) null else minOf(days * 2, MAX_HORIZON_DAYS)

    fun build(moments: List<Moment>, engine: MilestoneEngine, today: LocalDate, horizonDays: Int = HORIZON_DAYS): TimelineSections {
        val horizon = today.plus(horizonDays, DateTimeUnit.DAY)
        val ahead = object : ClosedRange<LocalDate> {
            override val start = today.plus(1, DateTimeUnit.DAY)
            override val endInclusive = horizon
        }
        val onToday = object : ClosedRange<LocalDate> {
            override val start = today
            override val endInclusive = today
        }
        fun entry(milestone: Milestone): TimelineEntry {
            val days = today.daysUntil(milestone.date).toLong()
            return TimelineEntry(milestone, MomentWording.timelineLine(milestone.moment, milestone, past = days < 0), days)
        }

        val upcoming = moments.flatMap { moment ->
            engine.milestonesIn(moment, ahead).ifEmpty { listOfNotNull(engine.nextMilestone(moment, today)) }
        }
        val todays = moments.flatMap { engine.milestonesIn(it, onToday) }
        val past = moments.flatMap { engine.passedMilestones(it, today) }

        // Ties on one day keep the moments' own order, so the thread doesn't shuffle between visits.
        val order = moments.withIndex().associate { (i, m) -> m.id to i }
        val byMoment = compareBy<Milestone> { order[it.moment.id] ?: 0 }
        return TimelineSections(
            upcoming = upcoming.sortedWith(compareByDescending<Milestone> { it.date }.then(byMoment)).map(::entry),
            today = todays.sortedWith(compareByDescending<Milestone> { it.size }.then(byMoment)).map(::entry),
            past = past.sortedWith(compareByDescending<Milestone> { it.date }.then(byMoment)).map(::entry),
        )
    }
}
