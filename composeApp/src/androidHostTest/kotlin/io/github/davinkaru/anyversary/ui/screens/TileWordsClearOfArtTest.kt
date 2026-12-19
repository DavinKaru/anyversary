/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.home.TileSize
import java.io.File
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Illustrations never sit under a tile's words (bug #1).
 *
 * Every illustration's drawn area is read from the converted drawings ([DrawnAreas]: every shape it
 * paints, and on today's tile every pose of its motion) and placed in every size of tile as the app
 * places it. [TilePlanner] then lays out words of every shape around it: short and long titles,
 * counts of no digits (a moment with no year) and of 1 to 6 digits, next milestones of one or many
 * lines, at text sizes from Android's smallest to iOS's largest, in two columns and one, on phones
 * from 320 to 430 dp wide, at the tile's own height and in a taller row. No block of words may come
 * within [MARGIN] of the ink. The check uses the drawn area itself, finely, not the rounded
 * [TileOutlines] table the planner reads, so it also proves the table errs on the side of more ink.
 *
 * The table itself is generated here: [theOutlineTableIsUpToDate] fails when an illustration or a
 * tile's measurements change, and writes the fresh table to `composeApp/build/TileOutlines.kt`, to
 * review and copy over the one in the source.
 */
class TileWordsClearOfArtTest {

    private val data = File("build/generated/illustrations/illustrations.txt").readText()
    private val still = DrawnAreas.read(data, moving = false)

    /** Only today's tile moves (Gentle motion); the others are still. */
    private val moving = DrawnAreas.read(data, moving = true)

    private fun area(id: String, size: TileSize) = (if (size == TileSize.LARGE) moving else still).getValue(id)

    @Test
    fun theOutlineTableIsUpToDate() {
        val fresh = source(still.keys.sorted().associateWith { id -> TileSize.entries.map { size -> Ink.of(area(id, size), size).bands() } })
        if (fresh != File(TABLE).readText()) {
            File("build/TileOutlines.kt").writeText(fresh)
            fail("$TABLE is out of date with the illustrations or the tile's measurements. The fresh table is in composeApp/build/TileOutlines.kt: review it and copy it over.")
        }
    }

    @Test
    fun noIllustrationComesNearAnyWordsOnAnyTile() {
        val problems = ArrayList<String>()
        var plans = 0
        for (id in still.keys.sorted()) {
            for (size in TileSize.entries) {
                val ink = Ink.of(area(id, size), size)
                val outline = TileOutlines.of(id, size)
                for (layout in layouts(size)) {
                    for (words in words(size, layout.fontScale)) {
                        val own = TilePlanner.arrange(layout.width, TileGeometry.minHeight(size), words.words, outline)
                        // In a row, a taller neighbour sets the height; and the tile's own height rounded up to whole pixels.
                        val inRow = TilePlanner.fit(layout.width, own.height + 37f, words.words, outline)
                        val rounded = TilePlanner.fit(layout.width, own.height + 0.4f, words.words, outline)
                        for (plan in listOf(own, inRow, rounded)) {
                            plans++
                            ink.clash(plan, layout.width)?.let {
                                if (problems.size < 40) problems += "$id, ${size.name} tile, ${layout.width} dp wide, text ×${layout.fontScale}, ${words.name}: $it"
                            }
                        }
                    }
                }
            }
        }
        if (problems.isNotEmpty()) fail("Illustrations near a tile's words (first 40):\n" + problems.joinToString("\n") { "  - $it" })
        assertTrue(plans > 100_000, "Too few layouts checked: $plans")
    }

    /** The check sees the bug: development's tall tile put the count full width across the medal. */
    @Test
    fun theCheckSeesTheMedalOverTheMarathonsCount() {
        val ink = Ink.of(area("medal", TileSize.TALL), TileSize.TALL)
        // Development's tall tile on a 390 dp phone: 178 dp tall, the count (38 sp) in the middle,
        // running the tile's full width.
        val count = TileBlock(top = 63f, height = 38f, width = 142f)
        val development = TilePlan(178f, 1f, TileBlock(13f, 18f, 142f), count, unitBelow = false, countScale = 1f, next = null)
        assertTrue(ink.clash(development, 170f) != null, "The medal should reach development's count")
    }

    private class Layout(val width: Float, val fontScale: Float)

    /** Phones 320, 360, 390 and 430 dp wide, two columns below [TileGeometry.ONE_COLUMN] and one from it. */
    private fun layouts(size: TileSize): List<Layout> = buildList {
        val phones = listOf(320f, 360f, 390f, 430f)
        for (fontScale in listOf(0.85f, 1f, 1.15f, 1.3f, 1.45f)) {
            for (phone in phones) add(Layout(if (size.fullWidth) phone - 40f else (phone - 50f) / 2, fontScale))
        }
        for (fontScale in listOf(1.5f, 2f, 2.5f, 3.1f, 3.5f)) {
            for (phone in phones) add(Layout(phone - 40f, fontScale))
        }
    }

    private class Words(val name: String, val words: TileWords)

    /**
     * Words of every shape a tile shows. Widths come from the fonts' average advances; their exact
     * values only steer the planner's choices, since every block of words is drawn inside its width.
     */
    private fun words(size: TileSize, fontScale: Float): List<Words> = buildList {
        val single = fontScale >= TileGeometry.ONE_COLUMN
        val countSize = TileGeometry.countSize(size, single) * fontScale
        val small = TileGeometry.SMALL_SIZE * fontScale
        val badge = size == TileSize.LARGE || size == TileSize.WIDE
        val titleRow = max(TileGeometry.TITLE_LINE, if (badge) TileGeometry.BADGE_LINE else 0f) * fontScale
        val titles = listOf("short title" to 70f, "long title" to 900f).map { (n, w) -> n to w * fontScale + if (badge) 80f * fontScale else 0f }
        val counts = listOf<Pair<String, Int?>>("no year" to null, "1 digit" to 1, "4 digits" to 4, "6 digits" to 6)
        val nexts = if (TileGeometry.showsNext(size, single)) listOf("short next" to 9, "long next" to 28) else listOf("no next" to 0)
        for ((titleName, titleWidth) in titles) {
            for ((countName, digits) in counts) {
                for ((nextName, chars) in nexts) {
                    val count = digits?.let {
                        val commas = (it - 1) / 3
                        TileWords.Count(
                            numberWidth = (it * 0.67f + commas * 0.34f) * countSize,
                            numberHeight = countSize,
                            unitWidth = 2.3f * small,
                            unitHeight = TileGeometry.SMALL_LINE * fontScale,
                            minScale = TileGeometry.MIN_COUNT / TileGeometry.countSize(size, single),
                        )
                    }
                    val natural = chars * 0.55f * small
                    val lines: ((Float) -> Int)? = if (chars == 0) null else { w -> max(1, ceil(natural / max(1f, w) * 1.15f).toInt()) }
                    add(Words("$titleName, $countName, $nextName", TileWords(titleRow, titleWidth, count, TileGeometry.SMALL_LINE * fontScale, lines, TilePlanner.FLOOR_EMS * small)))
                }
            }
            // A remembrance in its first year (#29): "since 30 September 2026" in the count's place,
            // the longest date there is, with no unit and no next milestone.
            if (size == TileSize.WIDE) {
                val since = 5 * 0.55f * small + TileGeometry.UNIT_GAP * fontScale
                val date = (6 * 0.67f + 9 * 0.55f + 2 * 0.25f) * countSize
                val count = TileWords.Count(
                    numberWidth = since + date,
                    numberHeight = countSize,
                    unitWidth = 0f,
                    unitHeight = 0f,
                    minScale = TileGeometry.MIN_COUNT / TileGeometry.countSize(size, single),
                )
                add(Words("$titleName, first-year date", TileWords(titleRow, titleWidth, count, TileGeometry.SMALL_LINE * fontScale, null, TilePlanner.FLOOR_EMS * small)))
            }
        }
    }

    /**
     * An illustration's drawn area in one size of tile, measured from the tile's bottom-right corner
     * at full size: for each [ROW]-dp row up from the bottom edge, how far in from the right edge the
     * ink reaches (unrounded). Scaling the drawing about that corner scales both.
     */
    private class Ink(private val rows: FloatArray) {

        /** What a plan's words would sit under or near, or null when they're all clear. */
        fun clash(plan: TilePlan, width: Float): String? {
            val blocks = listOfNotNull("title" to plan.title, plan.count?.let { "count" to it }, plan.next?.let { "next milestone" to it })
            for ((name, block) in blocks) {
                val reach = reach(plan.height - block.top - block.height - MARGIN, plan.height - block.top + MARGIN, plan.artScale)
                val right = width - TileGeometry.PADDING_H - block.width
                if (reach > 0f && reach + MARGIN > right) {
                    return "the $name (${block.top}–${block.top + block.height} dp down, ${block.width} dp wide) is within ${MARGIN} dp of ink reaching ${"%.1f".format(reach)} dp in, at ${(plan.artScale * 100).toInt()}%"
                }
            }
            return null
        }

        private fun reach(low: Float, high: Float, scale: Float): Float {
            if (scale <= 0f || high < 0f) return 0f
            var most = 0f
            for (i in floor(max(0f, low) / scale / ROW).toInt()..min(floor(high / scale / ROW).toInt(), rows.lastIndex)) most = max(most, rows[i])
            return most * scale
        }

        /** The table's form: per [TileOutline.STEP]-dp band, the reach in whole dp, rounded up. */
        fun bands(): String {
            val per = (TileOutline.STEP / ROW).toInt()
            val count = (rows.size + per - 1) / per
            return (0 until count).joinToString(",") { band ->
                val reach = (band * per until min(rows.size, band * per + per)).maxOf { rows[it] }
                ceil(reach - 1e-4f).toInt().toString()
            }
        }

        companion object {
            fun of(area: DrawnArea, size: TileSize): Ink {
                val art = TileGeometry.art(size)
                val fit = min(art.size / area.width, art.size / area.height)
                val dx = (art.size - area.width * fit) / 2
                val dy = (art.size - area.height * fit) / 2
                val c = art.size / 2
                val angle = Math.toRadians(TileGeometry.TILT.toDouble())
                val cos = cos(angle).toFloat()
                val sin = sin(angle).toFloat()
                val rows = FloatArray(MOST_ROWS)
                var top = -1
                for (disc in area.discs) {
                    // As the renderer draws it: fitted and centred in its box, then the box tilted about its centre.
                    val px = dx + disc.x * fit - c
                    val py = dy + disc.y * fit - c
                    val rx = c + px * cos - py * sin
                    val ry = c + px * sin + py * cos
                    val u = art.size - art.bleedRight - rx
                    val v = art.size - art.bleedBottom - ry
                    val r = disc.r * fit
                    // Ink past the right or bottom edge is cut off by the tile.
                    if (u + r < 0f || v + r < 0f) continue
                    for (i in max(0, floor((v - r) / ROW).toInt())..floor((v + r) / ROW).toInt()) {
                        rows[i] = max(rows[i], u + r)
                        top = max(top, i)
                    }
                }
                return Ink(rows.copyOf(top + 1))
            }
        }
    }

    private fun source(table: Map<String, List<String>>): String = buildString {
        append(File(TABLE).readText().substringBefore("    private val table: Map<String, String> = mapOf(\n"))
        append("    private val table: Map<String, String> = mapOf(\n")
        for ((id, bands) in table) append("        \"$id\" to \"${bands.joinToString(";")}\",\n")
        append("    )\n}\n")
    }

    private companion object {
        /** No block of words comes this close to the ink (the planner keeps [TilePlanner.GAP]). */
        const val MARGIN = 2f

        /** The drawn area's rows, finer than the table's bands. */
        const val ROW = 0.5f
        const val MOST_ROWS = 1000

        const val TABLE = "src/commonMain/kotlin/io/github/davinkaru/anyversary/ui/screens/TileOutlines.kt"
    }
}
