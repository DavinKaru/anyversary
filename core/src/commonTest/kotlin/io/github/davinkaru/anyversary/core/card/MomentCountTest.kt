/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.card

import io.github.davinkaru.anyversary.core.counting.MonthsCounting
import io.github.davinkaru.anyversary.core.counting.YearsCounting
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MomentCountTest {
    private fun moment(
        date: LocalDate,
        kind: MomentKind = MomentKind.STARTED,
        owner: Owner = Owner.Mine,
        phrase: String? = null,
        occasion: AnniversaryOccasion? = null,
        precision: DatePrecision = DatePrecision.DAY,
        title: String = "A good day",
    ) = Moment(
        id = MomentId("m"),
        title = title,
        phrase = phrase,
        date = date,
        datePrecision = precision,
        kind = kind,
        owner = owner,
        headsUp = HeadsUp.NONE,
        anniversaryOf = occasion,
    )

    private fun span(start: LocalDate, date: LocalDate) =
        CalendarSpan.between(start, date).let { Triple(it.years, it.months, it.days) }

    private fun lines(start: LocalDate, date: LocalDate): List<String> =
        assertNotNull(MomentCount.of(moment(start, phrase = "running"), date)).full.map { "${it.number} ${it.unit}" }

    @Test
    fun `years months and days are counted from the moment's own date`() {
        val span = CalendarSpan.between(LocalDate(2025, 9, 28), LocalDate(2026, 12, 23))
        assertEquals(CalendarSpan(years = 1, months = 2, days = 25, totalDays = 451), span)
    }

    @Test
    fun `nothing is counted on or before the day itself`() {
        val day = LocalDate(2026, 12, 23)
        assertEquals(CalendarSpan(0, 0, 0, 0), CalendarSpan.between(day, day))
        assertEquals(CalendarSpan(0, 0, 0, 0), CalendarSpan.between(day, LocalDate(2026, 12, 1)))
    }

    @Test
    fun `a 29 February moment has its year on 28 February and on 29 February in a leap year`() {
        val leap = LocalDate(2024, 2, 29)
        assertEquals(Triple(0L, 11L, 29L), span(leap, LocalDate(2025, 2, 27)))
        assertEquals(Triple(1L, 0L, 0L), span(leap, LocalDate(2025, 2, 28)))
        assertEquals(Triple(1L, 0L, 1L), span(leap, LocalDate(2025, 3, 1)))
        assertEquals(Triple(3L, 11L, 30L), span(leap, LocalDate(2028, 2, 28)))
        assertEquals(Triple(4L, 0L, 0L), span(leap, LocalDate(2028, 2, 29)))
    }

    @Test
    fun `moments late in the month reach a month on the last day of a shorter one`() {
        for (day in 29..31) {
            assertEquals(Triple(0L, 1L, 0L), span(LocalDate(2026, 1, day), LocalDate(2026, 2, 28)), "from the ${day}th")
            assertEquals(Triple(0L, 1L, 1L), span(LocalDate(2026, 1, day), LocalDate(2026, 3, 1)), "from the ${day}th")
            assertEquals(Triple(0L, 2L, 0L), span(LocalDate(2026, 1, day), LocalDate(2026, 3, day)), "from the ${day}th")
        }
        assertEquals(Triple(0L, 1L, 30L), span(LocalDate(2026, 1, 31), LocalDate(2026, 3, 30)))
        assertEquals(Triple(0L, 3L, 0L), span(LocalDate(2026, 1, 31), LocalDate(2026, 4, 30)))
    }

    @Test
    fun `every day of six years agrees with the milestones and leaves under a month of days`() {
        for (start in listOf(LocalDate(2024, 2, 29), LocalDate(2023, 1, 31), LocalDate(2023, 12, 30), LocalDate(2025, 6, 15))) {
            for (n in 0..2200) {
                val date = start.plus(n, DateTimeUnit.DAY)
                val span = CalendarSpan.between(start, date)
                assertEquals(YearsCounting.countAt(start, date), span.years, "$start to $date")
                assertEquals(MonthsCounting.countAt(start, date), span.years * 12 + span.months, "$start to $date")
                assertTrue(span.days in 0..30, "$start to $date: $span")
                assertEquals(n.toLong(), span.totalDays)
            }
        }
    }

    @Test
    fun `and follows the last unit but one`() {
        assertEquals(listOf("1 year", "2 months and", "25 days"), lines(LocalDate(2025, 9, 28), LocalDate(2026, 12, 23)))
    }

    @Test
    fun `a unit at zero is left out`() {
        val today = LocalDate(2026, 12, 23)
        assertEquals(listOf("3 years and", "4 days"), lines(LocalDate(2023, 12, 19), today))
        assertEquals(listOf("2 years and", "1 month"), lines(LocalDate(2024, 11, 23), today))
        assertEquals(listOf("5 months and", "1 day"), lines(LocalDate(2026, 7, 22), today))
        assertEquals(listOf("10 years"), lines(LocalDate(2016, 12, 23), today))
    }

    @Test
    fun `exactly a month or a year is one line that still switches to days`() {
        val month = assertNotNull(MomentCount.of(moment(LocalDate(2026, 11, 23)), LocalDate(2026, 12, 23)))
        assertEquals(listOf(CountPart("1", "month")), month.full)
        assertEquals(CountPart("30", "days"), month.total)
        assertTrue(month.switches)
        assertNull(month.daysInFull)
        val year = assertNotNull(MomentCount.of(moment(LocalDate(2025, 12, 23)), LocalDate(2026, 12, 23)))
        assertEquals(listOf(CountPart("1", "year")), year.full)
        assertEquals(CountPart("365", "days"), year.total)
        assertTrue(year.switches)
    }

    @Test
    fun `under a month there is nothing to switch`() {
        val count = assertNotNull(MomentCount.of(moment(LocalDate(2026, 12, 11), phrase = "pottery"), LocalDate(2026, 12, 23)))
        assertEquals(listOf(CountPart("12", "days")), count.full)
        assertFalse(count.switches)
        assertEquals("It’s been 12 days since you started pottery.", count.spoken(justDays = false))
        val one = assertNotNull(MomentCount.of(moment(LocalDate(2026, 12, 22)), LocalDate(2026, 12, 23)))
        assertEquals(listOf(CountPart("1", "day")), one.full)
        assertFalse(one.switches)
    }

    @Test
    fun `a hundred years`() {
        val count = assertNotNull(MomentCount.of(moment(LocalDate(1926, 12, 23), MomentKind.BIRTHDAY, Owner.Someone("Ada")), LocalDate(2026, 12, 23)))
        assertEquals(listOf(CountPart("100", "years")), count.full)
        assertEquals(CountPart("36,525", "days"), count.total)
        assertEquals("Ada is 36,525 days old.", count.spoken(justDays = true))
    }

    @Test
    fun `the days in the full count are the number that grows into the total`() {
        val count = assertNotNull(MomentCount.of(moment(LocalDate(2025, 9, 28)), LocalDate(2026, 12, 23)))
        assertEquals(CountPart("25", "days"), count.daysInFull)
        assertEquals(CountPart("451", "days"), count.total)
    }

    @Test
    fun `a remembrance a birthday without a year and a moment that began today have no count`() {
        val today = LocalDate(2026, 12, 23)
        assertNull(MomentCount.of(moment(LocalDate(2015, 12, 6), MomentKind.REMEMBRANCE, Owner.Someone("Nana")), today))
        assertNull(MomentCount.of(moment(LocalDate(2024, 8, 2), MomentKind.BIRTHDAY, precision = DatePrecision.NO_YEAR), today))
        assertNull(MomentCount.of(moment(today), today))
    }

    @Test
    fun `the sentence reads right for every kind and owner`() {
        val today = LocalDate(2026, 12, 23)
        val date = LocalDate(2025, 9, 28)
        fun spoken(kind: MomentKind, owner: Owner, phrase: String? = null, occasion: AnniversaryOccasion? = null) =
            assertNotNull(MomentCount.of(moment(date, kind, owner, phrase, occasion), today)).spoken(justDays = false)
        val sam = Owner.Someone("Sam")
        val alex = Owner.Ours("Alex")
        val count = "1 year, 2 months and 25 days"

        assertEquals("Sam is $count old.", spoken(MomentKind.BIRTHDAY, sam))
        assertEquals("You are $count old.", spoken(MomentKind.BIRTHDAY, Owner.Mine))
        assertEquals("It’s been $count since you started learning the piano.", spoken(MomentKind.STARTED, Owner.Mine, "learning the piano"))
        assertEquals("It’s been $count since Sam started running.", spoken(MomentKind.STARTED, sam, "running"))
        assertEquals("It’s been $count since you & Alex started running.", spoken(MomentKind.STARTED, alex, "running"))
        assertEquals("It’s been $count since A good day.", spoken(MomentKind.STARTED, Owner.Mine))
        assertEquals("You and Alex have been married for $count.", spoken(MomentKind.ANNIVERSARY, alex, occasion = AnniversaryOccasion.WEDDING))
        assertEquals("You and Alex have been together for $count.", spoken(MomentKind.ANNIVERSARY, alex, occasion = AnniversaryOccasion.GETTING_TOGETHER))
        assertEquals("It’s been $count since you & Alex met.", spoken(MomentKind.ANNIVERSARY, alex, "met", AnniversaryOccasion.OTHER))
        assertEquals("It’s been $count since you ran your first marathon.", spoken(MomentKind.ACHIEVED, Owner.Mine, "ran my first marathon"))
        assertEquals("It’s been $count since Sam moved house!", spoken(MomentKind.OTHER, sam, "moved house!"))
        assertEquals("It’s been $count since Sam said “yes!”", spoken(MomentKind.OTHER, sam, "said “yes!”"))
        assertEquals("It’s been $count since Sam said “yes”.", spoken(MomentKind.OTHER, sam, "said “yes”"))
    }

    @Test
    fun `a count of one day takes only its own unit out of the sentence`() {
        val count = assertNotNull(MomentCount.of(moment(LocalDate(2026, 12, 22), phrase = "daydreaming"), LocalDate(2026, 12, 23)))
        assertEquals("since you started daydreaming", count.after)
    }
}
