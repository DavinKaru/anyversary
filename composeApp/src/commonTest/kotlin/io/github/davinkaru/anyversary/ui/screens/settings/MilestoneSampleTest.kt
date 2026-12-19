/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.core.moment.DatePrecision
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

class MilestoneSampleTest {
    @Test
    fun theSampleAndItsMonthCanBeMadeOnEveryDayOfTheYear() {
        // 2027 and 2028: a common year and a leap year, so 29 February is covered too.
        var today = LocalDate(2027, 1, 1)
        val end = LocalDate(2029, 1, 1)
        while (today < end) {
            val sample = milestoneSample(today)
            assertEquals(DatePrecision.DAY, sample.datePrecision)
            sampleMonth(sample) // Threw on every day but one a month: a month-only date not on the 1st.
            today = today.plus(1, DateTimeUnit.DAY)
        }
    }

    @Test
    fun theMonthIsTheSamplesMonthAndYear() {
        // 20 December 2026: the sample started on 3 January 2019.
        val sample = milestoneSample(LocalDate(2026, 12, 20))
        assertEquals(LocalDate(2019, 1, 3), sample.date)
        assertEquals("January 2019", sampleMonth(sample))
    }
}
