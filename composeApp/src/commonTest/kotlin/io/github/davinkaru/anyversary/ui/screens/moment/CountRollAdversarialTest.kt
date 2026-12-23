/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import androidx.compose.runtime.BroadcastFrameClock
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/** Tries to break the roll, the motion, the sizes and the swipe over far more cases than a card shows. */
class CountRollAdversarialTest {
    // The digits.

    private fun checkRoll(from: String, to: String) {
        val slots = digitSlots(from, to)
        val case = "\"$from\" to \"$to\""
        if (slots.size != to.length) fail("$case has ${slots.size} places")
        if (slots.mapNotNull { it.at(0) }.joinToString("") != from) fail("$case doesn't start as typed")
        if (slots.map { it.at(it.steps) }.joinToString("") != to) fail("$case doesn't end as typed")
        for (slot in slots) {
            if (slot.steps !in 0..10) fail("$case rolls ${slot.steps} places")
            if (slot.from == slot.to && slot.steps != 0) fail("$case rolls a digit that stays")
            if (slot.from != slot.to && slot.steps == 0) fail("$case swaps a digit without rolling")
            if (slot.at(-1) != slot.from || slot.at(slot.steps + 1) != slot.to) fail("$case runs past its ends")
            if (!slot.to.isDigit()) continue
            for (step in 1..slot.steps) {
                val before = slot.at(step - 1)?.digitToInt() ?: 0
                val now = slot.at(step) ?: fail("$case shows nothing at $step")
                if (now.digitToInt() != (before + 1) % 10) fail("$case doesn't count up one at a time at $step")
            }
        }
    }

    @Test
    fun everyDaysLeftRollsToEveryTotal() {
        val totals = (28L..4_000L) + listOf(9_999L, 10_000L, 10_001L, 20_000L, 36_525L, 99_999L, 100_000L, 374_734L)
        for (total in totals) {
            val to = MomentWording.number(total)
            checkRoll("", to)
            for (left in 1L..30L) if (left <= total) checkRoll(left.toString(), to)
        }
    }

    @Test
    fun aLongerNumberCannotRollToAShorterOne() {
        assertFailsWith<IllegalArgumentException> { digitSlots("100", "28") }
    }

    // The motion.

    private fun CountMotion.parts() = listOf(1f - others, roll, grow, totalUnit, arriving)

    @Test
    fun motionStaysInRangeAndOnlyGoesForward() {
        var last = CountMotion(-1f).parts()
        for (step in -1000..2000) {
            val parts = CountMotion(step / 1000f).parts()
            parts.forEachIndexed { index, part ->
                assertTrue(part in 0f..1f, "part $index is $part at $step")
                assertTrue(part >= last[index] - 0.00001f, "part $index goes back at $step")
                assertTrue(part - last[index] < 0.01f, "part $index jumps at $step")
            }
            last = parts
        }
    }

    @Test
    fun motionPastEitherEndIsTheEnd() {
        for (before in listOf(-0f, -0.001f, -5f, -Float.MAX_VALUE, Float.NEGATIVE_INFINITY)) assertEquals(CountMotion(0f).parts(), CountMotion(before).parts())
        for (after in listOf(1.001f, 5f, Float.MAX_VALUE, Float.POSITIVE_INFINITY)) assertEquals(CountMotion(1f).parts(), CountMotion(after).parts())
    }

    @Test
    fun yearsAndMonthsAreGoneByHalfway() {
        for (step in 500..1000) assertEquals(0f, CountMotion(step / 1000f).others)
    }

    // The sizes. Digits as wide as Fraunces has them (or a little either way), and a narrow comma.

    private fun number(text: String, digit: Float) = text.sumOf { (if (it == ',') 0.28f else digit).toDouble() }.toFloat() - (text.length - 1) * 0.03f

    private class Sized(val case: String, val width: Float, val dp: Float, val unitSize: Float, val lines: List<CountLineWidth>, val total: CountLineWidth, val fit: CountFit)

    private val fulls = listOf(
        listOf("1 year", "2 months and", "25 days"),
        listOf("88 years", "11 months and", "30 days"),
        listOf("100 years", "11 months and", "28 days"),
        listOf("1,026 years", "10 months and", "20 days"),
        listOf("3 years and", "4 days"),
        listOf("99 years and", "11 months"),
        listOf("11 months and", "30 days"),
        listOf("1 month"),
        listOf("10 years"),
        listOf("100 years"),
    )

    private fun everySize(check: (Sized) -> Unit) {
        for (dp in listOf(1f, 2.625f, 3f)) for (width in 240..440 step 8) for (unit in listOf(20f, 24f, 28f, 32f, 38f)) for (digit in listOf(0.5f, 0.6f, 0.68f)) {
            for (full in fulls) for (total in listOf("28", "30", "365", "451", "1,111", "9,988", "20,000", "36,525", "374,734")) {
                val unitSize = unit * dp
                fun line(text: String) = text.split(' ', limit = 2).let { (n, u) -> CountLineWidth(number(n, digit), u.length * 0.5f * unitSize) }
                val lines = full.map { line(it) }
                val totalLine = line("$total days")
                val fit = CountFit.within(width * dp, lines, totalLine, unitSize, dp)
                check(Sized("$full to $total at $width dp, unit $unit, digit $digit, density $dp", width * dp, dp, unitSize, lines, totalLine, fit))
            }
        }
    }

    @Test
    fun everySizeIsARealSize() = everySize { with(it.fit) {
        val sizes = listOf(number, unitScale, lineHeight, fullWidth, height, total, totalUnitScale, totalUnitLeft, totalUnitMiddle)
        if (!sizes.all { size -> size.isFinite() && size > 0f } || !totalTop.isFinite()) fail("$sizes, top $totalTop: ${it.case}")
        if (number > CountFit.NUMBER * it.dp + SLACK || total > CountFit.TOTAL * it.dp + SLACK) fail("larger than the design: ${it.case}")
        if (unitScale > 1f) fail("the units grow: ${it.case}")
    } }

    @Test
    fun nothingIsCutAtEitherEnd() = everySize { with(it.fit) {
        val slack = SLACK * it.dp
        for (line in it.lines) {
            val end = line.number * number + CountFit.UNIT_GAP * it.dp + line.unit * unitScale
            if (end > it.width + slack || end > fullWidth + slack) fail("a line ends at $end of ${it.width}, laid out $fullWidth: ${it.case}")
        }
        if (it.total.number * total > it.width + slack) fail("the total is cut: ${it.case}")
        if (totalUnitLeft + it.total.unit * totalUnitScale > it.width + slack) fail("the total's unit is cut: ${it.case}")
        if (lineHeight * it.lines.size > height + slack) fail("the full date is taller than the count: ${it.case}")
        // The digits themselves are about 0.7 of their size, centred on their line.
        val middle = totalTop + total / 2
        if (middle - total * 0.35f < -slack || middle + total * 0.35f > height + slack) fail("the total stands outside the count: ${it.case}")
        val half = it.unitSize * totalUnitScale / 2
        if (totalUnitMiddle - half < -slack || totalUnitMiddle + half > height + slack) fail("the total's unit stands outside the count: ${it.case}")
        if (!totalUnitBeside && middle + total * 0.35f > totalUnitMiddle) fail("the total runs over its unit: ${it.case}")
    } }

    @Test
    fun theDaysGrowIntoTheTotalUnlessItFillsTheWidth() = everySize { with(it.fit) {
        if (it.lines.size == 1) return@with
        val fillsWidth = it.total.number * total >= it.width - SLACK * it.dp
        if (!fillsWidth && total < number * 1.2f - SLACK * it.dp) fail("the total is $total from $number: ${it.case}")
    } }

    @Test
    fun theDaysNumberIsNeverCutOnTheWay() {
        // Each full date with a total it really has. At rest the count keeps to its width; on the way
        // the number may lean a little into the card's side padding, but no further.
        val counts = listOf(
            listOf("1 year", "2 months and", "1 day") to "427",
            listOf("2 years", "11 months and", "1 day") to "1,066",
            listOf("3 years and", "4 days") to "1,099",
            listOf("28 years and", "11 days") to "10,237",
            listOf("54 years", "9 months and", "4 days") to "20,000",
            listOf("99 years and", "11 days") to "36,170",
        )
        for ((full, total) in counts) for (width in 240..440 step 8) for (unit in listOf(20f, 28f, 38f)) for (digit in listOf(0.5f, 0.6f, 0.68f)) {
            fun line(text: String) = text.split(' ', limit = 2).let { (n, u) -> CountLineWidth(number(n, digit), u.length * 0.5f * unit) }
            val lines = full.map { line(it) }
            val totalLine = line("$total days")
            val fit = CountFit.within(width.toFloat(), lines, totalLine, unit, 1f)
            for (step in 0..100) {
                // As it's drawn: its width follows the roll, its size the growth.
                val motion = CountMotion(step / 100f)
                val end = mix(lines.last().number, totalLine.number, motion.roll) * mix(fit.number, fit.total, motion.grow)
                if (end > width + LEAN) fail("at $step% it ends at $end of $width: $full to $total, unit $unit, digit $digit")
            }
        }
    }

    @Test
    fun theHeightDependsOnlyOnTheCountAndNotOnItsDensity() {
        val lines = listOf(CountLineWidth(0.6f, 60f), CountLineWidth(1.2f, 58f))
        val total = CountLineWidth(2.7f, 58f)
        val one = CountFit.within(300f, lines, total, 28f, 1f)
        val three = CountFit.within(900f, lines.map { CountLineWidth(it.number, it.unit * 3) }, CountLineWidth(2.7f, 174f), 84f, 3f)
        assertEquals(one.height * 3, three.height, 0.01f)
        assertEquals(one.number * 3, three.number, 0.01f)
        assertEquals(one.total * 3, three.total, 0.01f)
        assertEquals(one.totalTop * 3, three.totalTop, 0.01f)
    }

    @Test
    fun aWiderCardNeverMakesTheNumbersSmaller() {
        for (unit in listOf(22f, 28f, 38f)) {
            var last = 0f
            var lastTotal = 0f
            for (width in 160..440) {
                val lines = listOf(CountLineWidth(1.7f, unit * 2.5f), CountLineWidth(1.1f, unit * 5f), CountLineWidth(1.2f, unit * 2f))
                val fit = CountFit.within(width.toFloat(), lines, CountLineWidth(3f, unit * 2f), unit, 1f)
                assertTrue(fit.number >= last - SLACK, "the numbers at $width, unit $unit: $last to ${fit.number}")
                assertTrue(fit.total >= lastTotal - SLACK, "the total at $width, unit $unit: $lastTotal to ${fit.total}")
                assertTrue(fit.number - last < 5f || width == 160, "the numbers jump at $width, unit $unit: $last to ${fit.number}")
                last = fit.number
                lastTotal = fit.total
            }
        }
    }

    // The swipe.

    /** Settles on frames sent by hand, 16 ms apart, and nothing else. */
    private class Frames {
        private val clock = BroadcastFrameClock()
        private var now = 0L
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined + clock)

        fun next() {
            now += 16_000_000L
            clock.sendFrame(now)
        }
    }

    private fun frames(use: Frames.() -> Unit) {
        val frames = Frames()
        try {
            frames.use()
        } finally {
            frames.scope.cancel()
        }
    }

    @Test
    fun aSettleLandsExactlyAndOnlyGoesForward() = frames {
        for (from in listOf(0f, 0.01f, 0.3f, 0.99f)) {
            val swipe = CountSwipe(justDays = false)
            swipe.moveTo(from)
            swipe.settle(true, scope, still = false)
            assertTrue(swipe.justDays, "it says where it's going at once")
            assertEquals(from, swipe.progress, "nothing moves before a frame")
            repeat(60) {
                val last = swipe.progress
                next()
                assertTrue(swipe.progress in last..1f, "from $from: $last to ${swipe.progress}")
            }
            assertEquals(1f, swipe.progress)
            assertFalse(swipe.takes(-1f), "it has landed, so the deck takes the next swipe")
        }
    }

    @Test
    fun aShortSwipeSettlesBack() = frames {
        for (days in listOf(false, true)) {
            val swipe = CountSwipe(days)
            swipe.moveTo(if (days) 0.85f else 0.15f)
            swipe.settle(swipe.justDays, scope, still = false)
            repeat(60) { next() }
            assertEquals(if (days) 1f else 0f, swipe.progress)
            assertEquals(days, swipe.justDays)
        }
    }

    @Test
    fun aFingerStopsASettleWhereItIs() = frames {
        val swipe = CountSwipe(justDays = false)
        swipe.settle(true, scope, still = false)
        repeat(8) { next() }
        swipe.hold()
        val held = swipe.progress
        assertTrue(held > 0f && held < 1f)
        repeat(60) { next() }
        assertEquals(held, swipe.progress, "nothing moves it from under the finger")
        swipe.moveTo(held - 0.1f)
        swipe.settle(false, scope, still = false)
        repeat(60) { next() }
        assertEquals(0f, swipe.progress)
    }

    @Test
    fun theLastTapOfManyWins() = frames {
        val swipe = CountSwipe(justDays = false)
        repeat(7) {
            swipe.settle(!swipe.justDays, scope, still = false)
            repeat(3) { next() }
        }
        repeat(60) { next() }
        assertTrue(swipe.justDays)
        assertEquals(1f, swipe.progress)
    }

    @Test
    fun withNothingMovingItSwapsAtOnce() = frames {
        val swipe = CountSwipe(justDays = false)
        swipe.settle(true, scope, still = true)
        assertEquals(1f, swipe.progress)
        swipe.settle(false, scope, still = true)
        assertEquals(0f, swipe.progress)
        // Turned on part-way through a settle.
        swipe.settle(true, scope, still = false)
        repeat(5) { next() }
        swipe.settle(false, scope, still = true)
        assertEquals(0f, swipe.progress)
        repeat(60) { next() }
        assertEquals(0f, swipe.progress)
    }

    @Test
    fun aSwipeStaysBetweenTheTwo() {
        val swipe = CountSwipe(justDays = false)
        for (to in listOf(-3f, Float.NEGATIVE_INFINITY, -0.0001f)) {
            swipe.moveTo(to)
            assertTrue(abs(swipe.progress) == 0f, "$to")
            assertFalse(swipe.takes(1f))
        }
        for (to in listOf(1.0001f, 9f, Float.POSITIVE_INFINITY)) {
            swipe.moveTo(to)
            assertEquals(1f, swipe.progress)
            assertFalse(swipe.takes(-1f))
        }
        assertFalse(swipe.justDays, "following a finger doesn't decide which way it rests")
    }

    @Test
    fun aRestoredCountIsAtRest() {
        for (days in listOf(false, true)) {
            val swipe = CountSwipe.Saver.restore(days) ?: fail("not restored")
            assertEquals(days, swipe.justDays)
            assertEquals(if (days) 1f else 0f, swipe.progress)
        }
    }

    private companion object {
        /** A rounding error's worth, in dp. */
        const val SLACK = 0.05f

        /** How far past its width the number may lean in mid-swipe, in dp: well within the card's padding. */
        const val LEAN = 4f
    }
}
