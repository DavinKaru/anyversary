/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.home

import io.github.davinkaru.anyversary.core.card.MomentCards
import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.DatePrecision
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** How much room a tile takes in the two-column grid, by how close its next milestone is. */
enum class TileSize(val fullWidth: Boolean) {
    /** Today's milestone: two columns wide, twice as tall, filled with the moment's colour. */
    LARGE(fullWidth = true),

    /** The next two milestones after today: one column wide, twice as tall. */
    TALL(fullWidth = false),

    /** Everything after those. */
    SMALL(fullWidth = false),

    /** A remembrance: two columns wide, quiet. */
    WIDE(fullWidth = true),
}

/**
 * One moment's tile.
 *
 * @property next the milestone the tile points to: today's, or the next one after today. `null`
 *   when the moment has none to come.
 * @property daysUntil days from today to [next]; 0 for today.
 * @property countUnit the unit the tile counts in: today's milestone's on today's tile, otherwise
 *   the moment's own smallest unit (days, unless it isn't counted in days).
 * @property countNow how far the moment has come today in [countUnit], or `null` when it can't be
 *   counted (a birthday without a year).
 * @property firstYear a remembrance before its first remembrance day: its tile shows "since" and
 *   the date instead of a count ([io.github.davinkaru.anyversary.core.card.MomentCards.firstYear]).
 */
data class HomeTile(
    val moment: Moment,
    val size: TileSize,
    val next: Milestone?,
    val daysUntil: Long?,
    val countUnit: CountingUnit,
    val countNow: Long?,
    val firstYear: Boolean = false,
) {
    val isToday: Boolean get() = daysUntil == 0L

    /**
     * A birthday without a year: a day that comes round, not a count. Its tile shows the date as
     * the hero ([io.github.davinkaru.anyversary.core.reminder.MomentWording.everyYearDate]) and
     * "Every year · next in 12 days" under it, sized by how soon the day comes like any tile.
     */
    val everyYear: Boolean get() = moment.datePrecision == DatePrecision.NO_YEAR
}

/** Builds and arranges the home tiles. Also the basis for home-screen widgets later. */
object HomeTiles {
    /** How many tiles after today's are tall. */
    const val TALL_TILES: Int = 2

    /**
     * Every moment's tile, the closest next milestone first: today's, then the soonest. Ties keep
     * the moments' own order.
     */
    fun build(moments: List<Moment>, engine: MilestoneEngine, today: LocalDate): List<HomeTile> {
        val onToday = object : ClosedRange<LocalDate> {
            override val start = today
            override val endInclusive = today
        }
        // Remembrances come last, quietly, after every other moment.
        val ordered = moments.map { moment ->
            val next = engine.milestonesIn(moment, onToday).firstOrNull() ?: engine.nextMilestone(moment, today)
            moment to next
        }.sortedWith(
            compareBy<Pair<Moment, Milestone?>> { (moment, _) -> moment.kind == MomentKind.REMEMBRANCE }
                .thenBy { (_, next) -> next?.let { today.daysUntil(it.date) } ?: Int.MAX_VALUE },
        )

        var tallLeft = TALL_TILES
        return ordered.map { (moment, next) ->
            val days = next?.let { today.daysUntil(it.date).toLong() }
            val remembrance = moment.kind == MomentKind.REMEMBRANCE
            val size = when {
                remembrance -> TileSize.WIDE
                days == 0L -> TileSize.LARGE
                tallLeft > 0 -> TileSize.TALL.also { tallLeft-- }
                else -> TileSize.SMALL
            }
            // Today's tile shows today's milestone; every other tile counts in the moment's own
            // smallest unit ("2,185 days", "98 full moons").
            val landsToday = days == 0L && !remembrance
            val unit = if (landsToday) next?.unit ?: CountingUnit.DAYS else ownUnit(engine, moment)
            val count = if (landsToday) next?.value else engine.countAt(moment, unit, today)
            HomeTile(moment, size, next, days, unit, count?.takeIf { it > 0 }, firstYear = remembrance && MomentCards.firstYear(moment, engine, today))
        }
    }

    /** The smallest unit [moment] is counted in: days, else weeks, months, full moons, then years. */
    private fun ownUnit(engine: MilestoneEngine, moment: Moment): CountingUnit {
        val counted = engine.rulesFor(moment).countingIn
        return SMALLEST_FIRST.firstOrNull { it in counted } ?: CountingUnit.YEARS
    }

    private val SMALLEST_FIRST = listOf(CountingUnit.DAYS, CountingUnit.WEEKS, CountingUnit.MONTHS, CountingUnit.FULL_MOONS, CountingUnit.YEARS)

    /**
     * [tiles] in rows for a grid of [columns] (1 or 2). Full-width tiles get a row of their own;
     * the others pair up in order, the second of a pair moving up past any full-width tile in
     * between, so no row has a gap but the last.
     */
    fun rows(tiles: List<HomeTile>, columns: Int): List<List<HomeTile>> {
        if (columns <= 1) return tiles.map { listOf(it) }
        val rows = mutableListOf<MutableList<HomeTile>>()
        var open: MutableList<HomeTile>? = null
        for (tile in tiles) {
            when {
                tile.size.fullWidth -> rows += mutableListOf(tile)
                open != null -> {
                    open += tile
                    open = null
                }
                else -> {
                    val row = mutableListOf(tile)
                    rows += row
                    open = row
                }
            }
        }
        return rows
    }
}
