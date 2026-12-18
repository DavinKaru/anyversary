/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components.monthpicker

import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MonthPickTest {

    @Test
    fun aDayPastTheNewMonthsEndComesDownToItsLastDay() {
        assertEquals(DateParts(30, 4, 2020), DateParts(31, 1, 2020).withMonth(4))
        assertEquals(DateParts(30, 9, null), DateParts(31, 8, null).withMonth(9))
        assertEquals(DateParts(29, 2, 2024), DateParts(31, 3, 2024).withMonth(2))
        assertEquals(DateParts(28, 2, 2023), DateParts(30, 6, 2023).withMonth(2))
        assertEquals(DateParts(28, 2, 1900), DateParts(29, 1, 1900).withMonth(2))
        assertEquals(DateParts(29, 2, 2000), DateParts(29, 1, 2000).withMonth(2))
        // Without a year yet, 29 February might be real: it stays.
        assertEquals(DateParts(29, 2, null), DateParts(31, 1, null).withMonth(2))
    }

    @Test
    fun aDayThatFitsIsLeftAlone() {
        assertEquals(DateParts(15, 2, 2023), DateParts(15, 12, 2023).withMonth(2))
        assertEquals(DateParts(30, 1, 2023), DateParts(30, 4, 2023).withMonth(1))
        assertEquals(DateParts(null, 4, 2023), DateParts(null, 1, 2023).withMonth(4))
        assertEquals(DateParts(31, 7, null), DateParts(31, null, null).withMonth(7))
    }

    @Test
    fun doneGivesTheChosenMonthWithTheDayClamped() {
        val pick = MonthPick(DateParts(31, 1, 2023))
        assertTrue(pick.choose(9))
        assertEquals(DateParts(30, 9, 2023), pick.done())
    }

    @Test
    fun onlyTheLastCardPickedCounts() {
        val pick = MonthPick(DateParts(31, null, 2023))
        pick.choose(2)
        pick.choose(11)
        pick.choose(5)
        assertEquals(DateParts(31, 5, 2023), pick.done())
    }

    @Test
    fun cancelLeavesTheDateUnchanged() {
        val original = DateParts(31, 1, 2023)
        val pick = MonthPick(original)
        pick.choose(4)
        pick.choose(2)
        assertSame(original, pick.cancel())
        assertEquals(DateParts(31, 1, 2023), pick.cancel())
    }

    @Test
    fun doneWithoutPickingChangesNothing() {
        val empty = DateParts(12, null, 1999)
        assertEquals(empty, MonthPick(empty).done())
        val filled = DateParts(31, 3, 1999)
        assertEquals(filled, MonthPick(filled).done())
        // A day that doesn't fit its month is left for the person to fix, not changed behind their back.
        val noSuchDay = DateParts(31, 4, 2023)
        assertEquals(noSuchDay, MonthPick(noSuchDay).done())
        val pick = MonthPick(noSuchDay)
        pick.choose(4)
        assertEquals(noSuchDay, pick.done())
    }

    @Test
    fun tappingTheChosenCardAgainIsNotAChange() {
        val pick = MonthPick(DateParts(1, 6, 2020))
        assertFalse(pick.choose(6))
        assertTrue(pick.choose(7))
        assertFalse(pick.choose(7))
    }

    @Test
    fun theRemembranceCardsAreForRemembranceOnly() {
        for (kind in MomentKind.entries) {
            val expected = if (kind == MomentKind.REMEMBRANCE) MonthPickerVariant.REMEMBRANCE else MonthPickerVariant.BIRTHSTONE
            assertEquals(expected, MonthPickerVariant.forKind(kind), "$kind")
        }
    }

    @Test
    fun everyMonthHasItsOwnBirthstone() {
        assertEquals(12, Birthstones.size)
        assertEquals(12, Birthstones.map { it.gem }.toSet().size)
    }

    @Test
    fun tiltsAreBetweenTwoAndAHalfAndSixDegreesAndMostlyFlip() {
        val random = Random(2026)
        var tilt = FIRST_TILT_DEGREES
        var flips = 0
        val picks = 4000
        repeat(picks) {
            val next = nextTilt(tilt, random)
            assertTrue(abs(next) in 2.5f..6f, "tilt $next")
            if (next.sign != tilt.sign) flips++
            tilt = next
        }
        // About three in four.
        assertTrue(flips.toFloat() / picks in 0.72f..0.78f, "flipped $flips of $picks")
    }
}
