/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.counting

import kotlinx.datetime.LocalDate
import kotlin.test.assertEquals
import kotlin.test.Test

class CalendarCountingTest {

    @Test
    fun `days and weeks count whole units after the moment`() {
        val start = LocalDate(2025, 9, 14)
        assertEquals(0L, DaysCounting.countAt(start, start))
        assertEquals(0L, DaysCounting.countAt(start, LocalDate(2025, 9, 1)))
        assertEquals(448L, DaysCounting.countAt(start, LocalDate(2026, 12, 6)))
        assertEquals(LocalDate(2027, 1, 27), DaysCounting.dateOf(start, 500))

        assertEquals(LocalDate(2027, 8, 15), WeeksCounting.dateOf(start, 100))
        assertEquals(99L, WeeksCounting.countAt(start, LocalDate(2027, 8, 14)))
        assertEquals(100L, WeeksCounting.countAt(start, LocalDate(2027, 8, 15)))
    }

    @Test
    fun `months clamp to month end and always count from the original date`() {
        val start = LocalDate(2024, 1, 31)
        assertEquals(LocalDate(2024, 2, 29), MonthsCounting.dateOf(start, 1)) // leap year
        assertEquals(LocalDate(2024, 3, 31), MonthsCounting.dateOf(start, 2)) // back to the 31st, not the 29th
        assertEquals(LocalDate(2024, 4, 30), MonthsCounting.dateOf(start, 3))
        assertEquals(LocalDate(2025, 2, 28), MonthsCounting.dateOf(start, 13)) // not a leap year

        assertEquals(0L, MonthsCounting.countAt(start, LocalDate(2024, 2, 28)))
        assertEquals(1L, MonthsCounting.countAt(start, LocalDate(2024, 2, 29)))
        assertEquals(1L, MonthsCounting.countAt(start, LocalDate(2024, 3, 30)))
        assertEquals(2L, MonthsCounting.countAt(start, LocalDate(2024, 3, 31)))
        assertEquals(13L, MonthsCounting.countAt(start, LocalDate(2025, 2, 28)))
    }

    @Test
    fun `29 February anniversaries fall on 28 February in other years`() {
        val start = LocalDate(2024, 2, 29)
        assertEquals(LocalDate(2025, 2, 28), YearsCounting.dateOf(start, 1))
        assertEquals(LocalDate(2027, 2, 28), YearsCounting.dateOf(start, 3))
        assertEquals(LocalDate(2028, 2, 29), YearsCounting.dateOf(start, 4))

        assertEquals(0L, YearsCounting.countAt(start, LocalDate(2025, 2, 27)))
        assertEquals(1L, YearsCounting.countAt(start, LocalDate(2025, 2, 28)))
        assertEquals(3L, YearsCounting.countAt(start, LocalDate(2028, 2, 28)))
        assertEquals(4L, YearsCounting.countAt(start, LocalDate(2028, 2, 29)))
    }

    @Test
    fun `counts and dates agree for every unit`() {
        val starts = listOf(LocalDate(2024, 1, 31), LocalDate(2024, 2, 29), LocalDate(1999, 8, 2), LocalDate(2020, 12, 31))
        for (way in listOf(DaysCounting, WeeksCounting, MonthsCounting, YearsCounting)) {
            for (start in starts) {
                for (n in 1L..60) {
                    val date = way.dateOf(start, n)
                    assertEquals(n, way.countAt(start, date), "${way.unit} $n from $start")
                }
            }
        }
    }
}
