/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CountRollTest {
    private fun DigitSlot.passes(): String = (0..steps).map { at(it) ?: ' ' }.joinToString("")

    @Test
    fun eachDigitRollsUpThroughTheOnesBetween() {
        assertEquals(listOf(" 1234", "2345", "5678901"), digitSlots("25", "451").map { it.passes() })
    }

    @Test
    fun aDigitThatStaysTheSameDoesNotRoll() {
        assertEquals(listOf(" 1234", "2", "5"), digitSlots("25", "425").map { it.passes() })
    }

    @Test
    fun oneOrTwoDigitsGrowToFiveWithTheirComma() {
        assertEquals(listOf(" 12", " 1234567890", " ,", " 1234567890", " 1234567890", "4567890"), digitSlots("4", "20,000").map { it.passes() })
        assertEquals("20,000", digitSlots("30", "20,000").map { it.at(it.steps) }.joinToString(""))
        assertEquals("30", digitSlots("30", "20,000").mapNotNull { it.at(0) }.joinToString(""))
    }

    @Test
    fun aCountWithNoDaysStartsFromNothing() {
        val slots = digitSlots("", "3,652")
        assertTrue(slots.all { it.at(0) == null })
        assertEquals("3,652", slots.map { it.at(it.steps) }.joinToString(""))
        assertNull(slots.first().from)
    }

    @Test
    fun atEitherEndOnlyOneWayShows() {
        val start = CountMotion(0f)
        assertEquals(listOf(1f, 0f, 0f, 0f, 0f), listOf(start.others, start.roll, start.grow, start.totalUnit, start.arriving))
        val end = CountMotion(1f)
        assertEquals(listOf(0f, 1f, 1f, 1f, 1f), listOf(end.others, end.roll, end.grow, end.totalUnit, end.arriving))
    }

    @Test
    fun theOldUnitIsGoneBeforeTheNewOneShows() {
        for (step in 0..100) {
            val motion = CountMotion(step / 100f)
            assertTrue(motion.others == 0f || motion.totalUnit == 0f, "both at $step%")
        }
    }

    // Widths close to the font's own: a digit about 0.64 of its size, less the tightening.
    private fun number(text: String) = text.length * 0.64f - (text.length - 1) * 0.03f
    private fun line(text: String, unit: Float) = CountLineWidth(number(text), unit)

    private val piano = listOf(line("1", 52f), line("2", 142f), line("25", 58f))

    @Test
    fun aPhoneOfTheDesignsWidthHasTheDesignsSizes() {
        val fit = CountFit.within(318f, piano, line("451", 58f), unitSize = 28f, dp = 1f)
        assertEquals(100f, fit.number)
        assertEquals(1f, fit.unitScale)
        assertEquals(276f, fit.height, 0.5f)
        assertEquals(168f, fit.total)
        assertEquals(32f, fit.totalTop, 1f)
        assertEquals(40f, 28f * fit.totalUnitScale, 0.01f)
        assertFalse(fit.totalUnitBeside)
    }

    @Test
    fun aSingleLineKeepsItsTotalOnOneLine() {
        val fit = CountFit.within(318f, listOf(line("10", 68f)), line("3,652", 58f), unitSize = 28f, dp = 1f)
        assertTrue(fit.totalUnitBeside)
        assertEquals(92f, fit.height, 0.01f)
    }

    @Test
    fun everyCountFitsItsWidthAndHeight() {
        // From a 320 pt phone to a wide one; units from the smallest to the largest text.
        for (width in listOf(248f, 288f, 318f, 358f)) for (unit in listOf(22f, 28f, 38f)) {
            val per = unit / 28f
            val fulls = listOf(
                piano.map { CountLineWidth(it.number, it.unit * per) },
                listOf(line("100", 68f * per), line("11", 142f * per), line("30", 58f * per)),
                listOf(line("3", 120f * per), line("4", 58f * per)),
                listOf(line("100", 68f * per)),
                listOf(line("1", 80f * per)),
            )
            for (full in fulls) for (total in listOf("30", "451", "9,988", "20,000", "36,525")) {
                val totalLine = line(total, 58f * per)
                val fit = CountFit.within(width, full, totalLine, unit, dp = 1f)
                val case = "$total at $width, unit $unit, ${full.size} lines"
                full.forEach { assertTrue(it.number * fit.number + 10f + it.unit * fit.unitScale <= width + 0.01f, "a line is cut: $case") }
                val end = if (fit.totalUnitBeside) fit.totalUnitLeft + totalLine.unit * fit.totalUnitScale else totalLine.number * fit.total
                assertTrue(end <= width + 0.01f, "the total is cut: $case")
                assertTrue(fit.totalTop >= -5f, "the total starts above the count: $case")
                assertTrue(fit.totalUnitMiddle + unit * fit.totalUnitScale / 2 <= fit.height + 0.01f, "the unit runs below: $case")
                assertTrue(fit.number > 24f, "too small to stand out: $case ${fit.number}")
            }
        }
    }

    @Test
    fun aSwipeIsTakenOnlyWhereTheCountCanGo() {
        val swipe = CountSwipe(justDays = false)
        assertTrue(swipe.takes(-1f))
        assertFalse(swipe.takes(1f), "at the full date, a swipe right is the deck's")
        swipe.moveTo(0.5f)
        assertTrue(swipe.takes(-1f) && swipe.takes(1f))
        swipe.moveTo(3f)
        assertTrue(abs(swipe.progress - 1f) < 0.0001f)
        assertFalse(swipe.takes(-1f), "at just the days, a swipe left is the deck's")
        assertTrue(swipe.takes(1f))
    }
}
