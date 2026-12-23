/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import kotlin.math.max
import kotlin.math.min

/**
 * One digit's place in the count as it goes from the days left over ("25") to all the days ("451"):
 * it rolls up from [from] (null for a place that wasn't there yet) to [to], through the digits
 * between, as a counter does. A thousands comma rolls straight in.
 */
internal data class DigitSlot(val from: Char?, val to: Char) {
    /** How many places it rolls: 5 to 1 is six (6, 7, 8, 9, 0, 1), and nothing to 4 is four (1, 2, 3, 4). */
    val steps: Int = when {
        !to.isDigit() -> if (from == to) 0 else 1
        from == null -> if (to == '0') 10 else to.digitToInt()
        else -> (to.digitToInt() - from.digitToInt() + 10) % 10
    }

    /** What shows [step] places into the roll, from 0 ([from]) to [steps] ([to]); null for nothing. */
    fun at(step: Int): Char? = when {
        step >= steps -> to
        step <= 0 -> from
        else -> ((from?.digitToInt() ?: 0) + step).mod(10).digitToChar()
    }
}

/** The places of [to], each with the digit of [from] it rolls from: both end at the ones. */
internal fun digitSlots(from: String, to: String): List<DigitSlot> {
    val extra = to.length - from.length
    require(extra >= 0) { "\"$from\" is longer than \"$to\"" }
    return to.mapIndexed { index, digit -> DigitSlot(from.getOrNull(index - extra), digit) }
}

/**
 * How everything stands when the swipe is [progress] of the way from the full date (0) to just the
 * days (1). Years and months are gone by just under halfway; the days number rolls all the way
 * across, and grows once they're on their way out.
 */
internal class CountMotion(progress: Float) {
    /** How much of the years, the months and the word beside the days shows. */
    val others: Float = 1f - smooth(progress / 0.45f)

    /** How far each digit has rolled. */
    val roll: Float = smooth(progress)

    /** How far the days number has grown and moved to its place. */
    val grow: Float = smooth((progress - 0.25f) / 0.75f)

    /** How much of the word with the total shows. */
    val totalUnit: Float = smooth((progress - 0.6f) / 0.4f)

    /** How much shows of a total with no days to grow from ("10 years"): it comes in as the others leave. */
    val arriving: Float = smooth((progress - 0.2f) / 0.5f)
}

private fun smooth(value: Float): Float {
    val v = value.coerceIn(0f, 1f)
    return v * v * (3 - 2 * v)
}

internal fun mix(from: Float, to: Float, amount: Float): Float = from + (to - from) * amount

/** A line of the count to be fitted: its number's width at a size of 1, and its unit's at the full unit size. */
internal class CountLineWidth(val number: Float, val unit: Float)

/**
 * The sizes and places of the count, all in pixels. The numbers are as large as the design has them,
 * or as large as fits: every line of the full date shares one size, set by its longest line. The
 * units keep the size the text setting gives them until the numbers would no longer stand out beside
 * them; then both shrink together.
 *
 * The count keeps one height whichever way it's showing, so nothing below it moves. The total stands
 * over its unit, in the height the full date takes. A full date of a single line ("10 years") has
 * no room for that, so its total stays on one line too, its unit beside it.
 *
 * @property number the size of the full date's numbers.
 * @property unitScale how far the units beside them are shrunk: 1 at their full size.
 * @property lineHeight the height of one line of the full date.
 * @property fullWidth how wide the full date is, at its longest line.
 * @property total the size of the total, and [totalTop] the top of its line.
 * @property totalUnitBeside whether the total's unit is beside it rather than under it; when it's
 *   under, [totalUnitMiddle] is the middle of its line.
 */
internal class CountFit private constructor(
    val number: Float,
    val unitScale: Float,
    val lineHeight: Float,
    val fullWidth: Float,
    val height: Float,
    val total: Float,
    val totalTop: Float,
    val totalUnitScale: Float,
    val totalUnitLeft: Float,
    val totalUnitMiddle: Float,
    val totalUnitBeside: Boolean,
) {
    companion object {
        /** The largest the full date's numbers and the total get, in dp. */
        const val NUMBER = 100f
        const val TOTAL = 168f

        /** The height of a line of the full date, for a number of 1. */
        private const val LINE = 0.92f

        /** Between a number and the unit beside it, in dp. */
        const val UNIT_GAP = 10f

        /** The total's unit under it: this much larger than the units beside, with its own line height. */
        private const val TOTAL_UNIT = 40f / 28f
        private const val UNIT_LINE = 1.2f
        private const val TOTAL_UNIT_GAP = 2f
        private const val TOTAL_UNIT_INDENT = 4f

        /** How the height left over is shared above and below the total: slightly more above. */
        private const val TOTAL_FROM_TOP = 32f / 58f

        /** A number is at least this many times its unit's size, unless its line is too long for that. */
        private const val STANDS_OUT = 1.6f

        /** The total grows from the days it was: it ends up at least this many times their size, where it fits. */
        private const val TOTAL_GROWS = 1.2f

        /**
         * Fits the count in [width]: the full date's [lines] and the [total] line. [unitSize] is the
         * size the units have at this text setting, and [dp] the pixels in a dp.
         */
        fun within(width: Float, lines: List<CountLineWidth>, total: CountLineWidth, unitSize: Float, dp: Float): CountFit {
            val gap = UNIT_GAP * dp
            val (number, unitScale) = sizes(width - gap, lines, unitSize, NUMBER * dp)
            val lineHeight = number * LINE
            val fullWidth = min(width, lines.maxOf { it.number * number + gap + it.unit * unitScale })
            val linesHeight = lineHeight * lines.size
            if (lines.size == 1) {
                val (size, scale) = sizes(width - gap, listOf(total), unitSize, number)
                return CountFit(
                    number, unitScale, lineHeight, fullWidth,
                    height = linesHeight,
                    total = size,
                    totalTop = (linesHeight - size) / 2,
                    totalUnitScale = scale,
                    totalUnitLeft = total.number * size + gap,
                    totalUnitMiddle = linesHeight / 2,
                    totalUnitBeside = true,
                )
            }
            val totalUnitScale = unitScale * TOTAL_UNIT
            val unitLine = unitSize * totalUnitScale * UNIT_LINE
            val under = TOTAL_UNIT_GAP * dp + unitLine
            val room = max(linesHeight - under, number * TOTAL_GROWS)
            val size = minOf(TOTAL * dp, width / total.number, room)
            val height = max(linesHeight, size + under)
            val top = (height - size - under) * TOTAL_FROM_TOP
            return CountFit(
                number, unitScale, lineHeight, fullWidth,
                height = height,
                total = size,
                totalTop = top,
                totalUnitScale = totalUnitScale,
                totalUnitLeft = TOTAL_UNIT_INDENT * dp,
                totalUnitMiddle = top + size + under - unitLine / 2,
                totalUnitBeside = false,
            )
        }

        /** The size of the numbers and the scale of the units that fit every one of [lines] in [room]. */
        private fun sizes(room: Float, lines: List<CountLineWidth>, unitSize: Float, largest: Float): Pair<Float, Float> {
            val size = min(largest, lines.minOf { (room - it.unit) / it.number })
            if (size >= unitSize * STANDS_OUT) return size to 1f
            // Number and unit shrink in step, the number STANDS_OUT times its unit.
            val both = min(largest, lines.minOf { room / (it.number + it.unit / unitSize / STANDS_OUT) })
            return both to min(1f, both / STANDS_OUT / unitSize)
        }
    }
}
