/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.counting

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * One way of counting time since a moment: days, weeks, months, years or full moons.
 *
 * Every way of counting is a module with this same contract, so the milestone engine never
 * needs to know how a unit is counted, and new ways can be plugged in.
 *
 * All dates are calendar dates with no time of day. A count only ever goes up: nothing has been
 * counted on or before the moment's own date.
 */
interface WayOfCounting {
    /** The unit this module counts in. */
    val unit: CountingUnit

    /**
     * How many whole units have been reached between [start] and [date]: the largest `n` with
     * `dateOf(start, n) <= date`, or 0 if there is none (including any [date] on or before [start]).
     */
    fun countAt(start: LocalDate, date: LocalDate): Long

    /** The date on which the count since [start] reaches [count]. [count] must be at least 1. */
    fun dateOf(start: LocalDate, count: Long): LocalDate
}

/** The standard ways of counting. Only full moons depend on [timeZone]. */
fun standardWaysOfCounting(timeZone: TimeZone): List<WayOfCounting> = listOf(
    DaysCounting,
    WeeksCounting,
    MonthsCounting,
    YearsCounting,
    FullMoonCounting(timeZone),
)

/** Whole days since the moment: 1,000 days. */
object DaysCounting : WayOfCounting {
    override val unit: CountingUnit = CountingUnit.DAYS

    override fun countAt(start: LocalDate, date: LocalDate): Long =
        maxOf(start.daysUntil(date), 0).toLong()

    override fun dateOf(start: LocalDate, count: Long): LocalDate {
        require(count >= 1) { "count must be at least 1, was $count" }
        return start.plus(count.toIntExactly(), DateTimeUnit.DAY)
    }
}

/** Whole weeks since the moment: 100 weeks is 700 days. */
object WeeksCounting : WayOfCounting {
    override val unit: CountingUnit = CountingUnit.WEEKS

    override fun countAt(start: LocalDate, date: LocalDate): Long =
        DaysCounting.countAt(start, date) / 7

    override fun dateOf(start: LocalDate, count: Long): LocalDate {
        require(count >= 1) { "count must be at least 1, was $count" }
        return start.plus(count.toIntExactly(), DateTimeUnit.WEEK)
    }
}

/**
 * Calendar months, always counted from the original date and clamped to the end of shorter
 * months: from 31 January, month 1 is 28 or 29 February and month 2 is 31 March.
 */
object MonthsCounting : WayOfCounting {
    override val unit: CountingUnit = CountingUnit.MONTHS

    override fun countAt(start: LocalDate, date: LocalDate): Long =
        countCalendarSteps(start, date, monthsPerStep = 1, this::dateOf)

    override fun dateOf(start: LocalDate, count: Long): LocalDate {
        require(count >= 1) { "count must be at least 1, was $count" }
        // kotlinx-datetime adds months from the original date and clamps to the month's last day.
        return start.plus(count.toIntExactly(), DateTimeUnit.MONTH)
    }
}

/**
 * Yearly anniversaries. A 29 February moment has its anniversary on 28 February in years that
 * aren't leap years, and on 29 February when they are.
 */
object YearsCounting : WayOfCounting {
    override val unit: CountingUnit = CountingUnit.YEARS

    override fun countAt(start: LocalDate, date: LocalDate): Long =
        countCalendarSteps(start, date, monthsPerStep = 12, this::dateOf)

    override fun dateOf(start: LocalDate, count: Long): LocalDate {
        require(count >= 1) { "count must be at least 1, was $count" }
        return start.plus(count.toIntExactly(), DateTimeUnit.YEAR)
    }
}

/**
 * Counts month-based steps by estimating from the calendar and correcting against [dateOf], so
 * the count always agrees with the clamped dates (a plain "whole months between" would say
 * 31 January to 29 February is 0 months).
 */
private fun countCalendarSteps(
    start: LocalDate,
    date: LocalDate,
    monthsPerStep: Int,
    dateOf: (LocalDate, Long) -> LocalDate,
): Long {
    if (date <= start) return 0
    val monthsApart = (date.year - start.year) * 12L + (date.month.ordinal - start.month.ordinal)
    var count = maxOf(monthsApart / monthsPerStep, 0)
    while (count > 0 && dateOf(start, count) > date) count--
    while (dateOf(start, count + 1) <= date) count++
    return count
}

internal fun Long.toIntExactly(): Int {
    require(this in Int.MIN_VALUE..Int.MAX_VALUE) { "$this is out of range" }
    return toInt()
}
