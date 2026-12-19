/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.card

import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.EveryYearDate
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MomentCardTest {
    private val engine = DefaultMilestoneEngine(TimeZone.UTC)
    private val today = LocalDate(2026, 12, 6)

    private fun moment(
        id: String,
        date: LocalDate,
        kind: MomentKind,
        owner: Owner = Owner.Mine,
        phrase: String? = null,
        occasion: AnniversaryOccasion? = null,
        precision: DatePrecision = DatePrecision.DAY,
    ) = Moment(
        id = MomentId(id),
        title = id.replaceFirstChar { it.uppercaseChar() },
        phrase = phrase,
        date = date,
        datePrecision = precision,
        kind = kind,
        owner = owner,
        headsUp = HeadsUp.NONE,
        anniversaryOf = occasion,
    )

    // 9,988 days old; 10,000 days in 12 days; 28 next August.
    private val sam = moment("sam", LocalDate(1999, 8, 2), MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"))

    // 1,000 days today.
    private val running = moment("running", LocalDate(2024, 3, 11), MomentKind.STARTED, phrase = "running")

    // 11 years today.
    private val nana = moment("nana", LocalDate(2015, 12, 6), MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"))

    // 5 years married; 6 years in 6 days.
    private val wedding = moment("wedding", LocalDate(2020, 12, 12), MomentKind.ANNIVERSARY, occasion = AnniversaryOccasion.WEDDING)

    @Test
    fun `a card opens in the unit of its next milestone`() {
        val card = MomentCards.build(sam, engine, today)
        assertEquals(CountingUnit.DAYS, card.unit)
        assertEquals("Sam is 9,988 days old", card.sentence.sentence)
        assertEquals("9,988", card.sentence.number)
        assertEquals(10_000L, card.next?.value)
        assertEquals(12L, card.daysUntilNext)
        assertEquals(MomentCards.ALL_UNITS, card.units)
    }

    @Test
    fun `switching the unit changes the number and the next milestone`() {
        val years = MomentCards.build(sam, engine, today, CountingUnit.YEARS)
        assertEquals("Sam is 27 years old", years.sentence.sentence)
        assertEquals(LocalDate(2027, 8, 2), years.next?.date)
        assertEquals(28L, years.next?.value)

        val weeks = MomentCards.build(sam, engine, today, CountingUnit.WEEKS)
        assertEquals("1,426", weeks.sentence.number)
        assertEquals("weeks old", weeks.sentence.rest)
        assertEquals(CountingUnit.WEEKS, weeks.next?.unit)
    }

    @Test
    fun `a card with a milestone today opens in that unit`() {
        val card = MomentCards.build(running, engine, today)
        assertEquals(CountingUnit.DAYS, card.unit)
        assertEquals("It’s been 1,000 days since you started running", card.sentence.sentence)
    }

    @Test
    fun `an anniversary reads as how long - in years before its anniversary`() {
        val card = MomentCards.build(wedding, engine, today)
        assertEquals(CountingUnit.YEARS, card.unit)
        assertEquals("You have been married for 5 years", card.sentence.sentence)
        assertEquals(6L, card.daysUntilNext)
    }

    @Test
    fun `coming up lists the next two milestones across every way of counting`() {
        val coming = MomentCards.build(sam, engine, today).comingUp
        assertEquals(listOf("Sam turns 10,000 days old", "Sam turns 28"), coming.map { it.sentence.text })
        assertEquals(12L, coming.first().daysFromToday)
    }

    @Test
    fun `a remembrance stays in years and lists the days we'll mark`() {
        val card = MomentCards.build(nana, engine, today, CountingUnit.DAYS)
        assertEquals(CountingUnit.YEARS, card.unit)
        assertEquals(emptyList(), card.units)
        assertEquals("It’s been 11 years since 6 December 2015", card.sentence.sentence)
        assertEquals("11 years", card.sentence.number)
        assertEquals(MomentCards.DAYS_WE_MARK, card.comingUp.size)
        assertEquals(
            listOf("12 years remembering Nana", "13 years remembering Nana"),
            card.comingUp.take(2).map { it.sentence.text },
        )
    }

    @Test
    fun `a birthday without a year has no count and nothing to switch`() {
        val noYear = moment("sam", LocalDate(2000, 8, 2), MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"), precision = DatePrecision.NO_YEAR)
        val card = MomentCards.build(noYear, engine, today)
        assertNull(card.unit)
        assertEquals(emptyList(), card.units)
        assertEquals("2 August", card.sentence.number)
        assertEquals(LocalDate(2027, 8, 2), card.next?.date)
        assertNull(card.next?.value)
        assertTrue(card.everyYear)
        // Coming up lists the next two days; their weekday and year keep the rows apart.
        assertEquals(
            listOf("Monday, 2 Aug 2027", "Wednesday, 2 Aug 2028"),
            card.comingUp.map { MomentWording.weekdayDate(it.milestone.date) },
        )
    }

    @Test
    fun `a 29 February birthday without a year falls on the 28th when the year has no 29th`() {
        val leap = moment("leap", LocalDate(2000, 2, 29), MomentKind.BIRTHDAY, owner = Owner.Someone("Leap"), precision = DatePrecision.NO_YEAR)
        val card = MomentCards.build(leap, engine, today)
        assertEquals(EveryYearDate("29", "February"), MomentWording.everyYearDate(leap))
        assertEquals("Sunday, 28 February", MomentWording.nextOn(card.next!!.date))
        assertEquals(
            listOf("Sunday, 28 Feb 2027", "Tuesday, 29 Feb 2028"),
            card.comingUp.map { MomentWording.weekdayDate(it.milestone.date) },
        )
    }

    @Test
    fun `a moment in its first year opens in days - never on 0 years`() {
        // 312 days in: the next milestone is its first year, but the year count is still 0.
        val marathon = moment("marathon", LocalDate(2026, 1, 28), MomentKind.ACHIEVED, phrase = "ran my first marathon")
        val card = MomentCards.build(marathon, engine, today)
        assertEquals(CountingUnit.DAYS, card.unit)
        assertEquals("312", card.sentence.number)
    }

    @Test
    fun `a moment that began today begins on the card`() {
        val fresh = moment("fresh", today, MomentKind.STARTED, phrase = "running")
        val card = MomentCards.build(fresh, engine, today)
        assertEquals("Today", card.sentence.number)
        assertTrue(card.comingUp.isNotEmpty())
    }

    @Test
    fun `a celebration splits its sentence around the bare number`() {
        val today1000 = Celebrations.milestoneFor(running, engine, today)!!
        assertEquals(1_000L, today1000.value)
        val words = MomentWording.celebration(running, today1000)
        assertEquals(listOf("", "1,000", "days of running"), listOf(words.lead, words.number, words.rest))
        assertEquals("since 11 March 2024", MomentWording.celebrationSince(running))

        val sixYears = engine.nextMilestone(wedding, today)!!
        val married = MomentWording.celebration(wedding, sixYears)
        assertEquals(listOf("", "6", "years married"), listOf(married.lead, married.number, married.rest))

        val tenThousand = engine.nextMilestone(sam, today)!!
        val days = MomentWording.celebration(sam, tenThousand)
        assertEquals(listOf("Sam turns", "10,000", "days old"), listOf(days.lead, days.number, days.rest))
        assertEquals("Sam was born on 2 August 1999", MomentWording.celebrationSince(sam))
    }

    @Test
    fun `a celebration falls back to what's waiting - then to the latest passed`() {
        val passed = engine.passedMilestones(sam, today).last()
        assertEquals(passed, Celebrations.milestoneFor(sam, engine, today))
        val waiting = listOf(engine.passedMilestones(sam, today).first())
        assertEquals(waiting.single(), Celebrations.milestoneFor(sam, engine, today, waiting))
    }

    // Issue #29: a remembrance before its first remembrance day never reads "0 years".
    private val grandad = moment("grandad", LocalDate(2026, 10, 6), MomentKind.REMEMBRANCE, owner = Owner.Someone("Grandad"))

    @Test
    fun `a remembrance in its first year shows the date it's remembered since`() {
        // The day it was added, the day before its first remembrance day, and any day between.
        for (day in listOf(LocalDate(2026, 10, 6), LocalDate(2026, 12, 6), LocalDate(2027, 10, 5))) {
            val card = MomentCards.build(grandad, engine, day)
            assertTrue(card.firstYear, "first year on $day")
            assertTrue(MomentCards.firstYear(grandad, engine, day), "the tiles and the reveal agree on $day")
            assertEquals("Remembered since", card.sentence.lead, "on $day")
            assertEquals("6 October 2026", card.sentence.number, "on $day")
            assertEquals("", card.sentence.rest, "on $day")
            assertEquals("Remembered since 6 October 2026", card.sentence.sentence, "on $day")
            assertEquals(LocalDate(2027, 10, 6), card.next?.date, "the first remembrance day, on $day")
        }
    }

    @Test
    fun `from the first remembrance day it counts in years as before`() {
        val card = MomentCards.build(grandad, engine, LocalDate(2027, 10, 6))
        assertEquals(false, card.firstYear)
        assertEquals(false, MomentCards.firstYear(grandad, engine, LocalDate(2027, 10, 6)), "the tiles and the reveal agree")
        assertEquals("It’s been 1 year since 6 October 2026", card.sentence.sentence)
        assertEquals(LocalDate(2028, 10, 6), card.next?.date)
        // And an older remembrance was never in its first year.
        assertEquals(false, MomentCards.build(nana, engine, today).firstYear)
    }

    @Test
    fun `a remembrance added for a day still to come is in its first year too`() {
        val ahead = grandad.copy(date = LocalDate(2026, 12, 25))
        val card = MomentCards.build(ahead, engine, today)
        assertTrue(card.firstYear)
        assertEquals("Remembered since 25 December 2026", card.sentence.sentence)
    }

    @Test
    fun `the reveal in a remembrance's first year says the day we'll remember`() {
        val sentence = MomentWording.reveal(grandad, days = 0, firstYear = true)
        assertEquals("We’ll remember Grandad on", sentence.lead)
        assertEquals("6 October", sentence.number)
        assertEquals("each year.", sentence.rest)
        assertEquals("We’ll remember Grandad on 6 October each year.", sentence.sentence)
        // After the first remembrance day the reveal reads as before.
        assertEquals("Remembering Grandad 365 days since 6 October 2026.", MomentWording.reveal(grandad, days = 365).sentence)
    }

    @Test
    fun `a first-year remembrance tile reads its name and the date`() {
        assertEquals("Grandad, remembered since 6 October 2026", MomentWording.rememberedSinceTile(grandad))
    }
}
