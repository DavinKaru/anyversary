/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.CountingUnit.YEARS
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.Test

/** Birthdays without a year: "we'll celebrate the day itself every year". */
class NoYearBirthdayTest {

    private val engine = DefaultMilestoneEngine(TimeZone.UTC)
    private val today = LocalDate(2026, 12, 6)

    /** The year is a placeholder (2000). Every unit is on (months by full moons, since months count one way only), to show they're all ignored. */
    private fun birthday(month: Int, day: Int) = Moment(
        id = MomentId("sam"),
        title = "Sam’s birthday",
        phrase = null,
        date = LocalDate(2000, month, day),
        datePrecision = DatePrecision.NO_YEAR,
        kind = MomentKind.BIRTHDAY,
        owner = Owner.Someone("Sam"),
        countingIn = CountingUnit.entries.toSet() - CountingUnit.MONTHS,
        headsUp = HeadsUp.WEEK_BEFORE,
    )

    private val sam = birthday(8, 2)

    private fun span(from: LocalDate, to: LocalDate) = object : ClosedRange<LocalDate> {
        override val start = from
        override val endInclusive = to
    }

    @Test
    fun `only the day itself once a year with no count`() {
        val milestones = engine.milestonesIn(sam, span(LocalDate(2026, 1, 1), LocalDate(2027, 12, 31)))

        assertEquals(listOf(LocalDate(2026, 8, 2), LocalDate(2027, 8, 2)), milestones.map { it.date })
        milestones.forEach { milestone ->
            assertEquals(YEARS, milestone.unit)
            assertNull(milestone.value, "no age")
            assertEquals(MilestoneSize.BIG, milestone.size)
            assertTrue(milestone.alsoReached.isEmpty(), "no day, week, month or full-moon counts")
        }
    }

    @Test
    fun `the placeholder year doesn't limit which years come round`() {
        val milestones = engine.milestonesIn(sam, span(LocalDate(1995, 1, 1), LocalDate(1995, 12, 31)))
        assertEquals(listOf(LocalDate(1995, 8, 2)), milestones.map { it.date })
    }

    @Test
    fun `there is no count in any unit`() {
        CountingUnit.entries.forEach { unit -> assertNull(engine.countAt(sam, unit, today), "$unit") }
    }

    @Test
    fun `next is the day itself - next year once it has passed`() {
        val next = engine.nextMilestone(sam, today)!!
        assertEquals(LocalDate(2027, 8, 2), next.date)
        assertNull(next.value)

        assertEquals(LocalDate(2027, 8, 2), engine.nextMilestone(sam, LocalDate(2026, 8, 2))!!.date) // strictly after
        assertEquals(LocalDate(2026, 8, 2), engine.nextMilestone(sam, LocalDate(2026, 8, 1))!!.date)
        assertEquals(LocalDate(2027, 8, 2), engine.nextMilestone(sam, today, YEARS)!!.date)
    }

    @Test
    fun `asking for anything but yearly milestones gives nothing`() {
        CountingUnit.entries.filter { it != YEARS }.forEach { unit ->
            assertNull(engine.nextMilestone(sam, today, unit), "$unit")
            assertNull(engine.progress(sam, unit, today), "$unit")
        }
    }

    @Test
    fun `there are no passed milestones to reveal`() {
        assertTrue(engine.passedMilestones(sam, today).isEmpty())
    }

    @Test
    fun `progress runs from this year's day to next year's`() {
        val progress = engine.progress(sam, YEARS, today)!!
        assertNull(progress.count)
        assertEquals(LocalDate(2026, 8, 2), progress.previous!!.date)
        assertEquals(LocalDate(2027, 8, 2), progress.next.date)
        assertEquals(126.0 / 365.0, progress.fraction, 1e-9)
    }

    @Test
    fun `a 29 February birthday falls on 28 February outside leap years`() {
        val leapling = birthday(2, 29)

        val milestones = engine.milestonesIn(leapling, span(LocalDate(2025, 1, 1), LocalDate(2028, 12, 31)))
        assertEquals(
            listOf(LocalDate(2025, 2, 28), LocalDate(2026, 2, 28), LocalDate(2027, 2, 28), LocalDate(2028, 2, 29)),
            milestones.map { it.date },
        )
        assertTrue(milestones.all { it.value == null })

        // 2100 is not a leap year (divisible by 100 but not 400); 2000 was.
        assertEquals(LocalDate(2100, 2, 28), engine.nextMilestone(leapling, LocalDate(2100, 1, 1))!!.date)
        assertEquals(LocalDate(2400, 2, 29), engine.nextMilestone(leapling, LocalDate(2400, 1, 1))!!.date)

        assertEquals(LocalDate(2028, 2, 29), engine.nextMilestone(leapling, LocalDate(2027, 2, 28))!!.date)
        assertNull(engine.countAt(leapling, YEARS, today))
    }

    @Test
    fun `a birthday with its year still counts everything`() {
        val withYear = sam.copy(date = LocalDate(1999, 8, 2), datePrecision = DatePrecision.DAY)
        assertEquals(9_988L, engine.countAt(withYear, CountingUnit.DAYS, today))
        assertEquals(10_000L, engine.nextMilestone(withYear, today)!!.value)
    }

    @Test
    fun `only yearly milestones may have no count`() {
        assertFailsWith<IllegalArgumentException> {
            Milestone(sam, today, CountingUnit.DAYS, value = null, size = MilestoneSize.BIG)
        }
    }
}
