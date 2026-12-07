/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.CountingUnit.DAYS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.FULL_MOONS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.MONTHS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.WEEKS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.YEARS
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test

class MilestoneCadenceTest {
    private val defaults = MilestoneRules.DEFAULTS
    private val repeating = MilestoneRules(extras = setOf(MilestoneExtra.REPEATING))
    private val sequences = MilestoneRules(extras = setOf(MilestoneExtra.SEQUENCES))
    private val everything = MilestoneRules(extras = MilestoneExtra.entries.toSet())

    /** Every milestone count in [unit] from [from] (exclusive) to [to] (inclusive). */
    private fun counts(unit: CountingUnit, from: Long, to: Long, rules: MilestoneRules): List<Long> =
        generateSequence(MilestoneCadence.nextAfter(unit, from, rules)) { MilestoneCadence.nextAfter(unit, it, rules) }
            .takeWhile { it <= to }
            .toList()

    @Test
    fun `the 1-2-5 series is a milestone in every unit`() {
        val series = listOf(1L, 2, 5, 10, 20, 50, 100, 200, 500, 1_000, 2_000, 5_000, 10_000, 20_000, 50_000, 100_000)
        for (unit in listOf(DAYS, WEEKS, MONTHS, FULL_MOONS)) {
            series.forEach { assertTrue(MilestoneCadence.isMilestone(unit, it, defaults), "$it $unit") }
        }
    }

    @Test
    fun `every anniversary is a milestone`() {
        (1L..120).forEach { assertTrue(MilestoneCadence.isMilestone(YEARS, it, defaults), "$it years") }
        assertFalse(MilestoneCadence.isMilestone(YEARS, 0))
    }

    @Test
    fun `with the defaults 5000 to 10000 days is every thousand`() {
        assertEquals(listOf(5_000L, 6_000, 7_000, 8_000, 9_000, 10_000), counts(DAYS, 4_999, 10_000, defaults))
        assertTrue(MilestoneCadence.isMilestone(DAYS, 5_000, defaults))
    }

    @Test
    fun `round numbers start after 1000 days and after 100 of the other units`() {
        assertEquals(listOf(100L, 200, 500, 1_000, 2_000, 3_000, 4_000, 5_000), counts(DAYS, 50, 5_000, defaults))
        for (unit in listOf(WEEKS, MONTHS, FULL_MOONS)) {
            assertEquals(listOf(50L, 100, 200, 300, 400, 500, 600, 700), counts(unit, 20, 700, defaults), "$unit")
        }
        // Before the step, the 1-2-5 series alone: no 150 weeks, no 1,500 days.
        assertFalse(MilestoneCadence.isMilestone(WEEKS, 150, defaults))
        assertFalse(MilestoneCadence.isMilestone(DAYS, 1_500, defaults))
    }

    @Test
    fun `round numbers are always counted - whatever else is on`() {
        for (rules in listOf(defaults, repeating, sequences, everything)) {
            listOf(3_000L, 4_000, 11_000).forEach { assertTrue(MilestoneCadence.isMilestone(DAYS, it, rules), "$it days") }
            listOf(300L, 400).forEach { assertTrue(MilestoneCadence.isMilestone(WEEKS, it, rules), "$it weeks") }
        }
    }

    @Test
    fun `repeating numbers add 5555 to 8888 but never 9999`() {
        val withRepeating = MilestoneRules(extras = setOf(MilestoneExtra.REPEATING))
        assertEquals(
            listOf(5_555L, 6_000, 6_666, 7_000, 7_777, 8_000, 8_888, 9_000, 10_000),
            counts(DAYS, 5_000, 10_000, withRepeating),
        )
        assertEquals(
            listOf(5_000L, 5_555, 6_000, 6_666, 7_000, 7_777, 8_000, 8_888, 9_000, 10_000),
            counts(DAYS, 4_999, 10_000, withRepeating),
        )
        assertFalse(MilestoneCadence.isMilestone(DAYS, 9_999, everything))
        assertFalse(MilestoneCadence.isMilestone(DAYS, 99_999, everything))
    }

    @Test
    fun `repeating numbers and sequences only count when switched on`() {
        listOf(1_111L, 2_222, 11_111, 88_888).forEach {
            assertFalse(MilestoneCadence.isMilestone(DAYS, it, defaults), "$it")
            assertTrue(MilestoneCadence.isMilestone(DAYS, it, repeating), "$it")
            assertFalse(MilestoneCadence.isMilestone(DAYS, it, sequences), "$it")
        }
        listOf(1_234L, 12_345, 123_456).forEach {
            assertFalse(MilestoneCadence.isMilestone(DAYS, it, defaults), "$it")
            assertTrue(MilestoneCadence.isMilestone(DAYS, it, sequences), "$it")
            assertFalse(MilestoneCadence.isMilestone(DAYS, it, repeating), "$it")
        }
    }

    @Test
    fun `short runs - palindromes and descending runs are never milestones`() {
        listOf(111L, 123, 1_001, 1_221, 4_321, 1_112, 2_345).forEach {
            assertFalse(MilestoneCadence.isMilestone(DAYS, it, everything), "$it days")
        }
    }

    @Test
    fun `sizes - powers of ten - anniversaries - repeating numbers and sequences are big`() {
        listOf(100L, 1_000, 10_000, 100_000).forEach { assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(DAYS, it), "$it") }
        listOf(1_111L, 7_777, 1_234, 12_345).forEach { assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(DAYS, it), "$it") }
        listOf(1L, 2, 6, 10, 25).forEach { assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(YEARS, it), "$it years") }
        assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(FULL_MOONS, 100))
        assertEquals(MilestoneSize.BIG, MilestoneCadence.sizeOf(WEEKS, 100))
    }

    @Test
    fun `round numbers and the rest of the series are small - never notified`() {
        listOf(1L, 2, 5, 10, 20, 50, 200, 500, 2_000, 5_000).forEach {
            assertEquals(MilestoneSize.SMALL, MilestoneCadence.sizeOf(DAYS, it), "$it days")
        }
        listOf(3_000L, 4_000, 6_000, 9_000, 11_000).forEach {
            assertEquals(MilestoneSize.SMALL, MilestoneCadence.sizeOf(DAYS, it), "$it days")
        }
        listOf(300L, 400, 600).forEach { assertEquals(MilestoneSize.SMALL, MilestoneCadence.sizeOf(WEEKS, it), "$it weeks") }
    }

    @Test
    fun `the next milestone`() {
        val expected = listOf(
            0L to 1L, 1L to 2L, 2L to 5L, 5L to 10L, 99L to 100L, 100L to 200L,
            448L to 500L, 500L to 1_000L, 999L to 1_000L, 1_000L to 2_000L, 2_000L to 3_000L, 9_988L to 10_000L,
        )
        expected.forEach { (from, next) -> assertEquals(next, MilestoneCadence.nextAfter(DAYS, from, defaults), "after $from") }
        assertEquals(1_111L, MilestoneCadence.nextAfter(DAYS, 1_000, repeating))
        assertEquals(1_234L, MilestoneCadence.nextAfter(DAYS, 1_000, sequences))
        assertEquals(7L, MilestoneCadence.nextAfter(YEARS, 6))
        assertEquals(1L, MilestoneCadence.nextAfter(YEARS, 0))
    }

    @Test
    fun `the previous milestone`() {
        assertNull(MilestoneCadence.previousAtOrBefore(DAYS, 0))
        assertEquals(1L, MilestoneCadence.previousAtOrBefore(DAYS, 1))
        assertEquals(200L, MilestoneCadence.previousAtOrBefore(DAYS, 448))
        assertEquals(500L, MilestoneCadence.previousAtOrBefore(DAYS, 999))
        assertEquals(1_000L, MilestoneCadence.previousAtOrBefore(DAYS, 1_200, defaults))
        assertEquals(1_111L, MilestoneCadence.previousAtOrBefore(DAYS, 1_200, repeating))
        assertEquals(9_000L, MilestoneCadence.previousAtOrBefore(DAYS, 9_988, defaults))
        assertEquals(8_888L, MilestoneCadence.previousAtOrBefore(DAYS, 8_900, everything))
        assertEquals(300L, MilestoneCadence.previousAtOrBefore(WEEKS, 399, defaults))
        assertEquals(6L, MilestoneCadence.previousAtOrBefore(YEARS, 6))
    }
}
