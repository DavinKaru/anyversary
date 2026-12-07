/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.counting.WayOfCounting
import io.github.davinkaru.anyversary.core.counting.standardWaysOfCounting
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * The milestone engine: [MilestoneCadence] applied to pluggable [WayOfCounting] modules, under each
 * moment's [MilestoneRules] (its own choices, or the app's [defaults]).
 *
 * @param waysOfCounting one module per [CountingUnit].
 * @param defaults the app-wide milestone settings, read each time so changes apply at once.
 */
class DefaultMilestoneEngine(
    waysOfCounting: List<WayOfCounting>,
    private val defaults: () -> MilestoneRules = { MilestoneRules.DEFAULTS },
) : MilestoneEngine {

    /** The standard engine. [timeZone] decides the local date of each full moon. */
    constructor(
        timeZone: TimeZone,
        defaults: () -> MilestoneRules = { MilestoneRules.DEFAULTS },
    ) : this(standardWaysOfCounting(timeZone), defaults)

    override fun rulesFor(moment: Moment): MilestoneRules = MilestoneRules.forMoment(moment, defaults())

    private val ways: Map<CountingUnit, WayOfCounting> = waysOfCounting.associateBy { it.unit }

    init {
        val missing = CountingUnit.entries.filterNot { it in ways }
        require(missing.isEmpty()) { "No way of counting for $missing." }
        require(ways.size == waysOfCounting.size) { "More than one way of counting for the same unit." }
    }

    override fun milestonesIn(moment: Moment, range: ClosedRange<LocalDate>): List<Milestone> {
        if (range.isEmpty()) return emptyList()
        if (moment.hasNoYear) {
            return (range.start.year..range.endInclusive.year)
                .map { year -> dayInYear(moment, year) }
                .filter { it in range }
                .map { date -> dayWithoutCount(moment, date) }
        }
        val rules = rulesFor(moment)
        val reached = rules.countingIn.flatMap { unit -> countsIn(moment, unit, range, rules) }
        return merge(moment, reached)
    }

    override fun countAt(moment: Moment, unit: CountingUnit, date: LocalDate): Long? =
        if (moment.hasNoYear) null else way(unit).countAt(moment.date, date)

    override fun nextMilestone(moment: Moment, after: LocalDate, unit: CountingUnit?): Milestone? {
        if (moment.hasNoYear) {
            return if (unit == null || unit == CountingUnit.YEARS) dayWithoutCount(moment, nextDayAfter(moment, after)) else null
        }
        val rules = rulesFor(moment)
        val units = if (unit != null) setOf(unit) else rules.countingIn
        val candidates = units.map { u -> nextIn(moment, u, after, rules) }
        val earliest = candidates.minOf { it.first }
        return merge(moment, candidates.filter { it.first == earliest }).single()
    }

    override fun passedMilestones(moment: Moment, asOf: LocalDate): List<Milestone> {
        if (moment.hasNoYear) return emptyList() // Without a year, the past can't be counted.
        val firstPossible = moment.date.plus(1, DateTimeUnit.DAY)
        val lastPassed = asOf.minus(1, DateTimeUnit.DAY)
        return milestonesIn(moment, DateSpan(firstPossible, lastPassed))
    }

    override fun progress(moment: Moment, unit: CountingUnit, date: LocalDate): MilestoneProgress? {
        if (moment.hasNoYear) return if (unit == CountingUnit.YEARS) progressWithoutYear(moment, date) else null

        val way = way(unit)
        val rules = rulesFor(moment)
        val count = way.countAt(moment.date, date)

        val previous = MilestoneCadence.previousAtOrBefore(unit, count, rules)?.let { value ->
            single(moment, way.dateOf(moment.date, value), unit, value)
        }
        val (nextDate, nextCount) = nextIn(moment, unit, date, rules)
        val next = Milestone(moment, nextDate, unit, nextCount.value, nextCount.size)

        val from = previous?.date ?: moment.date
        val span = from.daysUntil(nextDate)
        val done = from.daysUntil(date).coerceIn(0, span)
        return MilestoneProgress(
            unit = unit,
            date = date,
            count = count,
            previous = previous,
            next = next,
            fraction = done.toDouble() / span,
        )
    }

    // Birthdays without a year: the day comes round every year, with no count and no age.

    private val Moment.hasNoYear: Boolean get() = datePrecision == DatePrecision.NO_YEAR

    /** The birthday in [year]. 29 February falls on 28 February when [year] isn't a leap year. */
    private fun dayInYear(moment: Moment, year: Int): LocalDate {
        val month = moment.date.month
        val day = moment.date.day
        return if (month == Month.FEBRUARY && day == 29 && !isLeapYear(year)) {
            LocalDate(year, Month.FEBRUARY, 28)
        } else {
            LocalDate(year, month, day)
        }
    }

    private fun nextDayAfter(moment: Moment, after: LocalDate): LocalDate =
        dayInYear(moment, after.year).takeIf { it > after } ?: dayInYear(moment, after.year + 1)

    private fun previousDayOnOrBefore(moment: Moment, date: LocalDate): LocalDate =
        dayInYear(moment, date.year).takeIf { it <= date } ?: dayInYear(moment, date.year - 1)

    private fun dayWithoutCount(moment: Moment, date: LocalDate) =
        Milestone(moment, date, CountingUnit.YEARS, value = null, size = MilestoneSize.BIG)

    private fun progressWithoutYear(moment: Moment, date: LocalDate): MilestoneProgress {
        val previous = previousDayOnOrBefore(moment, date)
        val next = nextDayAfter(moment, date)
        return MilestoneProgress(
            unit = CountingUnit.YEARS,
            date = date,
            count = null,
            previous = dayWithoutCount(moment, previous),
            next = dayWithoutCount(moment, next),
            fraction = previous.daysUntil(date).toDouble() / previous.daysUntil(next),
        )
    }

    private fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

    /** Every milestone count in [unit] whose date falls in [range]. */
    private fun countsIn(
        moment: Moment,
        unit: CountingUnit,
        range: ClosedRange<LocalDate>,
        rules: MilestoneRules,
    ): List<Pair<LocalDate, MilestoneCount>> {
        val way = way(unit)
        val dayBefore = range.start.minus(1, DateTimeUnit.DAY)
        var value = MilestoneCadence.nextAfter(unit, way.countAt(moment.date, dayBefore), rules)
        val found = mutableListOf<Pair<LocalDate, MilestoneCount>>()
        while (true) {
            val date = way.dateOf(moment.date, value)
            if (date > range.endInclusive) break
            if (date >= range.start) found += date to count(unit, value)
            value = MilestoneCadence.nextAfter(unit, value, rules)
        }
        return found
    }

    /** The first milestone count in [unit] strictly after [after]. */
    private fun nextIn(moment: Moment, unit: CountingUnit, after: LocalDate, rules: MilestoneRules): Pair<LocalDate, MilestoneCount> {
        val way = way(unit)
        val value = MilestoneCadence.nextAfter(unit, way.countAt(moment.date, after), rules)
        return way.dateOf(moment.date, value) to count(unit, value)
    }

    /** Merges counts that land on the same day into one milestone each, biggest first. */
    private fun merge(moment: Moment, reached: List<Pair<LocalDate, MilestoneCount>>): List<Milestone> =
        reached
            .groupBy({ it.first }, { it.second })
            .entries
            .sortedBy { it.key }
            .map { (date, counts) ->
                val ordered = counts.sortedWith(BIGGEST_FIRST)
                val lead = ordered.first()
                Milestone(moment, date, lead.unit, lead.value, lead.size, alsoReached = ordered.drop(1))
            }

    private fun single(moment: Moment, date: LocalDate, unit: CountingUnit, value: Long): Milestone {
        val size = MilestoneCadence.sizeOf(unit, value)
        return Milestone(moment, date, unit, value, size)
    }

    private fun count(unit: CountingUnit, value: Long) =
        MilestoneCount(unit, value, MilestoneCadence.sizeOf(unit, value))

    private fun way(unit: CountingUnit): WayOfCounting = ways.getValue(unit)

    private data class DateSpan(
        override val start: LocalDate,
        override val endInclusive: LocalDate,
    ) : ClosedRange<LocalDate>

    companion object {
        /**
         * Which count leads when several land on the same day: big before small, then the
         * longer unit (an anniversary leads a day count).
         */
        val BIGGEST_FIRST: Comparator<MilestoneCount> =
            compareByDescending<MilestoneCount> { it.size == MilestoneSize.BIG }
                .thenBy { UNIT_PRIORITY.indexOf(it.unit) }

        private val UNIT_PRIORITY = listOf(
            CountingUnit.YEARS,
            CountingUnit.MONTHS,
            CountingUnit.FULL_MOONS,
            CountingUnit.WEEKS,
            CountingUnit.DAYS,
        )
    }
}
