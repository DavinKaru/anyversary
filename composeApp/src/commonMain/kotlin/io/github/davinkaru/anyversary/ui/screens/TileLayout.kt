/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.home.TileSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A tile's contents laid out by [TilePlanner]: the [illustration] in the bottom-right corner, as big
 * as the words allow (full size unless they can't fit even with the tile grown), and the [title]
 * row, the count ([number] and [unit]) and the [next] milestone stacked from the top, each block as
 * wide as the illustration's [outline] allows at its height. The tile grows taller when the words
 * need it; a row of tiles asks for that height through intrinsic measurement, so nothing is
 * measured twice.
 *
 * [nextText] is the next milestone's text, which the line counts kept between passes belong to.
 * Each piece of text is measured once, at its final width. What the planner needs beforehand comes
 * from intrinsic sizes (single-line widths, and the height of the next milestone at a width).
 */
@Composable
internal fun TileLayout(
    size: TileSize,
    outline: TileOutline,
    modifier: Modifier = Modifier,
    illustration: (@Composable () -> Unit)?,
    title: @Composable () -> Unit,
    number: (@Composable () -> Unit)?,
    unit: (@Composable () -> Unit)?,
    next: (@Composable () -> Unit)?,
    nextText: String? = null,
) {
    // A new next milestone (the next day's "in 11 days") starts afresh: its line counts are kept.
    val policy = remember(size, outline, nextText) { TileMeasurePolicy(size, outline) }
    Layout(
        contents = listOf(illustration ?: {}, title, number ?: {}, unit ?: {}, next ?: {}),
        modifier = modifier,
        measurePolicy = policy,
    )
}

/**
 * Draws a number as big as its room allows, in one pass: measured once at its full size and, when
 * that's wider than the room, scaled down to fit as it's placed (the planner keeps the room wide
 * enough for the smallest it should be). Its size is reported scaled, so the tile and the growing
 * card see the size it's drawn at from the first frame.
 */
internal fun Modifier.fitWidth(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val scale = if (!constraints.hasBoundedWidth || placeable.width <= constraints.maxWidth) {
        1f
    } else {
        constraints.maxWidth.toFloat() / placeable.width
    }
    val width = min(ceil(placeable.width * scale).toInt(), placeable.width).coerceIn(constraints.minWidth, constraints.maxWidth)
    val height = ceil(placeable.height * scale).toInt().coerceIn(constraints.minHeight, constraints.maxHeight)
    val lines = buildMap<AlignmentLine, Int> {
        placeable[FirstBaseline].takeIf { it != AlignmentLine.Unspecified }?.let { put(FirstBaseline, (it * scale).roundToInt()) }
        placeable[LastBaseline].takeIf { it != AlignmentLine.Unspecified }?.let { put(LastBaseline, (it * scale).roundToInt()) }
    }
    layout(width, height, lines) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

private class TileMeasurePolicy(private val size: TileSize, private val outline: TileOutline) : MultiContentMeasurePolicy {

    private val art = TileGeometry.art(size)
    private val minHeight = TileGeometry.minHeight(size)

    /**
     * The tile's own layouts from the last times its row asked for its height, so the measure that
     * follows reuses one rather than planning again (and at exactly the height it planned for). Two,
     * as a row of two may ask at one width and then measure its first tile a pixel narrower.
     */
    private val arranged = ArrayDeque<Arranged>(2)

    private class Arranged(val width: Int, val words: List<Float>, val plan: TilePlan, val height: Int)

    /** How many lines the next milestone takes at a width (whole px), for its current text. */
    private val lineCounts = HashMap<Int, Int>()
    private var lineCountsFor = Float.NaN

    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val width = constraints.maxWidth
        val widthDp = width / density
        val words = words(measurables)
        val own = arrange(width, words)
        // Its own height, unless the row sets another: then laid out at exactly that height.
        val plan = when {
            !constraints.hasFixedHeight || constraints.maxHeight == own.height -> own.plan
            else -> TilePlanner.fit(widthDp, constraints.maxHeight / density, words, outline)
        }
        val height = (if (constraints.hasFixedHeight) constraints.maxHeight else own.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        val heightDp = height / density
        val pad = px(TileGeometry.PADDING_H)

        val title = measurables[TITLE].firstOrNull()?.measure(Constraints(maxWidth = px(plan.title.width)))
        val count = plan.count
        val number = count?.let { block ->
            val natural = ceil((words.count?.numberWidth ?: 0f) * density).toInt()
            measurables[NUMBER].firstOrNull()?.measure(Constraints(maxWidth = if (plan.unitBelow) px(block.width) else min(natural, px(block.width))))
        }
        val unitX = if (number != null && count != null && !plan.unitBelow) pad + number.width + px(TileGeometry.UNIT_GAP) else pad
        val unit = count?.let { block -> measurables[UNIT].firstOrNull()?.measure(Constraints(maxWidth = max(0, pad + px(block.width) - unitX))) }
        val next = plan.next?.let { block -> measurables[NEXT].firstOrNull()?.measure(Constraints(maxWidth = px(block.width))) }

        // Where everything goes, top-down, from the plan's tops and the measured sizes.
        val titleTop = px(plan.title.top)
        val countTop = count?.let { px(it.top) } ?: 0
        val unitY = if (number != null && unit != null && !plan.unitBelow) {
            val nb = number[FirstBaseline]
            val ub = unit[FirstBaseline]
            if (nb != AlignmentLine.Unspecified && ub != AlignmentLine.Unspecified) countTop + nb - ub else countTop
        } else {
            countTop + (number?.height ?: 0)
        }
        val nextTop = plan.next?.let { px(it.top) } ?: 0

        // What was actually laid out: each block's top, bottom and right edge, in px.
        val blocks = buildList {
            title?.let { add(intArrayOf(titleTop, titleTop + it.height, pad + it.width)) }
            if (number != null || unit != null) {
                val top = min(countTop, unit?.let { unitY } ?: countTop)
                val bottom = max(number?.let { countTop + it.height } ?: 0, unit?.let { unitY + it.height } ?: 0)
                val right = max(number?.let { pad + it.width } ?: 0, unit?.let { unitX + it.width } ?: 0)
                add(intArrayOf(top, bottom, right))
            }
            next?.let { add(intArrayOf(nextTop, nextTop + it.height, pad + it.width)) }
        }
        // The plan keeps the words clear of the ink; if measuring in whole pixels moved anything
        // closer, the illustration steps down until it is clear of what was actually laid out.
        var scale = plan.artScale
        while (scale > 0f && blocks.any { (top, bottom, right) -> !clear(top / density, bottom / density, right / density, widthDp, heightDp, scale) }) {
            scale = max(0f, ((scale * 20).roundToInt() - 1) / 20f)
        }

        val artSize = (art.size * scale * density).roundToInt()
        val picture = if (scale > 0f && artSize > 0) measurables[ART].firstOrNull()?.measure(Constraints.fixed(artSize, artSize)) else null

        // Placed as drawn, without mirroring: the outlines are measured from the right edge.
        return layout(width, height) {
            // From one rounded corner each way, as the outlines measure it.
            picture?.place(
                width - ((art.size - art.bleedRight) * scale * density).roundToInt(),
                height - ((art.size - art.bleedBottom) * scale * density).roundToInt(),
            )
            title?.place(pad, titleTop)
            number?.place(pad, countTop)
            unit?.place(unitX, unitY)
            next?.place(pad, nextTop)
        }
    }

    /** Whether the ink at [scale] stays [TilePlanner.GAP] clear of words from [top] to [bottom] reaching [right] (dp from the left). */
    private fun clear(top: Float, bottom: Float, right: Float, tileWidth: Float, tileHeight: Float, scale: Float): Boolean {
        val reach = outline.reach(tileHeight - bottom - TilePlanner.GAP, tileHeight - top + TilePlanner.GAP, scale)
        return reach <= 0f || right + reach + TilePlanner.GAP <= tileWidth
    }

    /** The tile's own layout at [width], reused while the width and the words stay the same. */
    private fun Density.arrange(width: Int, words: TileWords): Arranged {
        // The next milestone's text is known by its single-line width (lineCountsFor).
        val key = words.key() + listOf(lineCountsFor, density, fontScale)
        arranged.firstOrNull { it.width == width && it.words == key }?.let { return it }
        val plan = TilePlanner.arrange(width / density, minHeight, words, outline)
        // Rounded up, so the tile is never shorter than the height the plan was made for.
        return Arranged(width, key, plan, ceil(plan.height * density).toInt()).also {
            if (arranged.size == 2) arranged.removeFirst()
            arranged.addLast(it)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int =
        arrange(width, words(measurables)).height

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int =
        minIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<List<IntrinsicMeasurable>>, height: Int): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<List<IntrinsicMeasurable>>, height: Int): Int = 0

    /** What the words need, from their intrinsic sizes. */
    private fun Density.words(measurables: List<List<IntrinsicMeasurable>>): TileWords {
        val title = measurables[TITLE].firstOrNull()
        val number = measurables[NUMBER].firstOrNull()
        val unit = measurables[UNIT].firstOrNull()
        val next = measurables[NEXT].firstOrNull()
        val lineHeight = TileGeometry.SMALL_LINE.sp.toPx()
        val nextWidth = (next?.maxIntrinsicWidth(Constraints.Infinity) ?: -1).toFloat()
        if (nextWidth != lineCountsFor) {
            lineCounts.clear()
            lineCountsFor = nextWidth
        }
        val single = fontScale >= TileGeometry.ONE_COLUMN
        return TileWords(
            titleRow = (title?.minIntrinsicHeight(Constraints.Infinity) ?: 0) / density,
            titleWidth = (title?.maxIntrinsicWidth(Constraints.Infinity) ?: 0) / density,
            count = number?.let {
                TileWords.Count(
                    numberWidth = it.maxIntrinsicWidth(Constraints.Infinity) / density,
                    numberHeight = it.minIntrinsicHeight(Constraints.Infinity) / density,
                    unitWidth = (unit?.maxIntrinsicWidth(Constraints.Infinity) ?: 0) / density,
                    unitHeight = (unit?.minIntrinsicHeight(Constraints.Infinity) ?: 0) / density,
                    // Through sp, as text sizes scale (not in proportion on newer Android).
                    minScale = TileGeometry.MIN_COUNT.sp.toPx() / TileGeometry.countSize(size, single).sp.toPx(),
                )
            },
            nextLine = lineHeight / density,
            nextLines = next?.let { text ->
                { widthDp: Float ->
                    val w = px(widthDp)
                    if (w >= nextWidth) 1 else lineCounts.getOrPut(w) {
                        // Fewer lines never come with less width: between two widths known to take
                        // the same number of lines, so does this one, without laying it out again.
                        val narrower = lineCounts.entries.filter { it.key < w }.maxByOrNull { it.key }
                        val wider = lineCounts.entries.filter { it.key > w }.minByOrNull { it.key }
                        if (narrower != null && wider != null && narrower.value == wider.value) {
                            narrower.value
                        } else {
                            max(1, (text.minIntrinsicHeight(w) / lineHeight).roundToInt())
                        }
                    }
                }
            },
            // Ems of the small text as it is shown (sizes don't scale in proportion on newer Android).
            wrapFloor = TilePlanner.FLOOR_EMS * TileGeometry.SMALL_SIZE.sp.toPx() / density,
        )
    }

    /** Whole pixels for a width or position in dp, never more than the dp allow. */
    private fun Density.px(dp: Float): Int = max(0, (dp * density).toInt())

    private companion object {
        const val ART = 0
        const val TITLE = 1
        const val NUMBER = 2
        const val UNIT = 3
        const val NEXT = 4
    }
}

/** What identifies the words for reusing a layout: everything measured about them. */
private fun TileWords.key(): List<Float> = listOf(
    titleRow, titleWidth, nextLine, wrapFloor,
    count?.numberWidth ?: -1f, count?.numberHeight ?: -1f, count?.unitWidth ?: -1f, count?.unitHeight ?: -1f,
)
