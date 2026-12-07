/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.home

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.moment.CountingUnit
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
 * @property countNow how far the moment has come today in [next]'s unit (years for a remembrance),
 *   or `null` when it can't be counted (a birthday without a year).
 */
data class HomeTile(
    val moment: Moment,
    val size: TileSize,
    val next: Milestone?,
    val daysUntil: Long?,
    val countUnit: CountingUnit,
    val countNow: Long?,
) {
    val isToday: Boolean get() = daysUntil == 0L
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
        val ordered = moments.map { moment ->
            val next = engine.milestonesIn(moment, onToday).firstOrNull() ?: engine.nextMilestone(moment, today)
            moment to next
        }.sortedWith(compareBy { (_, next) -> next?.let { today.daysUntil(it.date) } ?: Int.MAX_VALUE })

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
            val unit = if (remembrance) CountingUnit.YEARS else next?.unit ?: CountingUnit.YEARS
            val count = if (days == 0L && !remembrance) next?.value else engine.countAt(moment, unit, today)
            HomeTile(moment, size, next, days, unit, count?.takeIf { it > 0 })
        }
    }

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
