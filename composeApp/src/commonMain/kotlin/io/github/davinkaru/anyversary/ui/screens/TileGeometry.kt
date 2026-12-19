/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.home.TileSize

/**
 * The fixed measurements of a tile on Tiles, in dp (and sp for type), in one place: [TilesTab]
 * draws tiles from these, [TilePlanner] lays their words out around the illustration, and the
 * tests place every illustration in every tile from them.
 */
internal object TileGeometry {
    /** The words keep this far in from a tile's left and right edges … */
    const val PADDING_H = 14f

    /** … and from its top and bottom. */
    const val PADDING_V = 13f

    /** The illustration tilts this far (anticlockwise) into the corner. */
    const val TILT = -8f

    /** The title's line height (sp). */
    const val TITLE_LINE = 18f

    /** "Today" or "Remembering" beside the title (sp). */
    const val BADGE_LINE = 20f

    /** The unit and the next milestone: size and line height (sp). */
    const val SMALL_SIZE = 12f
    const val SMALL_LINE = 16f

    /** Space above the count, and above the next milestone. */
    const val COUNT_GAP = 6f
    const val NEXT_GAP = 10f

    /** Between the number and its unit, when the unit sits beside it. */
    const val UNIT_GAP = 6f

    /** From this text size (font scale) up, the grid is one column. */
    const val ONE_COLUMN = 1.5f

    /** The smallest a tile's count gets to keep a number whole (sp). */
    const val MIN_COUNT = 18f

    /**
     * How a tile's illustration sits in its bottom-right corner at full size: its size, how far it
     * bleeds past the right and bottom edges, and how strongly it shows.
     */
    class Art(val size: Float, val bleedRight: Float, val bleedBottom: Float, val alpha: Float)

    fun art(size: TileSize): Art = when (size) {
        TileSize.LARGE -> Art(168f, bleedRight = 18f, bleedBottom = 14f, alpha = 1f)
        TileSize.TALL -> Art(112f, bleedRight = 16f, bleedBottom = 16f, alpha = 0.85f)
        TileSize.SMALL -> Art(76f, bleedRight = 16f, bleedBottom = 16f, alpha = 0.85f)
        TileSize.WIDE -> Art(96f, bleedRight = 16f, bleedBottom = 16f, alpha = 0.45f)
    }

    /** The shortest a tile is: it grows when its words need the room (see [TilePlanner]). */
    fun minHeight(size: TileSize): Float = when (size) {
        TileSize.LARGE, TileSize.TALL -> 178f
        TileSize.WIDE, TileSize.SMALL -> 84f
    }

    /** The count's size before it steps down to fit (sp). */
    fun countSize(size: TileSize, single: Boolean): Float = when {
        size == TileSize.LARGE -> 60f
        size == TileSize.TALL && !single -> 38f
        else -> 26f
    }

    /** Whether a tile shows its next milestone (or today's) under its count. */
    fun showsNext(size: TileSize, single: Boolean): Boolean = when (size) {
        TileSize.LARGE, TileSize.TALL -> true
        TileSize.SMALL -> single
        TileSize.WIDE -> false
    }
}
