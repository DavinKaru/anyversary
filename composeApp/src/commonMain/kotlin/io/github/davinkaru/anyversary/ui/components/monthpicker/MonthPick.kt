/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components.monthpicker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

/** Which cards the month picker shows. */
enum class MonthPickerVariant {
    /** Tinted cards, each with its birthstone: every kind of moment except remembrance. */
    BIRTHSTONE,

    /** Quiet neutral cards with the month's number: remembrance only. No gems, glint, tilt or haptics. */
    REMEMBRANCE,
    ;

    companion object {
        fun forKind(kind: MomentKind): MonthPickerVariant =
            if (kind == MomentKind.REMEMBRANCE) REMEMBRANCE else BIRTHSTONE
    }
}

/** The three parts of the date field, as the person has filled them in so far. */
data class DateParts(val day: Int?, val month: Int?, val year: Int?) {
    /**
     * These parts with [month] chosen. A day past the end of that month comes down to its last day
     * (31 becomes 30 in April; 30 becomes 29 in February, or 28 when the year is known and not a
     * leap year), as the calendar rules clamp months to their end everywhere else.
     */
    fun withMonth(month: Int): DateParts {
        require(month in 1..12) { "No month $month" }
        return copy(month = month, day = day?.coerceAtMost(daysIn(month, year)))
    }

    companion object {
        /** The days in [month]; February has 29 when the [year] isn't known yet. */
        fun daysIn(month: Int, year: Int?): Int = when (month) {
            2 -> if (year == null || isLeap(year)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }

        private fun isLeap(year: Int) = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
    }
}

/**
 * One visit to the month picker: it opens on [original], cards change [chosen], Done gives the date
 * with the chosen month ([done]) and a swipe down leaves the date as it was ([cancel]).
 */
class MonthPick(val original: DateParts) {
    /** The card picked so far: the field's month until another is tapped. */
    var chosen: Int? by mutableStateOf(original.month)
        private set

    /** Picks [month]; returns whether that changed the choice (and so whether to tick). */
    fun choose(month: Int): Boolean {
        require(month in 1..12) { "No month $month" }
        if (month == chosen) return false
        chosen = month
        return true
    }

    /**
     * Done: the date with the chosen month, its day clamped to fit. Unchanged when no other month
     * was picked, even if the day doesn't fit the month it already had.
     */
    fun done(): DateParts = chosen?.takeIf { it != original.month }?.let(original::withMonth) ?: original

    /** Swiped away: the date stays exactly as it was. */
    fun cancel(): DateParts = original
}

/** The tilt of the card picked first, before any other has been tapped, in degrees. */
const val FIRST_TILT_DEGREES = -4f

/**
 * A fresh tilt for the card just picked: 2.5 to 6 degrees, leaning the other way from [previous]
 * about three times in four, so a run of picks rocks back and forth rather than leaning one way.
 * Rounded to a tenth of a degree.
 */
fun nextTilt(previous: Float, random: Random = Random.Default): Float {
    val lastWay = if (previous == 0f) 1f else previous.sign
    val size = 2.5f + random.nextFloat() * 3.5f
    val way = if (random.nextFloat() < 0.75f) -lastWay else lastWay
    return (way * size * 10).roundToInt() / 10f
}
