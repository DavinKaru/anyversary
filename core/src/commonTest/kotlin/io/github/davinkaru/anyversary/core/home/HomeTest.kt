/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.home

import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeTest {
    private val engine = DefaultMilestoneEngine(TimeZone.UTC)

    /** "Now · 6 Dec 2026" in the screen designs. */
    private val today = LocalDate(2026, 12, 6)

    private fun moment(id: String, date: LocalDate, kind: MomentKind, owner: Owner = Owner.Mine, phrase: String? = null, occasion: AnniversaryOccasion? = null) = Moment(
        id = MomentId(id),
        title = id.replaceFirstChar { it.uppercaseChar() },
        phrase = phrase,
        date = date,
        kind = kind,
        owner = owner,
        countingIn = null,
        headsUp = HeadsUp.NONE,
        anniversaryOf = occasion,
    )

    // 1,000 days today.
    private val running = moment("running", LocalDate(2024, 3, 11), MomentKind.STARTED, phrase = "running")

    // 6 years in 6 days.
    private val wedding = moment("wedding", LocalDate(2020, 12, 12), MomentKind.ANNIVERSARY, occasion = AnniversaryOccasion.WEDDING)

    // 11 years today.
    private val nana = moment("nana", LocalDate(2015, 12, 6), MomentKind.REMEMBRANCE, owner = Owner.Someone("Nana"))

    // 10,000 days old in 12 days.
    private val sam = moment("sam", LocalDate(1999, 8, 2), MomentKind.BIRTHDAY, owner = Owner.Someone("Sam"))

    // 448 days today; 500 days in January.
    private val piano = moment("piano", LocalDate(2025, 9, 14), MomentKind.STARTED, phrase = "learning the piano")

    private val all = listOf(running, wedding, nana, sam, piano)

    @Test
    fun `today's milestones sit together - the biggest first`() {
        val timeline = HomeTimeline.build(all, engine, today)
        assertEquals(listOf("1,000 days of running", "11 years remembering Nana"), timeline.today.map { it.sentence.text })
        assertTrue(timeline.today.all { it.daysFromToday == 0L })
    }

    @Test
    fun `upcoming runs furthest first - down to the closest just above today`() {
        val upcoming = HomeTimeline.build(all, engine, today).upcoming
        assertEquals(upcoming.sortedByDescending { it.milestone.date }, upcoming)
        assertTrue(upcoming.all { it.milestone.date > today })
        val closest = upcoming.last()
        assertEquals("6 years married", closest.sentence.text)
        assertEquals(6L, closest.daysFromToday)
        assertTrue(upcoming.any { it.sentence.text == "Sam turns 10,000 days old" && it.daysFromToday == 12L })
    }

    @Test
    fun `past runs most recent first - in the past tense`() {
        val past = HomeTimeline.build(all, engine, today).past
        assertEquals(past.sortedByDescending { it.milestone.date }, past)
        assertTrue(past.all { it.milestone.date < today && it.daysFromToday < 0 })
        val birthday = past.first { it.moment == sam && it.milestone.date == LocalDate(2026, 8, 2) }
        assertEquals("Sam turned 27", birthday.sentence.text)
    }

    @Test
    fun `a moment's next milestone shows even beyond the horizon`() {
        val upcoming = HomeTimeline.build(listOf(running), engine, today, horizonDays = 1).upcoming
        assertEquals(listOf(engine.nextMilestone(running, today)), upcoming.map { it.milestone })
    }

    @Test
    fun `scrolling up reaches further ahead - twice as far each time up to a hundred years`() {
        val reaches = generateSequence(HomeTimeline.HORIZON_DAYS) { HomeTimeline.widerHorizon(it) }.toList()
        assertEquals(listOf(365, 730, 1_460, 2_920, 5_840, 11_680, 23_360, 36_525), reaches)

        val year = HomeTimeline.build(listOf(sam), engine, today).upcoming
        val further = HomeTimeline.build(listOf(sam), engine, today, horizonDays = 730).upcoming
        assertTrue(further.size > year.size)
        // The year ahead is all still there, at the bottom of what's upcoming (closest to today).
        assertEquals(year, further.takeLast(year.size))
        assertTrue(further.first().milestone.date > year.first().milestone.date)
    }

    @Test
    fun `tiles are ordered by the closest milestone and sized by it`() {
        val tiles = HomeTiles.build(all, engine, today)
        assertEquals(listOf(running, nana, wedding, sam, piano), tiles.map { it.moment })
        assertEquals(listOf(TileSize.LARGE, TileSize.WIDE, TileSize.TALL, TileSize.TALL, TileSize.SMALL), tiles.map { it.size })

        val first = tiles.first()
        assertTrue(first.isToday)
        assertEquals(1_000L, first.countNow)

        val married = tiles.first { it.moment == wedding }
        assertEquals(CountingUnit.YEARS, married.countUnit)
        assertEquals(5L, married.countNow)
        assertEquals(6L, married.daysUntil)

        val remembrance = tiles.first { it.moment == nana }
        assertEquals(CountingUnit.YEARS, remembrance.countUnit)
        assertEquals(11L, remembrance.countNow)
    }

    @Test
    fun `full-width tiles get a row - the rest pair up`() {
        val tiles = HomeTiles.build(all, engine, today)
        assertEquals(
            listOf(listOf(running), listOf(nana), listOf(wedding, sam), listOf(piano)),
            HomeTiles.rows(tiles, columns = 2).map { row -> row.map { it.moment } },
        )
        assertEquals(tiles.map { listOf(it) }, HomeTiles.rows(tiles, columns = 1))
    }

    @Test
    fun `a half tile moves up past a full-width one so no row has a gap`() {
        val small = HomeTiles.build(listOf(piano), engine, today).single().copy(size = TileSize.SMALL)
        val wide = HomeTiles.build(listOf(nana), engine, today).single()
        val other = small.copy(moment = running)
        assertEquals(listOf(listOf(small, other), listOf(wide)), HomeTiles.rows(listOf(small, wide, other), columns = 2))
    }
}
