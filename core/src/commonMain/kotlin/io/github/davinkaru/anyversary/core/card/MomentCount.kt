/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.card

import io.github.davinkaru.anyversary.core.counting.DaysCounting
import io.github.davinkaru.anyversary.core.counting.MonthsCounting
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * The time between two dates in calendar years, months and days, and the same time in days alone
 * ([totalDays]): 1 year, 2 months and 25 days, or 451 days.
 */
data class CalendarSpan(val years: Long, val months: Long, val days: Long, val totalDays: Long) {
    companion object {
        /**
         * From [start] to [date]. Whole months are counted from [start]'s own day, as the milestones
         * are, so a month or a year is reached here on the day its milestone arrives: from 31 January,
         * one month is reached on the last day of February, and from 29 February, one year is reached
         * on 28 February. The days are what's left after the last whole month. All zero on or before
         * [start].
         */
        fun between(start: LocalDate, date: LocalDate): CalendarSpan {
            val months = MonthsCounting.countAt(start, date)
            val lastWholeMonth = if (months == 0L) start else MonthsCounting.dateOf(start, months)
            return CalendarSpan(
                years = months / 12,
                months = months % 12,
                days = maxOf(lastWholeMonth.daysUntil(date), 0).toLong(),
                totalDays = DaysCounting.countAt(start, date),
            )
        }
    }
}

/** A number of the count and the words beside it: "2" and "months and". */
data class CountPart(val number: String, val unit: String)

/**
 * A moment's count as its card shows it: [lead] ("It’s been"), the [full] count a line to each unit
 * ("1 year" / "2 months and" / "25 days"), then [after] ("since you started learning the piano").
 * The full count can be switched for [total], the same time in days alone ("451 days").
 *
 * A unit at zero is left out of [full], and "and" follows the last unit but one. [lead] and [after]
 * may be empty.
 */
data class MomentCount(
    val lead: String,
    val full: List<CountPart>,
    val total: CountPart,
    val after: String,
) {
    /** Whether [total] says anything [full] doesn't: not under a month, when both are the same days. */
    val switches: Boolean get() = full != listOf(total)

    /** The days within [full] ("25"), which become [total] when it's switched; null when they're at zero. */
    val daysInFull: CountPart? get() = full.last().takeIf { it.unit == DAY || it.unit == DAYS }

    /** What a screen reader hears: "It’s been 1 year, 2 months and 25 days since you started running." */
    fun spoken(justDays: Boolean): String {
        val count = (if (justDays) listOf(total) else full).joinToString(", ") { "${it.number} ${it.unit}" }
            // "And" stands where a comma would: "2 months and 25 days".
            .replace(" and, ", " and ")
        val sentence = listOf(lead, count, after).filter { it.isNotEmpty() }.joinToString(" ")
        // A title may end in its own full stop, perhaps inside quotes or brackets.
        val ended = sentence.trimEnd('”', '’', '"', '\'', ')').lastOrNull()?.let { it in ".!?…" } == true
        return if (ended) sentence else "$sentence."
    }

    companion object {
        private const val DAY = "day"
        private const val DAYS = "days"

        /**
         * The count for [moment] on [today]. Null when its card doesn't count this way: a remembrance,
         * which stays in years, a birthday without a year, which has no count, and a moment that began
         * today, which reads "Today is where it begins."
         */
        fun of(moment: Moment, today: LocalDate): MomentCount? {
            if (moment.kind == MomentKind.REMEMBRANCE || moment.datePrecision == DatePrecision.NO_YEAR) return null
            val span = CalendarSpan.between(moment.date, today)
            if (span.totalDays <= 0L) return null
            val total = part(CountingUnit.DAYS, span.totalDays)
            val units = listOf(
                CountingUnit.YEARS to span.years,
                CountingUnit.MONTHS to span.months,
                CountingUnit.DAYS to span.days,
            ).filter { (_, value) -> value > 0L }.map { (unit, value) -> part(unit, value) }
            // The words around the count are the card's own sentence, whatever it counts in.
            val sentence = MomentWording.card(moment, CountingUnit.DAYS, span.totalDays)
            return MomentCount(
                lead = sentence.lead,
                full = units.mapIndexed { index, part -> if (index == units.size - 2) part.copy(unit = "${part.unit} and") else part },
                total = total,
                after = sentence.rest.removePrefix(total.unit).trim(),
            )
        }

        private fun part(unit: CountingUnit, value: Long): CountPart {
            val (number, name) = MomentWording.count(unit, value).split(' ', limit = 2)
            return CountPart(number, name)
        }
    }
}
