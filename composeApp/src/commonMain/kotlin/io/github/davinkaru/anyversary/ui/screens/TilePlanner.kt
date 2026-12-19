/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Where an illustration's ink reaches on a tile, at full size: for each [STEP]-dp band up from the
 * tile's bottom edge, how far in from the right edge (in whole dp, rounded up). Read from the
 * generated [TileOutlines]; the drawing is scaled about the tile's bottom-right corner, so a
 * smaller drawing's outline is this one scaled.
 */
internal class TileOutline(private val bands: IntArray) {

    /** How far in from the right edge the ink reaches between [low] and [high] dp up from the bottom, drawn at [scale]. */
    fun reach(low: Float, high: Float, scale: Float): Float {
        if (scale <= 0f || high < 0f || bands.isEmpty()) return 0f
        val from = floor(max(0f, low) / scale / STEP).toInt()
        val to = min(floor(high / scale / STEP).toInt(), bands.lastIndex)
        var most = 0
        for (i in from..to) most = max(most, bands[i])
        return most * scale
    }

    companion object {
        const val STEP = 2f

        /** A tile with no illustration. */
        val None = TileOutline(IntArray(0))

        /** From the table's form: the bands' reaches, comma-separated. */
        fun parse(bands: String): TileOutline =
            TileOutline(if (bands.isEmpty()) IntArray(0) else bands.split(',').map { it.toInt() }.toIntArray())
    }
}

/**
 * What a tile's words need, in dp, as measured once from their text (intrinsic sizes, before
 * anything is placed). [nextLines] says how many lines the next milestone takes at a width; null
 * when the tile shows none. [wrapFloor] is the narrowest a line that wraps may be: [TilePlanner.FLOOR_EMS]
 * ems of the small text at the person's text size.
 */
internal class TileWords(
    val titleRow: Float,
    val titleWidth: Float,
    val count: Count?,
    val nextLine: Float,
    val nextLines: ((width: Float) -> Int)?,
    val wrapFloor: Float,
) {
    /** The number at its full size, its unit, and the smallest share of its size it may shrink to. */
    class Count(val numberWidth: Float, val numberHeight: Float, val unitWidth: Float, val unitHeight: Float, val minScale: Float)
}

/** One block of words: its top, its height and the width it may use, from the tile's left padding. */
internal class TileBlock(val top: Float, val height: Float, val width: Float)

/**
 * A tile laid out: its height, the illustration's scale, and where each block of words goes. The
 * count's unit sits beside the number or [unitBelow] it; the number is drawn at [countScale].
 */
internal class TilePlan(
    val height: Float,
    val artScale: Float,
    val title: TileBlock,
    val count: TileBlock?,
    val unitBelow: Boolean,
    val countScale: Float,
    val next: TileBlock?,
)

/**
 * Lays a tile's words out around its illustration, so the illustration stays big and never sits
 * under them (the rules Davin approved for bug #1, 19 December 2026):
 *
 * 1. The illustration keeps its full size in its corner. It shrinks only as a last resort, in 5%
 *    steps, when the tile can't grow any further.
 * 2. The words stack from the top: the title, the count, then the next milestone straight under it.
 * 3. Each block of words is as wide as the illustration's outline allows at its own height, keeping
 *    [GAP] from the ink.
 * 4. The unit sits beside the number when both fit; otherwise it goes under the number, which then
 *    shrinks only if it still doesn't fit alone (never below its minimum, unless even the tile's
 *    whole width can't hold it there: then it shrinks to that width, whole rather than cut off).
 * 5. No cramped wrapping: a line that wraps gets at least [FLOOR_EMS] ems of the small text. When the
 *    words can't have that beside the illustration, the tile grows taller (up to twice the height
 *    it would need without one), which moves the illustration down, away from them.
 *
 * All sizes are dp. Pure arithmetic over the outline and the measured words: it runs in layout,
 * and the tests run it over every illustration, tile size and text size.
 */
internal object TilePlanner {
    /** The words keep at least this far from the ink. */
    const val GAP = 4f

    /** A line that wraps is at least this many ems of the small text wide. */
    const val FLOOR_EMS = 8f

    private const val HEIGHT_STEP = 2f
    private const val SCALE_STEP = 0.05f
    private const val MOST_LINES = 8

    /** The tile's own height and layout: the shortest it can be with the illustration as big as possible. */
    fun arrange(width: Float, minHeight: Float, words: TileWords, outline: TileOutline): TilePlan {
        val tallest = 2 * max(minHeight, natural(width, words))
        var scale = 1f
        while (scale > 0f) {
            var height = minHeight
            while (height <= tallest) {
                plan(width, height, scale, words, outline)?.let { return it }
                height += HEIGHT_STEP
            }
            scale = next(scale)
        }
        return fallback(width, max(minHeight, natural(width, words)), words)
    }

    /** The layout at a height the tile is given (a row of two takes the taller tile's height). */
    fun fit(width: Float, height: Float, words: TileWords, outline: TileOutline): TilePlan {
        var scale = 1f
        while (scale > 0f) {
            plan(width, height, scale, words, outline)?.let { return it }
            scale = next(scale)
        }
        return fallback(width, height, words)
    }

    private fun next(scale: Float) = (floor(scale / SCALE_STEP + 0.5f) - 1) * SCALE_STEP

    /** With no illustration at all: always possible, so the tile has words even in the worst case. */
    private fun fallback(width: Float, height: Float, words: TileWords): TilePlan =
        plan(width, height, 0f, words, TileOutline.None, fits = false)!!

    /** How tall the words need the tile to be with nothing beside them. */
    private fun natural(width: Float, words: TileWords): Float {
        val plan = plan(width, Float.MAX_VALUE / 4, 0f, words, TileOutline.None, fits = false)!!
        val bottom = listOfNotNull(plan.title, plan.count, plan.next).maxOf { it.top + it.height }
        return bottom + TileGeometry.PADDING_V
    }

    /**
     * The layout at one [height] and illustration [scale], or null when the rules can't all be met
     * there. With [fits] false it never gives up (the words may run past the bottom, to be clipped).
     */
    fun plan(
        width: Float,
        height: Float,
        scale: Float,
        words: TileWords,
        outline: TileOutline,
        fits: Boolean = true,
    ): TilePlan? {
        val pad = TileGeometry.PADDING_H
        val full = max(0f, floor(width - 2 * pad))
        val floorWidth = min(words.wrapFloor, full)

        /** The width a block may use between [top] and [bottom]: up to the ink, less [GAP]. */
        fun room(top: Float, bottom: Float): Float {
            val reach = outline.reach(height - bottom - GAP, height - top + GAP, scale)
            return min(full, floor(width - pad - max(pad, reach + GAP)))
        }

        var y = TileGeometry.PADDING_V
        val titleWidth = room(y, y + words.titleRow)
        if (fits && titleWidth < min(floorWidth, words.titleWidth)) return null
        val title = TileBlock(y, words.titleRow, max(0f, titleWidth))
        y += words.titleRow

        var count: TileBlock? = null
        var below = false
        var countScale = 1f
        words.count?.let { c ->
            y += TileGeometry.COUNT_GAP
            val unitGap = if (c.unitWidth > 0f) TileGeometry.UNIT_GAP else 0f
            val besideHeight = max(c.numberHeight, c.unitHeight)
            val besideWidth = room(y, y + besideHeight)
            // A dp to spare: the pieces are measured and placed in whole pixels.
            if (c.numberWidth + unitGap + c.unitWidth + 1f <= besideWidth) {
                count = TileBlock(y, besideHeight, besideWidth)
            } else {
                below = true
                val belowWidth = room(y, y + c.numberHeight + c.unitHeight)
                countScale = min(1f, belowWidth / c.numberWidth)
                if (fits && countScale < c.minScale && belowWidth < full) return null
                if (fits && c.unitWidth > belowWidth && belowWidth < full) return null
                countScale = max(0f, countScale)
                count = TileBlock(y, c.numberHeight * countScale + c.unitHeight, max(0f, belowWidth))
            }
            y += count.height
        }

        var next: TileBlock? = null
        words.nextLines?.let { lines ->
            y += TileGeometry.NEXT_GAP
            for (k in 1..MOST_LINES) {
                val w = room(y, y + k * words.nextLine)
                if (w <= 0f) break
                val n = lines(w)
                if (n <= k) {
                    if (fits && n > 1 && w < floorWidth) return null
                    next = TileBlock(y, n * words.nextLine, w)
                    break
                }
            }
            if (next == null) {
                if (fits) return null
                next = TileBlock(y, lines(full) * words.nextLine, full)
            }
            y += next.height
        }

        if (fits && y > height - TileGeometry.PADDING_V) return null
        return TilePlan(height, scale, title, count, below, countScale, next)
    }
}
