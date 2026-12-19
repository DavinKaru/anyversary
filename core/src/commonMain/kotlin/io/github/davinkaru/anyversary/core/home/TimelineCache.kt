/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.home

import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * The home timeline, built moment by moment and kept, so a change rebuilds only what it touches:
 * one moment edited costs that moment's milestones, a wider reach costs only the milestones ahead,
 * and new defaults cost only the moments that follow them. [build] always equals
 * [HomeTimeline.build] for the same arguments (its tests check this through long runs of changes).
 *
 * Each moment's entries (its milestones, worded) are kept with everything they depend on: the moment itself, the rules
 * the engine counts it by, the engine (one per time zone), today, and for those ahead, the reach.
 * Any difference and they're asked for again. Not thread-safe: one call at a time.
 */
class TimelineCache {
    /** What one moment's milestones depend on, besides the reach. */
    private class Basis(val moment: Moment, val rules: MilestoneRules, val engine: MilestoneEngine, val today: LocalDate) {
        fun sameAs(other: Basis) = engine === other.engine && today == other.today && rules == other.rules && moment == other.moment
    }

    /** A moment's entries for today and the past (worded as of today), which don't depend on the reach. */
    private class Behind(val basis: Basis, val todays: List<TimelineEntry>, val past: List<TimelineEntry>)

    /** A moment's entries ahead, as far as [reach]. */
    private class Ahead(val basis: Basis, val reach: Int, val upcoming: List<TimelineEntry>)

    private val behind = HashMap<MomentId, Behind>()
    private val ahead = HashMap<MomentId, Ahead>()

    /** The timeline: the same as [HomeTimeline.build], reusing each moment's milestones where nothing they depend on changed. */
    fun build(moments: List<Moment>, engine: MilestoneEngine, today: LocalDate, reach: Int): TimelineSections {
        val range = HomeTimeline.ahead(today, reach)
        val onToday = HomeTimeline.span(today, today)
        val upcoming = ArrayList<List<TimelineEntry>>(moments.size)
        val todays = ArrayList<List<TimelineEntry>>(moments.size)
        val past = ArrayList<List<TimelineEntry>>(moments.size)
        for (moment in moments) {
            val basis = Basis(moment, engine.rulesFor(moment), engine, today)
            val forward = ahead[moment.id]?.takeIf { it.reach == reach && it.basis.sameAs(basis) }
                ?: Ahead(basis, reach, HomeTimeline.entries(HomeTimeline.upcoming(moment, engine, range, today), today)).also { ahead[moment.id] = it }
            val back = behind[moment.id]?.takeIf { it.basis.sameAs(basis) }
                ?: Behind(
                    basis,
                    HomeTimeline.entries(engine.milestonesIn(moment, onToday), today),
                    HomeTimeline.entries(engine.passedMilestones(moment, today), today),
                ).also { behind[moment.id] = it }
            upcoming += forward.upcoming
            todays += back.todays
            past += back.past
        }
        // Moments that have gone take their milestones with them.
        val ids = moments.mapTo(HashSet()) { it.id }
        ahead.keys.retainAll(ids)
        behind.keys.retainAll(ids)
        return HomeTimeline.assemble(moments, upcoming, todays, past)
    }

    /**
     * The part of the timeline around [today] that the first screen shows: what's ahead as if the
     * timeline reached [WINDOW_DAYS] days (each moment's next milestone when none fall there, as in
     * [build]), today's, and the last [WINDOW_DAYS] days. Quick, because it leaves out the years
     * further back; shown while [build] works out the rest. Not kept.
     */
    fun window(moments: List<Moment>, engine: MilestoneEngine, today: LocalDate): TimelineSections {
        val range = HomeTimeline.ahead(today, WINDOW_DAYS)
        val onToday = HomeTimeline.span(today, today)
        val from = today.minus(WINDOW_DAYS, DateTimeUnit.DAY)
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        return HomeTimeline.assemble(
            moments,
            upcoming = moments.map { HomeTimeline.entries(HomeTimeline.upcoming(it, engine, range, today), today) },
            todays = moments.map { HomeTimeline.entries(engine.milestonesIn(it, onToday), today) },
            past = moments.map { moment ->
                // As the engine's passed milestones are: after the moment's day, and never for a day without a year.
                if (moment.datePrecision == DatePrecision.NO_YEAR) {
                    emptyList()
                } else {
                    val start = maxOf(from, moment.date.plus(1, DateTimeUnit.DAY))
                    if (start > yesterday) emptyList() else HomeTimeline.entries(engine.milestonesIn(moment, HomeTimeline.span(start, yesterday)), today)
                }
            },
        )
    }

    companion object {
        /** How far either side of today the first window reaches, in days. */
        const val WINDOW_DAYS: Int = 60
    }
}
