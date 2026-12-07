/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

@file:OptIn(ExperimentalTime::class)

package io.github.davinkaru.anyversary.core.counting

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class FullMoonsTest {

    /**
     * Every full moon of 2024–2027 in Universal Time, as published by the
     * U.S. Naval Observatory, Astronomical Applications Department, "Phases of the Moon":
     * https://aa.usno.navy.mil/api/moon/phases/year?year=2024 (and year=2025, 2026, 2027),
     * retrieved 7 December 2026.
     */
    private val usnoFullMoonsUt = listOf(
        "2024-01-25 17:54", "2024-02-24 12:30", "2024-03-25 07:00", "2024-04-23 23:49",
        "2024-05-23 13:53", "2024-06-22 01:08", "2024-07-21 10:17", "2024-08-19 18:26",
        "2024-09-18 02:34", "2024-10-17 11:26", "2024-11-15 21:28", "2024-12-15 09:02",
        "2025-01-13 22:27", "2025-02-12 13:53", "2025-03-14 06:55", "2025-04-13 00:22",
        "2025-05-12 16:56", "2025-06-11 07:44", "2025-07-10 20:37", "2025-08-09 07:55",
        "2025-09-07 18:09", "2025-10-07 03:47", "2025-11-05 13:19", "2025-12-04 23:14",
        "2026-01-03 10:03", "2026-02-01 22:09", "2026-03-03 11:38", "2026-04-02 02:12",
        "2026-05-01 17:23", "2026-05-31 08:45", "2026-06-29 23:56", "2026-07-29 14:36",
        "2026-08-28 04:18", "2026-09-26 16:49", "2026-10-26 04:12", "2026-11-24 14:53",
        "2026-12-24 01:28",
        "2027-01-22 12:17", "2027-02-20 23:23", "2027-03-22 10:44", "2027-04-20 22:27",
        "2027-05-20 10:59", "2027-06-19 00:44", "2027-07-18 15:45", "2027-08-17 07:29",
        "2027-09-15 23:03", "2027-10-15 13:47", "2027-11-14 03:26", "2027-12-13 16:09",
    ).map(::parseUt)

    private fun parseUt(text: String): Instant {
        val (date, time) = text.split(" ")
        val (year, month, day) = date.split("-").map(String::toInt)
        val (hour, minute) = time.split(":").map(String::toInt)
        return LocalDateTime(year, month, day, hour, minute).toInstant(TimeZone.UTC)
    }

    /** Computed full moons from late 2023 to early 2028. */
    private val computed: List<Instant> = run {
        val first = FullMoons.lunationNear(LocalDate(2023, 12, 1))
        (first..first + 55).map(FullMoons::instantOf)
            .filter { it >= parseUt("2024-01-01 00:00") && it < parseUt("2028-01-01 00:00") }
    }

    @Test
    fun `finds exactly the published full moons for 2024 to 2027`() {
        assertEquals(usnoFullMoonsUt.size, computed.size)
    }

    @Test
    fun `each full moon is on the published date - give or take a day`() {
        usnoFullMoonsUt.zip(computed).forEach { (published, ours) ->
            val publishedDate = published.toLocalDateTime(TimeZone.UTC).date
            val ourDate = ours.toLocalDateTime(TimeZone.UTC).date
            assertTrue((ours - published).absoluteValue <= 1.days, "$ours vs $published")
            assertTrue(kotlin.math.abs(publishedDate.toEpochDays() - ourDate.toEpochDays()) <= 1, "$ourDate vs $publishedDate")
        }
    }

    @Test
    fun `each full moon is within a few minutes of the published time`() {
        // Meeus's method is good to well under a minute; USNO rounds to the minute.
        usnoFullMoonsUt.zip(computed).forEach { (published, ours) ->
            assertTrue((ours - published).absoluteValue <= 3.minutes, "$ours vs $published")
        }
    }

    @Test
    fun `the local date of a full moon depends on the time zone`() {
        // 29 June 2026 23:56 UT is already 30 June in Sydney, and still 29 June in Los Angeles.
        val index = FullMoons.lunationNear(LocalDate(2026, 6, 29)).let { near ->
            (near - 1..near + 1).first { FullMoons.localDate(it, TimeZone.UTC) == LocalDate(2026, 6, 29) }
        }
        assertEquals(LocalDate(2026, 6, 29), FullMoons.localDate(index, TimeZone.UTC))
        assertEquals(LocalDate(2026, 6, 30), FullMoons.localDate(index, TimeZone.of("Australia/Sydney")))
        assertEquals(LocalDate(2026, 6, 29), FullMoons.localDate(index, TimeZone.of("America/Los_Angeles")))
    }

    @Test
    fun `full moons count from the next one after the moment - by local date`() {
        val start = LocalDate(2026, 6, 29)

        // In UTC the full moon is on the moment's own day, so the first one counted is 29 July.
        val utc = FullMoonCounting(TimeZone.UTC)
        assertEquals(LocalDate(2026, 7, 29), utc.dateOf(start, 1))
        assertEquals(0L, utc.countAt(start, LocalDate(2026, 7, 28)))
        assertEquals(1L, utc.countAt(start, LocalDate(2026, 7, 29)))

        // In Sydney it is the next day, so it counts.
        val sydney = FullMoonCounting(TimeZone.of("Australia/Sydney"))
        assertEquals(LocalDate(2026, 6, 30), sydney.dateOf(start, 1))
        assertEquals(1L, sydney.countAt(start, LocalDate(2026, 6, 30)))
    }

    @Test
    fun `full moon counts and dates agree`() {
        val way = FullMoonCounting(TimeZone.of("Europe/London"))
        for (start in listOf(LocalDate(1999, 8, 2), LocalDate(2024, 3, 11), LocalDate(2025, 9, 14))) {
            for (n in 1L..150) {
                val date = way.dateOf(start, n)
                assertEquals(n, way.countAt(start, date), "$n from $start")
                assertEquals(n - 1, way.countAt(start, date.minus(1, DateTimeUnit.DAY)), "day before $n from $start")
            }
        }
    }
}
