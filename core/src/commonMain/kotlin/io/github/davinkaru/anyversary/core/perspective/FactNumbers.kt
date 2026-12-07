/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.perspective

import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * How numbers read on a card: approximate where the fact is a rate ("about 15,500", "nearly 2,000"),
 * exact where it's a count ("five times", "two"). English only for now.
 */
internal object FactNumbers {

    /**
     * An approximate amount. Just under a round number (one significant figure) reads "nearly":
     * 1,932 → "nearly 2,000". Otherwise "about", rounded to what a person would say: to the
     * nearest whole number under 100, ten under 1,000, hundred under 100,000, thousand under a
     * million, then "2.57 million".
     */
    fun about(value: Double): String {
        require(value >= 0) { "Amounts are never negative." }
        if (value >= NEARLY_FROM) {
            val round = nextRoundNumber(value)
            if (value < round && value >= NEARLY_SHARE * round) return "nearly ${large(round)}"
        }
        return "about ${large(friendly(value))}"
    }

    /** "once", "twice", "five times", "12 times". */
    fun times(count: Long): String = when (count) {
        1L -> "once"
        2L -> "twice"
        else -> "${count(count)} times"
    }

    /** One to nine in words, larger numbers in figures: "five", "12", "1,200". */
    fun count(count: Long): String =
        if (count in 1..9) SMALL[count.toInt()] else MomentWording.number(count)

    /** A length in metres, in the person's units: "about 10 cm", "about 1.9 m", "about 4 inches". */
    fun length(metres: Double, units: MeasurementSystem): String = when (units) {
        MeasurementSystem.METRIC -> when {
            metres < 1.0 -> "about ${(metres * 100).roundToLong()} cm"
            metres < 10.0 -> "about ${oneDecimal(metres)} m"
            else -> "${about(metres)} m"
        }
        MeasurementSystem.IMPERIAL -> {
            val inches = metres / METRES_PER_INCH
            val feet = metres / METRES_PER_FOOT
            when {
                inches < 23.5 -> inches.roundToLong().let { "about $it ${if (it == 1L) "inch" else "inches"}" }
                feet < 10.0 -> "about ${oneDecimal(feet)} feet"
                else -> "${about(feet)} feet"
            }
        }
    }

    /** The smallest number with one significant figure that is at least [value]: 1,932 → 2,000. */
    internal fun nextRoundNumber(value: Double): Double {
        val magnitude = 10.0.pow(floor(log10(value)))
        return ceil(value / magnitude - 1e-9) * magnitude
    }

    private fun friendly(value: Double): Double {
        val step = when {
            value < 100 -> 1.0
            value < 1_000 -> 10.0
            value < 100_000 -> 100.0
            value < 1_000_000 -> 1_000.0
            else -> 10.0.pow(floor(log10(value)) - 2) // three significant figures
        }
        return (value / step).roundToLong() * step
    }

    private fun large(value: Double): String = when {
        value >= 1e9 -> "${threeFigures(value / 1e9)} billion"
        value >= 1e6 -> "${threeFigures(value / 1e6)} million"
        else -> MomentWording.number(value.roundToLong())
    }

    private fun threeFigures(value: Double): String {
        val decimals = when {
            value >= 100 -> 0
            value >= 10 -> 1
            else -> 2
        }
        val scaled = (value * 10.0.pow(decimals)).roundToLong()
        val whole = scaled / 10.0.pow(decimals).toLong()
        val fraction = (scaled % 10.0.pow(decimals).toLong()).toString().padStart(decimals, '0').trimEnd('0')
        return if (fraction.isEmpty()) MomentWording.number(whole) else "${MomentWording.number(whole)}.$fraction"
    }

    private fun oneDecimal(value: Double): String {
        val tenths = (value * 10).roundToLong()
        return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    /** "Nearly" only for amounts that are counted in tens or more. */
    private const val NEARLY_FROM = 20.0

    /** "Nearly" covers the last tenth before a round number. */
    private const val NEARLY_SHARE = 0.9

    private const val METRES_PER_INCH = 0.0254
    private const val METRES_PER_FOOT = 0.3048

    private val SMALL = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")
}
