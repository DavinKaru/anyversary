/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.milestone

import io.github.davinkaru.anyversary.core.counting.DaysCounting
import io.github.davinkaru.anyversary.core.counting.MonthsCounting
import io.github.davinkaru.anyversary.core.counting.WayOfCounting
import io.github.davinkaru.anyversary.core.counting.WeeksCounting
import io.github.davinkaru.anyversary.core.counting.YearsCounting
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.CountingUnit.DAYS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.FULL_MOONS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.WEEKS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.YEARS
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.test.assertEquals
import kotlin.test.assertNull
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

/** The sample moments from the screen designs, with 6 December 2026 as "today". */
class DefaultMilestoneEngineTest {

    private val engine = DefaultMilestoneEngine(TimeZone.UTC)
    private val today = LocalDate(2026, 12, 6)

    private fun moment(
        date: LocalDate,
        kind: MomentKind = MomentKind.STARTED,
        counting: Set<CountingUnit>? = setOf(DAYS, YEARS),
        owner: Owner = Owner.Mine,
    ) = Moment(
        id = MomentId("sample"),
        title = "Sample",
        phrase = "sample",
        date = date,
        kind = kind,
        owner = owner,
        countingIn = counting,
        headsUp = HeadsUp.NONE,
    )

    private fun on(date: LocalDate) = span(date, date)

    private fun span(from: LocalDate, to: LocalDate) = object : ClosedRange<LocalDate> {
        override val start = from
        override val endInclusive = to
    }

    // Running: started 11 March 2024.
    private val running = moment(LocalDate(2024, 3, 11))

    // Sam: born 2 August 1999.
    private val sam = moment(LocalDate(1999, 8, 2), MomentKind.BIRTHDAY)

    // Married 12 December 2020.
    private val wedding = moment(LocalDate(2020, 12, 12), MomentKind.ANNIVERSARY)

    // Learning the piano: started 14 September 2025.
    private val piano = moment(LocalDate(2025, 9, 14))

    // Remembering Nana: 6 December 2015.
    private val nana = moment(LocalDate(2015, 12, 6), MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"))

    @Test
    fun `1000 days of running on 6 December 2026`() {
        val milestones = engine.milestonesIn(running, on(today))

        assertEquals(1, milestones.size)
        val milestone = milestones.single()
        assertEquals(DAYS, milestone.unit)
        assertEquals(1_000L, milestone.value)
        assertEquals(MilestoneSize.BIG, milestone.size)
        assertEquals(1_000L, engine.countAt(running, DAYS, today))
    }

    @Test
    fun `after 1000 days of running - next is 3 years on 11 March 2027`() {
        val next = engine.nextMilestone(running, today, YEARS)!!
        assertEquals(LocalDate(2027, 3, 11), next.date)
        assertEquals(3L, next.value)
        assertEquals(MilestoneSize.BIG, next.size)
    }

    @Test
    fun `Sam is 9988 days old and turns 10000 days old on 18 December 2026`() {
        assertEquals(9_988L, engine.countAt(sam, DAYS, today))

        // "10,000 days in 12 days": 9,999 is not a milestone, so 10,000 is next.
        val next = engine.nextMilestone(sam, today, DAYS)!!
        assertEquals(LocalDate(2026, 12, 18), next.date)
        assertEquals(10_000L, next.value)
        assertEquals(MilestoneSize.BIG, next.size)
        assertEquals(12, today.daysUntil(next.date))

        val onTheDay = engine.milestonesIn(sam, on(LocalDate(2026, 12, 18))).single()
        assertEquals(10_000L, onTheDay.value)
    }

    @Test
    fun `6 years married on 12 December 2026`() {
        assertEquals(2_185L, engine.countAt(wedding, DAYS, today))

        val milestone = engine.milestonesIn(wedding, on(LocalDate(2026, 12, 12))).single()
        assertEquals(YEARS, milestone.unit)
        assertEquals(6L, milestone.value)
        assertEquals(MilestoneSize.BIG, milestone.size)
    }

    @Test
    fun `448 days of piano - and 500 days on 27 January 2027`() {
        assertEquals(448L, engine.countAt(piano, DAYS, today))

        val next = engine.nextMilestone(piano, today)!!
        assertEquals(LocalDate(2027, 1, 27), next.date)
        assertEquals(DAYS, next.unit)
        assertEquals(500L, next.value)
        assertEquals(MilestoneSize.SMALL, next.size)
    }

    @Test
    fun `the piano reveal lists milestones already passed - oldest first`() {
        val passed = engine.passedMilestones(piano, today)

        val expected = listOf(
            LocalDate(2025, 9, 15) to (DAYS to 1L),
            LocalDate(2025, 9, 16) to (DAYS to 2L),
            LocalDate(2025, 9, 19) to (DAYS to 5L),
            LocalDate(2025, 9, 24) to (DAYS to 10L),
            LocalDate(2025, 10, 4) to (DAYS to 20L),
            LocalDate(2025, 11, 3) to (DAYS to 50L),
            LocalDate(2025, 12, 23) to (DAYS to 100L),
            LocalDate(2026, 4, 2) to (DAYS to 200L),
            LocalDate(2026, 9, 14) to (YEARS to 1L),
        )
        assertEquals(expected, passed.map { it.date to (it.unit to it.value) })
    }

    @Test
    fun `passed milestones leave out today`() {
        // Today is 1,000 days of running: it is celebrated, not "already passed".
        val passed = engine.passedMilestones(running, today)
        assertTrue(passed.none { it.date == today })
        assertEquals(LocalDate(2026, 3, 11), passed.last().date) // 2 years
    }

    @Test
    fun `progress sits between the previous and next milestone`() {
        val progress = engine.progress(piano, DAYS, today)!!

        assertEquals(448L, progress.count)
        assertEquals(200L, progress.previous!!.value)
        assertEquals(LocalDate(2026, 4, 2), progress.previous.date)
        assertEquals(500L, progress.next.value)
        assertEquals(LocalDate(2027, 1, 27), progress.next.date)
        // 248 of the 300 days from 2 April 2026 to 27 January 2027.
        assertEquals(248.0 / 300.0, progress.fraction, 1e-9)
    }

    @Test
    fun `progress before the first milestone starts at the moment's date`() {
        val progress = engine.progress(piano, YEARS, LocalDate(2025, 9, 14))!!
        assertNull(progress.previous)
        assertEquals(1L, progress.next.value)
        assertEquals(0.0, progress.fraction, 0.0)
    }

    @Test
    fun `11 years remembering Nana - 4018 days`() {
        assertEquals(4_018L, engine.countAt(nana, DAYS, today))

        val milestone = engine.milestonesIn(nana, on(today)).single()
        assertEquals(YEARS, milestone.unit)
        assertEquals(11L, milestone.value)
    }

    @Test
    fun `only enabled units are listed - and years are always counted`() {
        // Years are always counted, even when a moment's own units leave them out.
        val daysOnly = wedding.copy(countingIn = setOf(DAYS))
        assertEquals(6L, engine.milestonesIn(daysOnly, on(LocalDate(2026, 12, 12))).single().value)

        val yearsOnly = running.copy(countingIn = setOf(YEARS))
        assertTrue(engine.milestonesIn(yearsOnly, on(today)).isEmpty())
    }

    @Test
    fun `with the defaults 5000 to 10000 days brings every thousand`() {
        val longAgo = moment(LocalDate(2000, 1, 1), counting = setOf(DAYS))
        val from = longAgo.date.plus(5_000, DateTimeUnit.DAY)
        val to = longAgo.date.plus(10_000, DateTimeUnit.DAY)
        val days = engine.milestonesIn(longAgo, span(from, to)).flatMap { it.counts }.filter { it.unit == DAYS }
        assertEquals(listOf(5_000L, 6_000, 7_000, 8_000, 9_000, 10_000), days.map { it.value })
        // Only 10,000 notifies; the round numbers are small.
        assertEquals(listOf(10_000L), days.filter { it.size == MilestoneSize.BIG }.map { it.value })
    }

    @Test
    fun `a moment's own choices beat the defaults and null follows them`() {
        val repeatingOn = MilestoneRules(extras = setOf(MilestoneExtra.REPEATING))
        val engineWithRepeating = DefaultMilestoneEngine(TimeZone.UTC) { repeatingOn }
        val followsDefaults = moment(LocalDate(2000, 1, 1), counting = setOf(DAYS))
        val from = followsDefaults.date.plus(5_000, DateTimeUnit.DAY)
        val to = followsDefaults.date.plus(10_000, DateTimeUnit.DAY)
        fun daysIn(engine: MilestoneEngine, moment: Moment) =
            engine.milestonesIn(moment, span(from, to)).flatMap { it.counts }.filter { it.unit == DAYS }.map { it.value }

        assertEquals(listOf(5_000L, 5_555, 6_000, 6_666, 7_000, 7_777, 8_000, 8_888, 9_000, 10_000), daysIn(engineWithRepeating, followsDefaults))

        // The moment's own choice of no extras wins over the defaults; round numbers always count.
        val itsOwn = followsDefaults.copy(milestoneExtras = emptySet())
        assertEquals(listOf(5_000L, 6_000, 7_000, 8_000, 9_000, 10_000), daysIn(engineWithRepeating, itsOwn))

        // Units: null follows the defaults (days only); weeks counted only when chosen.
        val noUnitsOfItsOwn = followsDefaults.copy(countingIn = null)
        assertEquals(setOf(DAYS, YEARS), engineWithRepeating.rulesFor(noUnitsOfItsOwn).countingIn)
        assertEquals(setOf(WEEKS, YEARS), engine.rulesFor(followsDefaults.copy(countingIn = setOf(WEEKS))).countingIn)
    }

    @Test
    fun `the defaults are read each time so a change applies at once`() {
        var defaults = MilestoneRules.DEFAULTS
        val live = DefaultMilestoneEngine(TimeZone.UTC) { defaults }
        val moment = moment(LocalDate(2000, 1, 1), counting = null)
        assertFalse(MilestoneUnitChecks.weeksIn(live, moment))
        defaults = MilestoneRules(units = setOf(DAYS, WEEKS))
        assertTrue(MilestoneUnitChecks.weeksIn(live, moment))
    }

    @Test
    fun `milestones are never on or before the moment's date`() {
        val milestones = engine.milestonesIn(piano, span(LocalDate(2025, 1, 1), LocalDate(2025, 9, 20)))
        assertEquals(listOf(1L, 2L, 5L), milestones.map { it.value })
        assertTrue(milestones.all { it.date > piano.date })
    }

    @Test
    fun `milestones in a range are in date order - with repeating numbers only when switched on`() {
        val range = span(LocalDate(2026, 12, 1), LocalDate(2027, 3, 31))
        assertEquals(
            listOf(LocalDate(2026, 12, 6) to 1_000L, LocalDate(2027, 3, 11) to 3L),
            engine.milestonesIn(running, range).map { it.date to it.value },
        )
        val withRepeating = running.copy(milestoneExtras = setOf(MilestoneExtra.REPEATING))
        val milestones = engine.milestonesIn(withRepeating, range)
        assertEquals(
            listOf(LocalDate(2026, 12, 6) to 1_000L, LocalDate(2027, 3, 11) to 3L, LocalDate(2027, 3, 27) to 1_111L),
            milestones.map { it.date to it.value },
        )
        assertEquals(MilestoneSize.BIG, milestones.last().size) // 1,111 days, a repeating number
    }

    @Test
    fun `a full moon and a day count on the same day merge into one milestone`() {
        // The full moon of 24 December 2026 (01:28 UT, USNO) is 2 days after 22 December.
        val moment = moment(LocalDate(2026, 12, 22), counting = setOf(DAYS, FULL_MOONS))
        val merged = engine.milestonesIn(moment, on(LocalDate(2026, 12, 24))).single()

        // Both are small, so the longer unit leads.
        assertEquals(FULL_MOONS to 1L, merged.unit to merged.value)
        assertEquals(listOf(MilestoneCount(DAYS, 2, MilestoneSize.SMALL)), merged.alsoReached)
    }

    @Test
    fun `when counts collide - a big one leads a small one`() {
        // A stand-in way of counting with a "full moon" every ten days, plugged into the engine,
        // so 100 days (big) and 10 of these (small) land on the same day.
        val everyTenDays = object : WayOfCounting {
            override val unit = FULL_MOONS
            override fun countAt(start: LocalDate, date: LocalDate) = DaysCounting.countAt(start, date) / 10
            override fun dateOf(start: LocalDate, count: Long) = start.plus((count * 10).toInt(), DateTimeUnit.DAY)
        }
        val engine = DefaultMilestoneEngine(listOf(DaysCounting, WeeksCounting, MonthsCounting, YearsCounting, everyTenDays))
        val moment = moment(LocalDate(2020, 1, 1), counting = setOf(DAYS, FULL_MOONS))

        val day100 = engine.milestonesIn(moment, on(LocalDate(2020, 4, 10))).single()
        assertEquals(DAYS to 100L, day100.unit to day100.value)
        assertEquals(MilestoneSize.BIG, day100.size)
        assertEquals(listOf(MilestoneCount(FULL_MOONS, 10, MilestoneSize.SMALL)), day100.alsoReached)

        val next = engine.nextMilestone(moment, LocalDate(2020, 4, 5))!!
        assertEquals(LocalDate(2020, 4, 10), next.date)
        assertEquals(2, next.counts.size)
    }

    @Test
    fun `a 29 February moment has its anniversary on 28 February`() {
        val leapling = moment(LocalDate(2024, 2, 29), MomentKind.BIRTHDAY, counting = setOf(YEARS))
        val milestones = engine.milestonesIn(leapling, span(LocalDate(2025, 1, 1), LocalDate(2028, 12, 31)))
        assertEquals(
            listOf(LocalDate(2025, 2, 28), LocalDate(2026, 2, 28), LocalDate(2027, 2, 28), LocalDate(2028, 2, 29)),
            milestones.map { it.date },
        )
    }

    @Test
    fun `100 years of milestones in every unit are ordered - unique by date and quick`() {
        // 29 February also exercises month clamping and leap-day anniversaries all the way through.
        // Months are counted one way at a time, so run once with calendar months and once with full moons.
        val engine = DefaultMilestoneEngine(TimeZone.of("Europe/London"))
        for (units in listOf(CountingUnit.entries.toSet() - FULL_MOONS, CountingUnit.entries.toSet() - CountingUnit.MONTHS)) {
            val lifetime = moment(LocalDate(2000, 2, 29), counting = units)
            val range = span(lifetime.date, lifetime.date.plus(100, DateTimeUnit.YEAR))

            engine.milestonesIn(lifetime, range) // warm up the JIT so the timing measures the engine
            lateinit var milestones: List<Milestone>
            val elapsed = measureTime { milestones = engine.milestonesIn(lifetime, range) }

            // Well under a second everywhere; debug Kotlin/Native builds on the iOS simulator are slower than the JVM.
            assertTrue(elapsed < 500.milliseconds, "took $elapsed")
            // About 170 counts: 100 anniversaries plus the 1-2-5 series and patterns in the other units.
            assertTrue(milestones.size > 150, "only ${milestones.size} milestones")
            milestones.zipWithNext().forEach { (a, b) ->
                assertTrue(a.date < b.date, "${a.date} then ${b.date}") // sorted, and no date twice
            }
            assertEquals(milestones.size, milestones.map { it.date }.toSet().size)
            assertTrue(milestones.all { it.date > lifetime.date && it.date <= range.endInclusive })
            assertEquals(100, milestones.flatMap { it.counts }.count { it.unit == YEARS })
            assertTrue(units.all { unit -> milestones.any { m -> m.counts.any { it.unit == unit } } }, "$units")
        }
    }

    @Test
    fun `any unit can be asked for - even if it is not enabled`() {
        // The moment card lets people switch units, so counts work for every unit.
        val next = engine.nextMilestone(piano, today, FULL_MOONS)!!
        assertEquals(FULL_MOONS, next.unit)
        assertTrue(next.date > today)
        // USNO full moons from 7 October 2025 to 24 November 2026.
        assertEquals(15L, engine.countAt(piano, FULL_MOONS, today))
    }

    @Test
    fun `months by full moons count real full moons - not calendar months`() {
        val rules = MilestoneRules.DEFAULTS.withMonths(true, MonthsBy.FULL_MOONS)
        assertEquals(setOf(DAYS, FULL_MOONS, YEARS), rules.countingIn)
        // The day after the full moon of 24 November 2026: the next is 24 December (USNO, 01:28 UT).
        val moment = moment(LocalDate(2026, 11, 25), counting = rules.countingIn)
        val first = engine.nextMilestone(moment, moment.date, FULL_MOONS)!!
        assertEquals(LocalDate(2026, 12, 24), first.date)
        assertEquals(1L, first.value)
        // No calendar month on the 25th: months are counted one way only.
        val december = engine.milestonesIn(moment, span(LocalDate(2026, 12, 20), LocalDate(2026, 12, 31)))
        assertTrue(december.flatMap { it.counts }.none { it.unit == CountingUnit.MONTHS })
    }

    @Test
    fun `switching months between the calendar and full moons never keeps both`() {
        val calendar = MilestoneRules.DEFAULTS.withMonths(true)
        assertEquals(MonthsBy.CALENDAR, calendar.monthsBy)
        val moons = calendar.withMonths(true, MonthsBy.FULL_MOONS)
        assertEquals(setOf(DAYS, FULL_MOONS), moons.units)
        assertEquals(setOf(DAYS), moons.withMonths(false).units)
        assertEquals(setOf(DAYS, FULL_MOONS), MilestoneRules.cleanUnits(setOf(DAYS, CountingUnit.MONTHS, FULL_MOONS, YEARS)))
    }
}

/** Whether a weeks milestone turns up in a moment's first ten years. */
private object MilestoneUnitChecks {
    fun weeksIn(engine: MilestoneEngine, moment: Moment): Boolean {
        val tenYears = object : ClosedRange<LocalDate> {
            override val start = moment.date
            override val endInclusive = moment.date.plus(10, DateTimeUnit.YEAR)
        }
        return engine.milestonesIn(moment, tenYears).any { m -> m.counts.any { it.unit == WEEKS } }
    }
}
