/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The tile layout rules (bug #1), on made-up outlines whose answers can be worked out by hand. */
class TilePlannerTest {

    /** A tall tile on a 390 dp phone: 170 dp wide, at least 178 dp tall. */
    private val width = 170f
    private val minHeight = 178f

    /** An outline reaching [reach] dp in from the right, from the bottom edge up to [up] dp. */
    private fun block(reach: Int, up: Int) = TileOutline(IntArray(up / 2) { reach })

    private fun words(
        numberWidth: Float = 80f,
        unitWidth: Float = 26f,
        next: Float? = 120f,
        count: Boolean = true,
        titleWidth: Float = 100f,
    ) = TileWords(
        titleRow = 18f,
        titleWidth = titleWidth,
        count = if (count) TileWords.Count(numberWidth, numberHeight = 38f, unitWidth = unitWidth, unitHeight = 16f, minScale = 18f / 38f) else null,
        nextLine = 16f,
        nextLines = next?.let { natural -> { w: Float -> ceil(natural / w).toInt() } },
        wrapFloor = 96f,
    )

    @Test
    fun withRoomEverywhereTheTileKeepsItsHeightAndTheIllustrationItsSize() {
        val plan = TilePlanner.arrange(width, minHeight, words(), block(reach = 40, up = 60))
        assertEquals(minHeight, plan.height)
        assertEquals(1f, plan.artScale)
        assertFalse(plan.unitBelow)
        // Stacked from the top: title, the count 6 dp under it, the next milestone 10 dp under that.
        assertEquals(13f, plan.title.top)
        val count = assertNotNull(plan.count)
        assertEquals(13f + 18f + 6f, count.top)
        assertEquals(count.top + 38f + 10f, assertNotNull(plan.next).top)
    }

    @Test
    fun wordsBesideTheDrawingStopShortOfItsInk() {
        // The drawing reaches 60 dp in, all the way up: every block stops 4 dp short of it.
        val plan = TilePlanner.arrange(width, minHeight, words(numberWidth = 30f, next = 40f, titleWidth = 50f), block(reach = 60, up = 400))
        assertEquals(1f, plan.artScale)
        assertEquals(minHeight, plan.height)
        for (block in listOfNotNull(plan.title, plan.count, plan.next)) assertEquals(170f - 14f - 64f, block.width)
    }

    @Test
    fun theUnitGoesUnderTheNumberWhenBothDontFitBeside() {
        // 142 dp of room: an 120 dp number and a 26 dp unit (and 6 dp between) don't fit side by side.
        val plan = TilePlanner.arrange(width, minHeight, words(numberWidth = 120f, next = null), TileOutline.None)
        assertTrue(plan.unitBelow)
        assertEquals(1f, plan.countScale)
        assertEquals(38f + 16f, plan.count!!.height)
    }

    @Test
    fun aNumberTooWideForItsRoomShrinksInOnePass() {
        val plan = TilePlanner.arrange(width, minHeight, words(numberWidth = 284f, next = null), TileOutline.None)
        assertTrue(plan.unitBelow)
        assertEquals(0.5f, plan.countScale)
    }

    @Test
    fun aNumberTooWideEvenAtItsSmallestKeepsWholeAcrossTheTile() {
        // 600 dp at full size needs 0.24 of it to fit 142 dp: below its 18 sp floor, but whole, and
        // the plan says the size it's drawn at.
        val plan = TilePlanner.arrange(width, minHeight, words(numberWidth = 600f, next = null), TileOutline.None)
        assertEquals(142f / 600f, plan.countScale)
        assertEquals(38f * 142f / 600f + 16f, plan.count!!.height)
    }

    @Test
    fun theTileGrowsRatherThanWrapNarrowerThanTheFloor() {
        // A drawing 60 dp tall reaching 90 dp in: beside it, the next milestone would get 52 dp.
        val outline = block(reach = 90, up = 60)
        val plan = TilePlanner.arrange(width, minHeight, words(next = 200f), outline)
        assertEquals(1f, plan.artScale, "The drawing keeps its size")
        val next = assertNotNull(plan.next)
        val lines = ceil(200f / next.width).toInt()
        assertTrue(lines == 1 || next.width >= 96f, "A wrapped line is at least 8 ems wide, was ${next.width}")
        assertTrue(plan.height > minHeight, "The tile grew")
        // And the words end above the drawing, or beside it with room.
        assertTrue(next.top + next.height <= plan.height - 13f)
    }

    @Test
    fun theDrawingShrinksOnlyWhenTheTileCantGrowEnough() {
        // Ink across the whole width, all the way up: no height can make room, so the drawing shrinks.
        val plan = TilePlanner.arrange(width, minHeight, words(), block(reach = 170, up = 600))
        assertTrue(plan.artScale < 1f)
    }

    @Test
    fun aTallerRowKeepsTheWordsWhereTheyWereAndTheDrawingClear() {
        val outline = block(reach = 90, up = 60)
        val own = TilePlanner.arrange(width, minHeight, words(), outline)
        val inRow = TilePlanner.fit(width, own.height + 40f, words(), outline)
        assertEquals(own.title.top, inRow.title.top)
        assertEquals(1f, inRow.artScale)
    }

    @Test
    fun aMomentWithNoYearHasATitleAndADateLine() {
        val plan = TilePlanner.arrange(width, minHeight, words(count = false, next = 90f), block(reach = 40, up = 60))
        assertNull(plan.count)
        assertEquals(13f + 18f + 10f, plan.next!!.top)
    }

    @Test
    fun anOutlineReachesByItsBandsAndScalesAboutTheCorner() {
        val outline = TileOutline.parse("10,20,30")
        assertEquals(20f, outline.reach(2f, 3f, 1f))
        assertEquals(30f, outline.reach(0f, 100f, 1f))
        assertEquals(0f, outline.reach(-10f, -1f, 1f))
        // At half size, the band 4–6 dp up at full size is 2–3 dp up, and reaches half as far.
        assertEquals(15f, outline.reach(2.5f, 2.9f, 0.5f))
        assertEquals(0f, TileOutline.None.reach(0f, 100f, 1f))
    }
}
