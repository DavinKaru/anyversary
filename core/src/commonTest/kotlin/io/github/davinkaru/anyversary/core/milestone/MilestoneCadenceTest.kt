/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit.DAYS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.FULL_MOONS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.MONTHS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.WEEKS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.YEARS
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test

class MilestoneCadenceTest {

    @Test
    fun `the 1-2-5 series is a milestone in every unit`() {
        val series = listOf(1L, 2, 5, 10, 20, 50, 100, 200, 500, 1_000, 2_000, 5_000, 10_000, 20_000, 50_000, 100_000)
        for (unit in listOf(DAYS, WEEKS, MONTHS, FULL_MOONS)) {
            series.forEach { assertTrue(MilestoneCadence.isMilestone(unit, it), "$it $unit") }
        }
    }

    @Test
    fun `numbers between the series are not milestones`() {
        listOf(0L, 3, 4, 6, 9, 11, 15, 25, 99, 101, 150, 250, 365, 448, 999, 1_001, 1_500, 9_999 + 2).forEach {
            assertFalse(MilestoneCadence.isMilestone(DAYS, it), "$it days")
        }
    }

    @Test
    fun `every yearly anniversary is a milestone`() {
        (1L..120).forEach { assertTrue(MilestoneCadence.isMilestone(YEARS, it), "$it years") }
        assertFalse(MilestoneCadence.isMilestone(YEARS, 0))
    }

    @Test
    fun `repeated digits and counting runs from four digits are patterns`() {
        listOf(1_111L, 2_222, 5_555, 8_888, 11_111, 88_888, 111_111, 1_234, 12_345, 123_456).forEach {
            assertTrue(MilestoneCadence.isPattern(it), "$it")
            assertTrue(MilestoneCadence.isMilestone(DAYS, it), "$it days")
        }
    }

    @Test
    fun `short repeats - other runs and palindromes are not patterns`() {
        // 111 and 123 are too short; runs start at 1; palindromes are excluded by design;
        // all nines are left out because the round number lands the next day.
        listOf(11L, 111, 123, 2_345, 4_321, 1_001, 1_221, 2_002, 12_321, 1_235, 9_999, 99_999).forEach {
            assertFalse(MilestoneCadence.isPattern(it), "$it")
            assertFalse(MilestoneCadence.isMilestone(DAYS, it), "$it days")
        }
    }

    @Test
    fun `big means powers of ten from 100 - anniversaries and patterns`() {
        listOf(100L, 1_000, 10_000, 100_000).forEach { assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(DAYS, it), "$it") }
        listOf(1_111L, 1_234, 12_345).forEach { assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(DAYS, it), "$it") }
        listOf(1L, 2, 6, 10, 25).forEach { assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(YEARS, it), "$it years") }
        assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(FULL_MOONS, 100))
        assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(WEEKS, 100))
    }

    @Test
    fun `everything else in the series is small`() {
        listOf(1L, 2, 5, 10, 20, 50, 200, 500, 2_000, 5_000, 20_000, 50_000).forEach {
            assertEquals(MilestoneSize.SMALL, MilestoneCadence.sizeOf(DAYS, it), "$it")
        }
    }

    @Test
    fun `next milestone crosses series and pattern boundaries`() {
        val expected = mapOf(
            0L to 1L, 1L to 2L, 2L to 5L, 5L to 10L, 50L to 100L, 99L to 100L, 100L to 200L,
            448L to 500L, 500L to 1_000L, 999L to 1_000L, 1_000L to 1_111L, 1_111L to 1_234L,
            1_234L to 2_000L, 2_000L to 2_222L, 5_000L to 5_555L, 8_888L to 10_000L, 9_999L to 10_000L,
            10_000L to 11_111L, 11_111L to 12_345L, 12_345L to 20_000L,
        )
        expected.forEach { (from, next) -> assertEquals(next, MilestoneCadence.nextAfter(DAYS, from), "after $from") }
        assertEquals(7L, MilestoneCadence.nextAfter(YEARS, 6))
        assertEquals(1L, MilestoneCadence.nextAfter(YEARS, 0))
    }

    @Test
    fun `previous milestone at or before a count`() {
        assertNull(MilestoneCadence.previousAtOrBefore(DAYS, 0))
        assertEquals(1L, MilestoneCadence.previousAtOrBefore(DAYS, 1))
        assertEquals(200L, MilestoneCadence.previousAtOrBefore(DAYS, 448))
        assertEquals(500L, MilestoneCadence.previousAtOrBefore(DAYS, 999))
        assertEquals(1_111L, MilestoneCadence.previousAtOrBefore(DAYS, 1_200))
        assertEquals(8_888L, MilestoneCadence.previousAtOrBefore(DAYS, 9_988))
        assertEquals(6L, MilestoneCadence.previousAtOrBefore(YEARS, 6))
    }
}
