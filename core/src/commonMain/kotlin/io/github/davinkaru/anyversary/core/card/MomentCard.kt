/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.card

import io.github.davinkaru.anyversary.core.home.TimelineEntry
import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.core.reminder.RevealSentence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * What a moment's card shows, counted in [unit]: its sentence with the big number in the middle
 * ("Sam is" / "9,988" / "days old"), the next milestone in that unit, and what's coming up across
 * every way the moment is counted.
 *
 * @property unit the unit the number is in; null for a birthday without a year, which has no count.
 * @property units the ways of counting the person can switch between, in chip order; empty when
 *   there's nothing to switch (a remembrance, which stays in years, or a birthday without a year).
 * @property next the next milestone in [unit] (or, without a count, the next birthday).
 * @property comingUp the next milestones across the moment's own ways of counting, soonest first:
 *   two for most moments ("Coming up for Sam"), three for a remembrance ("Days we'll mark").
 * @property firstYear a remembrance before its first remembrance day ([MomentCards.firstYear]):
 *   its card shows the date it's remembered since, not a count, and [next] is the first
 *   remembrance day.
 */
data class MomentCard(
    val moment: Moment,
    val unit: CountingUnit?,
    val units: List<CountingUnit>,
    val sentence: RevealSentence,
    val next: Milestone?,
    val daysUntilNext: Long?,
    val comingUp: List<TimelineEntry>,
    val firstYear: Boolean = false,
) {
    /**
     * A birthday without a year: a day that comes round, not a count. Its card shows the date as
     * the hero and the next day it falls on, with no units to switch, no perspective facts (no
     * span to compare) and no "That day" (no year), and offers to add the year. [comingUp] lists
     * the next days, each with its weekday and year
     * ([io.github.davinkaru.anyversary.core.reminder.MomentWording.weekdayDate]).
     */
    val everyYear: Boolean get() = moment.datePrecision == DatePrecision.NO_YEAR
}

object MomentCards {
    /** Every way of counting a card can switch to, in chip order. */
    val ALL_UNITS: List<CountingUnit> = listOf(
        CountingUnit.DAYS,
        CountingUnit.WEEKS,
        CountingUnit.MONTHS,
        CountingUnit.YEARS,
        CountingUnit.FULL_MOONS,
    )

    /** How many coming-up milestones most cards list. */
    const val COMING_UP = 2

    /** How many remembrance days a remembrance's card lists. */
    const val DAYS_WE_MARK = 3

    /**
     * The card for [moment] on [today], counted in [unit] (or [defaultUnit] when null). A
     * remembrance is always counted in years.
     */
    fun build(moment: Moment, engine: MilestoneEngine, today: LocalDate, unit: CountingUnit? = null): MomentCard {
        val shown = when {
            moment.datePrecision == DatePrecision.NO_YEAR -> null
            moment.kind == MomentKind.REMEMBRANCE -> CountingUnit.YEARS
            else -> unit ?: defaultUnit(moment, engine, today)
        }
        val value = shown?.let { engine.countAt(moment, it, today) }
        // A remembrance is counted in years, so its first year is its count being under 1.
        val firstYear = moment.kind == MomentKind.REMEMBRANCE && shown != null && (value ?: 0L) < 1L
        val next = engine.nextMilestone(moment, today, shown ?: CountingUnit.YEARS)
        return MomentCard(
            moment = moment,
            unit = shown,
            units = if (shown == null || moment.kind == MomentKind.REMEMBRANCE) emptyList() else ALL_UNITS,
            sentence = MomentWording.card(moment, shown ?: CountingUnit.YEARS, value, firstYear),
            next = next,
            daysUntilNext = next?.let { today.daysUntil(it.date).toLong() },
            comingUp = comingUp(moment, engine, today, if (moment.kind == MomentKind.REMEMBRANCE) DAYS_WE_MARK else COMING_UP),
            firstYear = firstYear,
        )
    }

    /**
     * A remembrance in its first year: before its first remembrance day, when not a whole year has
     * passed (including one added for today, or for a day still to come). Nothing is counted then,
     * so nothing reads "0 years"; from the first remembrance day on, it counts in years as usual.
     */
    fun firstYear(moment: Moment, engine: MilestoneEngine, today: LocalDate): Boolean =
        moment.kind == MomentKind.REMEMBRANCE &&
            moment.datePrecision != DatePrecision.NO_YEAR &&
            (engine.countAt(moment, CountingUnit.YEARS, today) ?: 0L) < 1L

    /**
     * The unit a card opens in: today's milestone if there is one, otherwise the next milestone's,
     * so the number on the card is the one about to change. But never a count of nothing: a moment
     * whose next milestone is its first year opens in days ("312 days", not "0 years"). Years for a
     * remembrance; null without a year.
     */
    fun defaultUnit(moment: Moment, engine: MilestoneEngine, today: LocalDate): CountingUnit? {
        if (moment.datePrecision == DatePrecision.NO_YEAR) return null
        if (moment.kind == MomentKind.REMEMBRANCE) return CountingUnit.YEARS
        val todays = engine.milestonesIn(moment, OneDay(today)).firstOrNull()
        val unit = (todays ?: engine.nextMilestone(moment, today))?.unit ?: CountingUnit.DAYS
        val nothingYet = todays == null && unit != CountingUnit.DAYS && (engine.countAt(moment, unit, today) ?: 0L) <= 0L
        return if (nothingYet) CountingUnit.DAYS else unit
    }

    /** The next [count] milestones after [today] across the moment's ways of counting, soonest first. */
    fun comingUp(moment: Moment, engine: MilestoneEngine, today: LocalDate, count: Int): List<TimelineEntry> {
        val found = ArrayList<TimelineEntry>(count)
        var after = today
        while (found.size < count) {
            val milestone = engine.nextMilestone(moment, after) ?: break
            found += TimelineEntry(
                milestone = milestone,
                sentence = MomentWording.timelineLine(moment, milestone),
                daysFromToday = today.daysUntil(milestone.date).toLong(),
            )
            after = milestone.date
        }
        return found
    }
}

/** A single day as a range, for asking the engine about today alone. */
private data class OneDay(val day: LocalDate) : ClosedRange<LocalDate> {
    override val start: LocalDate get() = day
    override val endInclusive: LocalDate get() = day
}

/** Which milestone a celebration shows. */
object Celebrations {
    /**
     * The milestone to celebrate for [moment]: today's (the biggest, if several), else the latest
     * one waiting from the days the app wasn't opened ([waiting]), else the latest one passed, so
     * the screen always has something true to show. Null for a moment with nothing passed yet.
     */
    fun milestoneFor(moment: Moment, engine: MilestoneEngine, today: LocalDate, waiting: List<Milestone> = emptyList()): Milestone? =
        engine.milestonesIn(moment, OneDay(today)).firstOrNull()
            ?: waiting.filter { it.moment.id == moment.id }.maxByOrNull { it.date }
            ?: engine.passedMilestones(moment, today).lastOrNull()
}
