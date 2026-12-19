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
        val ahead = ahead(today, horizonDays)
        val onToday = span(today, today)
        return assemble(
            moments,
            upcoming = moments.map { entries(upcoming(it, engine, ahead, today), today) },
            todays = moments.map { entries(engine.milestonesIn(it, onToday), today) },
            past = moments.map { entries(engine.passedMilestones(it, today), today) },
        )
    }

    /** The days after [today] up to [horizonDays] ahead. */
    internal fun ahead(today: LocalDate, horizonDays: Int): ClosedRange<LocalDate> =
        span(today.plus(1, DateTimeUnit.DAY), today.plus(horizonDays, DateTimeUnit.DAY))

    /** [moment]'s milestones in [ahead], or just its next one when none fall there. */
    internal fun upcoming(moment: Moment, engine: MilestoneEngine, ahead: ClosedRange<LocalDate>, today: LocalDate): List<Milestone> =
        engine.milestonesIn(moment, ahead).ifEmpty { listOfNotNull(engine.nextMilestone(moment, today)) }

    internal fun span(start: LocalDate, endInclusive: LocalDate): ClosedRange<LocalDate> = object : ClosedRange<LocalDate> {
        override val start = start
        override val endInclusive = endInclusive
    }

    /** [milestones] as timeline entries, worded as of [today]. */
    internal fun entries(milestones: List<Milestone>, today: LocalDate): List<TimelineEntry> = milestones.map { milestone ->
        val days = today.daysUntil(milestone.date).toLong()
        TimelineEntry(milestone, MomentWording.timelineLine(milestone.moment, milestone, past = days < 0), days)
    }

    /**
     * The sections from each moment's own entries, given in the order of [moments], sorted. Shared
     * by [build] and [TimelineCache], so they can't differ.
     */
    internal fun assemble(
        moments: List<Moment>,
        upcoming: List<List<TimelineEntry>>,
        todays: List<List<TimelineEntry>>,
        past: List<List<TimelineEntry>>,
    ): TimelineSections {
        // Ties on one day keep the moments' own order, so the thread doesn't shuffle between visits.
        val order = moments.withIndex().associate { (i, m) -> m.id to i }
        val byMoment = compareBy<TimelineEntry> { order[it.moment.id] ?: 0 }
        return TimelineSections(
            upcoming = upcoming.flatten().sortedWith(compareByDescending<TimelineEntry> { it.milestone.date }.then(byMoment)),
            today = todays.flatten().sortedWith(compareByDescending<TimelineEntry> { it.milestone.size }.then(byMoment)),
            past = past.flatten().sortedWith(compareByDescending<TimelineEntry> { it.milestone.date }.then(byMoment)),
        )
    }
}
