/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.card

import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** Tries to break the count: a calendar of its own to check against, and awkward words. */
class MomentCountAdversarialTest {
    /** A calendar kept by hand, one day at a time, sharing no arithmetic with the code it checks. */
    private class Day(var year: Int, var month: Int, var day: Int) {
        fun next() {
            day++
            if (day > daysIn(year, month)) {
                day = 1
                month++
            }
            if (month > 12) {
                month = 1
                year++
            }
        }

        fun date() = LocalDate(year, month, day)

        companion object {
            fun daysIn(year: Int, month: Int): Int = when (month) {
                2 -> if (year % 400 == 0 || (year % 4 == 0 && year % 100 != 0)) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }
        }
    }

    /**
     * Walks [length] days on from the start, counting as a person with a calendar would: a new month
     * on the start's own day, or on the month's last day when it's shorter.
     */
    private fun walk(year: Int, month: Int, day: Int, length: Int, check: (LocalDate, LocalDate, CalendarSpan) -> Unit) {
        val start = LocalDate(year, month, day)
        val now = Day(year, month, day)
        var years = 0L
        var months = 0L
        var days = 0L
        for (passed in 1..length) {
            now.next()
            if (now.day == minOf(day, Day.daysIn(now.year, now.month)) && (now.month != month || now.year != year)) {
                days = 0
                months++
                if (months == 12L) {
                    months = 0
                    years++
                }
            } else {
                days++
            }
            check(start, now.date(), CalendarSpan(years, months, days, passed.toLong()))
        }
    }

    private fun checkSpan(start: LocalDate, date: LocalDate, expected: CalendarSpan) {
        val actual = CalendarSpan.between(start, date)
        if (actual != expected) fail("$start to $date: expected $expected, was $actual")
    }

    private fun checkEveryStart(from: Int, to: Int, length: Int) {
        val start = Day(from, 1, 1)
        while (start.year <= to) {
            walk(start.year, start.month, start.day, length, ::checkSpan)
            start.next()
        }
    }

    @Test
    fun `every start day around 1900 agrees with a calendar walked by hand`() = checkEveryStart(1899, 1900, 430)

    @Test
    fun `every start day around 2000 agrees with a calendar walked by hand`() = checkEveryStart(1999, 2000, 430)

    @Test
    fun `every start day around 2100 agrees with a calendar walked by hand`() = checkEveryStart(2099, 2100, 430)

    @Test
    fun `every start day of a leap year and the year before agrees`() = checkEveryStart(2023, 2024, 430)

    @Test
    fun `whole lifetimes agree across century years`() {
        val century = 36_600
        walk(1896, 2, 29, century, ::checkSpan)
        walk(1899, 12, 31, century, ::checkSpan)
        walk(1999, 8, 30, century, ::checkSpan)
        walk(2000, 2, 29, century, ::checkSpan)
        walk(2096, 2, 29, 3000, ::checkSpan)
    }

    @Test
    fun `time never goes backwards and a day is never skipped`() {
        for ((month, day) in listOf(1 to 28, 1 to 29, 1 to 30, 1 to 31, 2 to 28, 2 to 29, 3 to 31, 8 to 31, 12 to 31)) {
            var last = CalendarSpan(0, 0, 0, 0)
            walk(2096, month, day, 4000) { start, date, _ ->
                val span = CalendarSpan.between(start, date)
                val case = "$start to $date: $last then $span"
                assertEquals(last.totalDays + 1, span.totalDays, case)
                val monthsOn = (span.years * 12 + span.months) - (last.years * 12 + last.months)
                if (monthsOn == 0L) {
                    assertEquals(last.days + 1, span.days, case)
                } else {
                    assertEquals(1L, monthsOn, case)
                    assertEquals(0L, span.days, case)
                }
                assertTrue(span.months in 0..11 && span.days in 0..30, case)
                last = span
            }
        }
    }

    @Test
    fun `a 29 February moment has its year on 28 February in 1900 and 2100`() {
        assertEquals(CalendarSpan(4, 0, 0, 1460), CalendarSpan.between(LocalDate(1896, 2, 29), LocalDate(1900, 2, 28)))
        assertEquals(CalendarSpan(4, 0, 1, 1461), CalendarSpan.between(LocalDate(1896, 2, 29), LocalDate(1900, 3, 1)))
        assertEquals(CalendarSpan(100, 0, 0, 36_524), CalendarSpan.between(LocalDate(2000, 2, 29), LocalDate(2100, 2, 28)))
    }

    private fun moment(
        date: LocalDate = START,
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

    private fun count(moment: Moment, today: LocalDate = TODAY): MomentCount = assertNotNull(MomentCount.of(moment, today))

    private fun named(value: Long, one: String) = "$value $one${if (value == 1L) "" else "s"}"

    @Test
    fun `the lines and the spoken count read right on every day of three years`() {
        for ((month, day) in listOf(1 to 31, 2 to 29, 6 to 15)) {
            walk(2024, month, day, 1100) { start, date, span ->
                val count = count(moment(start), date)
                val words = buildList {
                    if (span.years > 0) add(named(span.years, "year"))
                    if (span.months > 0) add(named(span.months, "month"))
                    if (span.days > 0) add(named(span.days, "day"))
                }
                val lines = words.mapIndexed { index, line -> if (index == words.size - 2) "$line and" else line }
                assertEquals(lines, count.full.map { "${it.number} ${it.unit}" }, "$start to $date")
                val spoken = when (words.size) {
                    1 -> words[0]
                    2 -> "${words[0]} and ${words[1]}"
                    else -> "${words[0]}, ${words[1]} and ${words[2]}"
                }
                assertEquals("It’s been $spoken since A good day.", count.spoken(justDays = false), "$start to $date")
                assertEquals(span.years + span.months > 0, count.switches, "$start to $date")
                assertEquals(if (span.days > 0) named(span.days, "day") else null, count.daysInFull?.let { "${it.number} ${it.unit}" })
                assertEquals(span.totalDays.toString(), count.total.number.replace(",", ""))
                assertEquals(if (span.totalDays == 1L) "day" else "days", count.total.unit)
            }
        }
    }

    @Test
    fun `titles that look like the count are said as they were written`() {
        val titles = listOf(
            "days", "day", "days since days", "100 days of code", "1 year, 2 months and, 25 days", "salt and, pepper", "and,",
            "It’s been", "451 days", "years and", "\$1 \\1 {0} %s", "🎉", "Trip 🎉🎉", "नमस्ते", "يوم", "a, b, and, c",
        )
        for (title in titles) for (kind in listOf(MomentKind.STARTED, MomentKind.ACHIEVED, MomentKind.OTHER, MomentKind.ANNIVERSARY)) {
            val count = count(moment(kind = kind, title = title))
            assertEquals("It’s been 1 year, 2 months and 25 days since ${title.trim()}.", count.spoken(false), "\"$title\"")
            assertEquals("It’s been 451 days since ${title.trim()}.", count.spoken(true), "\"$title\"")
        }
    }

    @Test
    fun `phrases that look like the count are said as they were written`() {
        for (phrase in listOf("days", "day trips", "counting days and, nights", "old", "running 🏃‍♀️", "and", "days old")) {
            assertEquals("It’s been 451 days since you started $phrase.", count(moment(phrase = phrase)).spoken(true))
            assertEquals("It’s been 1 year, 2 months and 25 days since you started $phrase.", count(moment(phrase = phrase)).spoken(false))
        }
    }

    @Test
    fun `a sentence keeps its own ending and never gets a second one`() {
        for (ending in listOf(".", "!", "?", "…", "...", "?!")) {
            val spoken = count(moment(kind = MomentKind.OTHER, phrase = "moved house$ending")).spoken(false)
            assertEquals("It’s been 1 year, 2 months and 25 days since you moved house$ending", spoken)
            val padded = count(moment(kind = MomentKind.OTHER, title = "Moving house$ending  \n")).spoken(true)
            assertEquals("It’s been 451 days since Moving house$ending", padded)
        }
    }

    @Test
    fun `names that look like the count stay whole`() {
        for (name in listOf("days", "Day", "Sam and, Jo", "🎈", "Al.", "O’Neil")) {
            assertEquals("$name is 451 days old.", count(moment(kind = MomentKind.BIRTHDAY, owner = Owner.Someone(name))).spoken(true))
            assertEquals(
                "You and $name have been married for 451 days.",
                count(moment(kind = MomentKind.ANNIVERSARY, owner = Owner.Ours(name), occasion = AnniversaryOccasion.WEDDING)).spoken(true),
            )
        }
    }

    @Test
    fun `blank words never reach the count`() {
        for (blank in listOf("", " ", "\n\t")) {
            assertTrue(runCatching { moment(title = blank) }.isFailure)
            assertTrue(runCatching { moment(phrase = blank) }.isFailure)
        }
    }

    @Test
    fun `every kind and owner has one sentence with no gaps and one full stop`() {
        val owners = listOf(Owner.Mine, Owner.Someone("Sam"), Owner.Ours("Alex"))
        for (kind in MomentKind.entries.filter { it != MomentKind.REMEMBRANCE }) for (owner in owners) for (phrase in listOf(null, "met")) {
            for (occasion in if (kind == MomentKind.ANNIVERSARY) AnniversaryOccasion.entries + null else listOf(null)) {
                for (date in listOf(LocalDate(2026, 12, 22), LocalDate(2026, 11, 23), START, LocalDate(1926, 12, 23))) {
                    val count = count(moment(date, kind, owner, phrase, occasion))
                    for (justDays in listOf(false, true)) {
                        val spoken = count.spoken(justDays)
                        assertFalse("  " in spoken || " ." in spoken || ".." in spoken || " ," in spoken, spoken)
                        assertTrue(spoken.endsWith('.') && spoken.count { it == '.' } == 1, spoken)
                        assertTrue(spoken.first().isUpperCase(), spoken)
                    }
                    assertEquals(count.after.trim(), count.after)
                    assertFalse(count.after.startsWith("day"), count.after)
                }
            }
        }
    }

    @Test
    fun `under a month both ways say the same and nothing switches`() {
        walk(2026, 1, 31, 27) { start, date, _ ->
            val count = count(moment(start), date)
            assertFalse(count.switches, "$date")
            assertEquals(count.spoken(false), count.spoken(true))
            assertEquals(count.total, count.daysInFull)
        }
        // The shortest month there is: 28 days, but one month, so it switches.
        val month = count(moment(LocalDate(2026, 1, 31)), LocalDate(2026, 2, 28))
        assertTrue(month.switches)
        assertEquals(listOf(CountPart("1", "month")), month.full)
        assertEquals(CountPart("28", "days"), month.total)
    }

    @Test
    fun `a moment still to come has no count`() {
        assertNull(MomentCount.of(moment(LocalDate(2026, 12, 24)), TODAY))
        assertNull(MomentCount.of(moment(LocalDate(2027, 12, 23)), TODAY))
    }

    @Test
    fun `a moment known only by its month counts from the first`() {
        val count = count(moment(LocalDate(2025, 9, 1), precision = DatePrecision.MONTH))
        assertEquals("It’s been 1 year, 3 months and 22 days since A good day.", count.spoken(false))
    }

    @Test
    fun `thousands of years and days have their commas`() {
        val count = count(moment(LocalDate(1000, 12, 23)))
        assertEquals(listOf(CountPart("1,026", "years")), count.full)
        assertTrue(Regex("\\d{3},\\d{3}").matches(count.total.number), count.total.number)
    }

    private companion object {
        val START = LocalDate(2025, 9, 28)
        val TODAY = LocalDate(2026, 12, 23)
    }
}
