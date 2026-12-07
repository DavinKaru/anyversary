/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import io.github.davinkaru.anyversary.core.counting.DaysCounting
import io.github.davinkaru.anyversary.core.counting.MonthsCounting
import io.github.davinkaru.anyversary.core.counting.WayOfCounting
import io.github.davinkaru.anyversary.core.counting.WeeksCounting
import io.github.davinkaru.anyversary.core.counting.YearsCounting
import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneSize
import io.github.davinkaru.anyversary.core.milestone.ZoneTrackingMilestoneEngine
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.CountingUnit.DAYS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.FULL_MOONS
import io.github.davinkaru.anyversary.core.moment.CountingUnit.YEARS
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.HeadsUpDefaults
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderPlannerTest {

    private val engine = DefaultMilestoneEngine(TimeZone.UTC)
    private val settings = ReminderSettings()

    private fun moment(
        id: String,
        date: LocalDate,
        kind: MomentKind = MomentKind.STARTED,
        phrase: String? = "running",
        owner: Owner = Owner.Mine,
        counting: Set<CountingUnit> = setOf(DAYS, YEARS),
        headsUp: HeadsUp = HeadsUp.NONE,
        title: String = "Moment $id",
        occasion: AnniversaryOccasion? = null,
    ) = Moment(
        id = MomentId(id),
        title = title,
        phrase = phrase,
        date = date,
        kind = kind,
        owner = owner,
        countingIn = counting,
        headsUp = headsUp,
        anniversaryOf = occasion,
    )

    private val running = moment("running", LocalDate(2024, 3, 11))
    private val wedding = moment(
        "wedding", LocalDate(2020, 12, 12), MomentKind.ANNIVERSARY, phrase = null, owner = Owner.Ours("Alex"),
        counting = setOf(YEARS), headsUp = HeadsUp.WEEK_BEFORE, title = "Our wedding", occasion = AnniversaryOccasion.WEDDING,
    )
    private val nana = moment(
        "nana", LocalDate(2015, 12, 6), MomentKind.REMEMBRANCE, phrase = null, owner = Owner.Someone("Nana"),
        counting = setOf(YEARS), title = "Remembering Nana",
    )

    private fun at(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0) = LocalDateTime(year, month, day, hour, minute)

    @Test
    fun `the docs' celebration and remembrance copy`() {
        val plan = ReminderPlanner.upcoming(listOf(running, nana), engine, settings, now = at(2026, 12, 1))

        val thousand = plan.first { it.momentId == running.id }
        assertEquals(at(2026, 12, 6, 9), thousand.deliverAt)
        assertEquals(NotificationKind.CELEBRATION, thousand.kind)
        assertEquals("1,000 days of running", thousand.title)
        assertEquals("You started on 11 March 2024. Tap to celebrate.", thousand.body)

        val remembering = plan.first { it.momentId == nana.id }
        assertEquals(at(2026, 12, 6, 9), remembering.deliverAt)
        assertEquals(NotificationKind.REMEMBRANCE, remembering.kind)
        assertEquals("11 years since Nana", remembering.title)
        assertEquals("Thinking of Nana today.", remembering.body)
        assertTrue("celebrat" !in (remembering.title + remembering.body).lowercase())
    }

    @Test
    fun `heads-ups arrive a week or a day before at the delivery time`() {
        val weekBefore = ReminderPlanner.upcoming(listOf(wedding), engine, settings, now = at(2026, 12, 1))
        assertEquals(listOf(at(2026, 12, 5, 9), at(2026, 12, 12, 9)), weekBefore.take(2).map { it.deliverAt })
        val headsUp = weekBefore.first()
        assertEquals(NotificationKind.HEADS_UP, headsUp.kind)
        assertEquals("In a week: six years married", headsUp.title)
        assertEquals("Our wedding · Saturday 12 December", headsUp.body)
        assertEquals("6 years married", weekBefore[1].title)

        val dayBefore = ReminderPlanner.upcoming(listOf(wedding.copy(headsUp = HeadsUp.DAY_BEFORE)), engine, settings, now = at(2026, 12, 1))
        assertEquals(at(2026, 12, 11, 9), dayBefore.first().deliverAt)
        assertEquals("Tomorrow: six years married", dayBefore.first().title)

        val none = ReminderPlanner.upcoming(listOf(wedding.copy(headsUp = HeadsUp.NONE)), engine, settings, now = at(2026, 12, 1))
        assertTrue(none.none { it.kind == NotificationKind.HEADS_UP })
    }

    @Test
    fun `remembrance heads-ups name the day quietly`() {
        val dayBefore = ReminderPlanner.dueOn(LocalDate(2026, 12, 5), listOf(nana.copy(headsUp = HeadsUp.DAY_BEFORE)), engine, settings).single()
        assertEquals(NotificationKind.HEADS_UP, dayBefore.kind)
        assertEquals("Nana’s remembrance day is tomorrow", dayBefore.title)
        assertEquals("11 years since Nana · Sunday 6 December", dayBefore.body)

        val weekBefore = ReminderPlanner.dueOn(LocalDate(2026, 11, 29), listOf(nana.copy(headsUp = HeadsUp.WEEK_BEFORE)), engine, settings).single()
        assertEquals("Nana’s remembrance day is a week away", weekBefore.title)
        assertTrue(dayBefore.quiet && weekBefore.quiet)
        assertEquals(NotificationGroup.REMEMBRANCE, dayBefore.group)
        assertTrue(ReminderPlanner.dueOn(LocalDate(2026, 12, 11), listOf(wedding.copy(headsUp = HeadsUp.DAY_BEFORE)), engine, settings).none { it.quiet })
        assertTrue("celebrat" !in (weekBefore.title + weekBefore.body).lowercase())
    }

    @Test
    fun `notifications stack by type - celebrations - heads-ups - remembrance`() {
        val plan = ReminderPlanner.upcoming(listOf(running, nana, wedding), engine, settings, now = at(2026, 12, 1))
        assertEquals(NotificationGroup.CELEBRATIONS, plan.first { it.momentId == running.id }.group)
        assertEquals(NotificationGroup.REMEMBRANCE, plan.first { it.momentId == nana.id }.group)
        assertEquals(NotificationGroup.HEADS_UPS, plan.first { it.kind == NotificationKind.HEADS_UP }.group)
        assertEquals(NotificationGroup.CELEBRATIONS, plan.first { it.momentId == wedding.id && it.kind == NotificationKind.CELEBRATION }.group)
    }

    @Test
    fun `someone else's heads-up keeps their name in the sentence`() {
        val sam = moment(
            "sam", LocalDate(1999, 12, 12), MomentKind.BIRTHDAY, phrase = null, owner = Owner.Someone("Sam"),
            counting = setOf(YEARS), headsUp = HeadsUp.WEEK_BEFORE, title = "Sam’s birthday",
        )
        val headsUp = ReminderPlanner.dueOn(LocalDate(2026, 12, 5), listOf(sam), engine, settings).single()
        assertEquals("In a week: Sam turns 27", headsUp.title)
        assertEquals("Sam’s birthday · Saturday 12 December", headsUp.body)
    }

    @Test
    fun `only big milestones notify`() {
        // Piano: 500 days on 27 January 2027 is small, so the next notification is 2 years.
        val piano = moment("piano", LocalDate(2025, 9, 14), phrase = "learning the piano")
        val plan = ReminderPlanner.upcoming(listOf(piano), engine, settings, now = at(2026, 12, 6))
        assertTrue(plan.all { it.milestone.size == MilestoneSize.BIG })
        assertTrue(plan.none { it.milestone.date == LocalDate(2027, 1, 27) })
        assertEquals("2 years of learning the piano", plan.first().title)
        assertEquals(at(2027, 9, 14, 9), plan.first().deliverAt)
    }

    @Test
    fun `every milestone notifies when the person asks for every one`() {
        val piano = moment("piano", LocalDate(2025, 9, 14), phrase = "learning the piano")
        val every = ReminderSettings(notifyLevel = NotifyLevel.EVERY)
        val plan = ReminderPlanner.upcoming(listOf(piano), engine, every, now = at(2026, 12, 6))
        assertEquals("500 days of learning the piano", plan.first().title)
        assertEquals(LocalDate(2027, 1, 27), plan.first().milestone.date)
    }

    @Test
    fun `anniversaries only leaves the day counts quiet`() {
        val day = LocalDate(2026, 12, 6) // running: 1,000 days
        val anniversaries = ReminderSettings(notifyLevel = NotifyLevel.ANNIVERSARIES)
        assertEquals(1, ReminderPlanner.dueOn(day, listOf(running), engine, settings).size)
        assertEquals(emptyList(), ReminderPlanner.dueOn(day, listOf(running), engine, anniversaries))
        val plan = ReminderPlanner.upcoming(listOf(running), engine, anniversaries, now = at(2026, 12, 6))
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.all { planned -> planned.milestone.counts.any { it.unit == YEARS } })
    }

    @Test
    fun `remembrance days stay quiet whatever the level`() {
        val every = ReminderSettings(notifyLevel = NotifyLevel.EVERY)
        val plan = ReminderPlanner.upcoming(listOf(nana), engine, every, now = at(2026, 12, 6))
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.all { it.milestone.size == MilestoneSize.BIG && it.quiet })
    }

    @Test
    fun `the notify level survives the reminders file`() {
        val state = ReminderState(settings = ReminderSettings(notifyLevel = NotifyLevel.ANNIVERSARIES))
        assertEquals(state, ReminderStateFile.decode(ReminderStateFile.encode(state)))
        assertEquals(NotifyLevel.BIG, ReminderStateFile.decode("{}").settings.notifyLevel)
        val heads = ReminderState(settings = ReminderSettings(headsUpDefaults = HeadsUpDefaults(mine = HeadsUp.DAY_BEFORE, someone = HeadsUp.NONE)))
        assertEquals(heads, ReminderStateFile.decode(ReminderStateFile.encode(heads)))
        assertEquals(HeadsUpDefaults(), ReminderStateFile.decode("{}").settings.headsUpDefaults)
    }

    @Test
    fun `notifications come in order - the day's own first - then by moment`() {
        val a = moment("a", LocalDate(2016, 6, 1), counting = setOf(YEARS), headsUp = HeadsUp.DAY_BEFORE)
        val b = moment("b", LocalDate(2016, 6, 2), counting = setOf(YEARS))
        val c = moment("c", LocalDate(2019, 6, 2), counting = setOf(YEARS))
        val d = moment("d", LocalDate(2016, 5, 31), counting = setOf(YEARS))
        val plan = ReminderPlanner.upcoming(listOf(a, b, c, d), engine, settings, now = at(2026, 5, 1), limit = 5)

        assertEquals(
            listOf(
                "d" to NotificationKind.CELEBRATION, // 31 May: d's day comes before a's heads-up at the same time
                "a" to NotificationKind.HEADS_UP, // 31 May: a's day before
                "a" to NotificationKind.CELEBRATION, // 1 June
                "b" to NotificationKind.CELEBRATION, // 2 June: b before c, in the order they were added
                "c" to NotificationKind.CELEBRATION,
            ),
            plan.map { it.momentId.value to it.kind },
        )
        val all = ReminderPlanner.upcoming(listOf(a, b, c, d), engine, settings, now = at(2026, 5, 1), limit = 60)
        assertEquals(all.sortedBy { it.deliverAt }.map { it.deliverAt }, all.map { it.deliverAt })
    }

    @Test
    fun `a moment gets one notification a day - with merged counts`() {
        // A stand-in "full moon" every ten days: day 1,000 is also 100 of these, both big.
        val everyTenDays = object : WayOfCounting {
            override val unit = FULL_MOONS
            override fun countAt(start: LocalDate, date: LocalDate) = DaysCounting.countAt(start, date) / 10
            override fun dateOf(start: LocalDate, count: Long) = start.plus((count * 10).toInt(), DateTimeUnit.DAY)
        }
        val merging = DefaultMilestoneEngine(listOf(DaysCounting, WeeksCounting, MonthsCounting, YearsCounting, everyTenDays))
        val both = moment("both", LocalDate(2024, 3, 11), counting = setOf(DAYS, FULL_MOONS))
        val day = LocalDate(2026, 12, 6) // 1,000 days and 100 stand-ins

        val due = ReminderPlanner.dueOn(day, listOf(both), merging, settings)
        assertEquals(1, due.size)
        assertEquals(2, due.single().milestone.counts.size)
    }

    @Test
    fun `the window holds at most 60 and they are the earliest`() {
        // 100 moments with an anniversary every few days.
        val moments = (0 until 100).map { i -> moment("m$i", LocalDate(2016, 1, 1).plus(i * 3, DateTimeUnit.DAY), counting = setOf(YEARS)) }
        val now = at(2026, 1, 1)
        val window = ReminderPlanner.upcoming(moments, engine, settings, now)
        val everything = ReminderPlanner.upcoming(moments, engine, settings, now, limit = 1000)

        assertEquals(ReminderPlanner.WINDOW, window.size)
        assertTrue(everything.size > ReminderPlanner.WINDOW)
        assertEquals(everything.take(ReminderPlanner.WINDOW), window)
        assertTrue(window.all { it.deliverAt > now })
        assertEquals(window.size, window.map { it.id }.toSet().size) // ids are unique
    }

    @Test
    fun `nothing at or before now is planned`() {
        val plan = ReminderPlanner.upcoming(listOf(running), engine, settings, now = at(2026, 12, 6, 9))
        assertTrue(plan.none { it.milestone.date == LocalDate(2026, 12, 6) })
        val justBefore = ReminderPlanner.upcoming(listOf(running), engine, settings, now = at(2026, 12, 6, 8, 59))
        assertEquals(LocalDate(2026, 12, 6), justBefore.first().milestone.date)
    }

    @Test
    fun `a time zone change rebuilds the engine and moves full-moon days`() {
        // The 100th full moon after 1 June 2018 is 29 June 2026 at 23:56 UT (USNO): still the
        // 29th in UTC, already the 30th in Sydney.
        val moon = moment("moon", LocalDate(2018, 6, 1), counting = setOf(FULL_MOONS))
        var zone: TimeZone = TimeZone.UTC
        var builds = 0
        val tracking = ZoneTrackingMilestoneEngine({ zone }) { builds++; DefaultMilestoneEngine(it) }
        val now = at(2026, 6, 1)

        // Years are always counted too, so pick the full-moon reminder.
        val inUtc = ReminderPlanner.upcoming(listOf(moon), tracking, settings, now).first { it.milestone.unit == FULL_MOONS }
        assertEquals("100 full moons of running", inUtc.title)
        assertEquals(LocalDate(2026, 6, 29), inUtc.milestone.date)

        zone = TimeZone.of("Australia/Sydney")
        val inSydney = ReminderPlanner.upcoming(listOf(moon), tracking, settings, now).first { it.milestone.unit == FULL_MOONS }
        assertEquals(LocalDate(2026, 6, 30), inSydney.milestone.date)
        assertEquals(2, builds)

        ReminderPlanner.upcoming(listOf(moon), tracking, settings, now)
        assertEquals(2, builds) // same zone: no rebuild
    }

    @Test
    fun `due today for the daily check`() {
        val moments = listOf(running, wedding, nana)
        assertEquals(listOf("running", "nana"), ReminderPlanner.dueOn(LocalDate(2026, 12, 6), moments, engine, settings).map { it.momentId.value })
        assertEquals(listOf(NotificationKind.HEADS_UP), ReminderPlanner.dueOn(LocalDate(2026, 12, 5), moments, engine, settings).map { it.kind })
        assertTrue(ReminderPlanner.dueOn(LocalDate(2026, 12, 7), moments, engine, settings).isEmpty())
    }

    @Test
    fun `the next daily check is today or tomorrow at the delivery time`() {
        assertEquals(at(2026, 12, 6, 9), ReminderPlanner.nextDailyCheck(at(2026, 12, 6, 8, 59), settings))
        assertEquals(at(2026, 12, 7, 9), ReminderPlanner.nextDailyCheck(at(2026, 12, 6, 9), settings))
        val evening = ReminderSettings(deliveryTime = LocalTime(19, 30))
        assertEquals(at(2026, 12, 6, 19, 30), ReminderPlanner.nextDailyCheck(at(2026, 12, 6, 9), evening))
    }

    @Test
    fun `missed celebrations wait for the next app open`() {
        val moments = listOf(running, wedding, nana)
        val waiting = ReminderPlanner.unseenCelebrations(moments, engine, seenThrough = LocalDate(2026, 12, 1), today = LocalDate(2026, 12, 12))
        assertEquals(
            listOf(LocalDate(2026, 12, 6), LocalDate(2026, 12, 6), LocalDate(2026, 12, 12)),
            waiting.map { it.date },
        )
        assertTrue(waiting.all { it.size == MilestoneSize.BIG })

        assertTrue(ReminderPlanner.unseenCelebrations(moments, engine, LocalDate(2026, 12, 12), LocalDate(2026, 12, 12)).isEmpty())
        // First open: only today counts.
        assertEquals(1, ReminderPlanner.unseenCelebrations(moments, engine, null, LocalDate(2026, 12, 12)).size)
        // Long away: only the last 30 days come back (6 December is 36 days before 11 January).
        assertTrue(ReminderPlanner.unseenCelebrations(moments, engine, LocalDate(2026, 11, 1), LocalDate(2027, 1, 11)).none { it.date == LocalDate(2026, 12, 6) })
    }
}
