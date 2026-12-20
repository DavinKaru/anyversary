/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The card placement as the renderer reads it. The build itself checks every illustration's
 * placement on the card (buildSrc's CardCheck: the must-show area and moving parts whole, nothing on
 * the text's side, a placement for every illustration); these tests cover the renderer's side.
 */
class CardPlacementTest {

    @Test
    fun readsTheArtBoxAndEachPlacement() {
        val set = IllustrationDataReader.read(
            """
            v 2
            b 128 160 32
            i dog 160 160
            q 39.8,38,139.1,146 0,1,-1,0,10,20
            g - - -
            e
            i cat 160 160
            g - - -
            e
            """.trimIndent(),
        )
        val box = assertNotNull(set.cardBox)
        assertEquals(128f, box.width)
        assertEquals(160f, box.height)
        assertEquals(32f, box.corner)

        val dog = assertNotNull(set.drawings["dog"]?.card)
        assertEquals(Rect(39.8f, 38f, 139.1f, 146f), dog.keep)
        // a,b,c,d,e,f as in SVG: x' = a·x + c·y + e, y' = b·x + d·y + f (here a quarter turn).
        assertEquals(Offset(10f, 21f), dog.matrix.map(Offset(1f, 0f)))
        assertEquals(Offset(9f, 20f), dog.matrix.map(Offset(0f, 1f)))
        assertNull(set.drawings["cat"]?.card)
    }

    /**
     * The card draws an illustration fitted in its placement's square, turned and mirrored about
     * the square's centre (so it can travel from a tile as a square); that must land every point
     * where the placement's matrix puts it.
     */
    @Test
    fun theSquareLandsEachPointWhereTheMatrixDoes() {
        for (mirrored in listOf(false, true)) {
            for (degrees in listOf(-8f, 0f, 20f)) {
                val width = 160f
                val height = 120f
                val scale = 0.8f
                val turn = degrees * PI.toFloat() / 180f
                val sign = if (mirrored) -1f else 1f
                // T(70, 100) · R(turn) · S(±scale, scale) · T(−width/2, −height/2), as the build writes it.
                val a = sign * scale * cos(turn)
                val b = sign * scale * sin(turn)
                val c = -scale * sin(turn)
                val d = scale * cos(turn)
                val e = 70f - a * width / 2 - c * height / 2
                val f = 100f - b * width / 2 - d * height / 2
                val set = IllustrationDataReader.read("v 2\nb 142 230 32\ni dog $width $height\nq 0,0,10,10 $a,$b,$c,$d,$e,$f\ng - - -\ne\n")
                val placement = assertNotNull(set.drawings["dog"]?.card)
                val square = placement.square
                assertEquals(degrees, square.rotation, 0.01f)
                assertEquals(mirrored, square.mirrored)
                for (point in listOf(Offset(0f, 0f), Offset(width, 0f), Offset(37f, 91f), Offset(width, height))) {
                    val fit = square.side / maxOf(width, height)
                    val centre = Offset(square.left + square.side / 2, square.top + square.side / 2)
                    var v = Offset((point.x - width / 2) * fit, (point.y - height / 2) * fit)
                    if (square.mirrored) v = Offset(-v.x, v.y)
                    val r = square.rotation * PI.toFloat() / 180f
                    val drawn = centre + Offset(v.x * cos(r) - v.y * sin(r), v.x * sin(r) + v.y * cos(r))
                    val expected = placement.matrix.map(point)
                    assertEquals(expected.x, drawn.x, 0.01f, "x of $point at $degrees°, mirrored $mirrored")
                    assertEquals(expected.y, drawn.y, 0.01f, "y of $point at $degrees°, mirrored $mirrored")
                }
            }
        }
    }

    @Test
    fun refusesDataFromBeforeCardPlacements() {
        assertFailsWith<IllegalStateException> { IllustrationDataReader.read("v 1\ni dog 160 160\n") }
    }

    /**
     * The converter checks moving parts against how far each primitive carries them (buildSrc's
     * CardMotion): over the whole cycle for keeping clear of the text, and while the part shows
     * (opacity 0.5 or more) for what must show, Gentle's easing in and out (a blend toward rest)
     * included. If a primitive's keyframes change, its ranges there must change too, or a moving
     * part could leave the card unchecked.
     */
    @Test
    fun theBuildsMotionRangesCoverEveryPrimitive() {
        for (primitive in Primitive.entries) {
            val motion = Motion(primitive, delay = 0f, duration = 0f, reverse = false, pivotX = 0f, pivotY = 0f)
            for (step in 0..400) for (blend in 1..20) {
                val pose = motion.pose(primitive.seconds * step / 400f).towardsRest(blend / 20f, primitive.stillAlpha)
                val showing = primitive.alpha == null || pose.alpha >= 0.5f
                val ranges = if (showing) listOf("full" to FULL.getValue(primitive), "showing" to SHOWING.getValue(primitive)) else listOf("full" to FULL.getValue(primitive))
                for ((which, range) in ranges) {
                    val where = "$primitive at step $step, blend $blend ($which)"
                    assertTrue(pose.translateX in range.tx.widen(), "$where: x ${pose.translateX} outside ${range.tx}")
                    assertTrue(pose.translateY in range.ty.widen(), "$where: y ${pose.translateY} outside ${range.ty}")
                    assertTrue(pose.rotate in range.rotate.widen(), "$where: turn ${pose.rotate} outside ${range.rotate}")
                    assertTrue(pose.scaleX in range.scaleX.widen(), "$where: scale x ${pose.scaleX} outside ${range.scaleX}")
                    assertTrue(pose.scaleY in range.scaleY.widen(), "$where: scale y ${pose.scaleY} outside ${range.scaleY}")
                }
            }
        }
    }

    private class Range(
        val tx: ClosedFloatingPointRange<Float> = 0f..0f,
        val ty: ClosedFloatingPointRange<Float> = 0f..0f,
        val rotate: ClosedFloatingPointRange<Float> = 0f..0f,
        val scaleX: ClosedFloatingPointRange<Float> = 1f..1f,
        val scaleY: ClosedFloatingPointRange<Float> = scaleX,
    )

    private fun ClosedFloatingPointRange<Float>.widen() = (start - 0.01f)..(endInclusive + 0.01f)

    /** A copy of buildSrc's CardMotion ranges while a part shows (the build can't share code with the app). */
    private val SHOWING = mapOf(
        Primitive.FLICK to Range(rotate = -2f..2f, scaleX = 0.95f..1f, scaleY = 1f..1.05f),
        Primitive.GLOW to Range(),
        Primitive.BOB to Range(ty = -5f..0f),
        Primitive.RUN to Range(ty = -6f..0f, rotate = -3f..2f),
        Primitive.DASH to Range(tx = -11f..5f),
        Primitive.SWAY to Range(rotate = -4f..4f),
        Primitive.RISE to Range(ty = -21f..0f, scaleX = 0.85f..1.05f),
        Primitive.FLOAT to Range(tx = 0f..2f, ty = -6f..0f, rotate = 0f..25f),
        Primitive.TWINKLE to Range(scaleX = 0.7f..1.05f),
        Primitive.SWING to Range(rotate = -7f..7f),
        Primitive.PRESS to Range(ty = 0f..4f),
        Primitive.LIFT to Range(ty = -8f..5f, rotate = -3f..2f),
        Primitive.CLINKL to Range(rotate = -12f..0f),
        Primitive.CLINKR to Range(rotate = 0f..12f),
        Primitive.GLIDE to Range(tx = -10f..9f, ty = -7f..7f, rotate = -5f..4f),
        Primitive.STEP to Range(),
        Primitive.POP to Range(scaleX = 0.6f..1f),
        Primitive.WIGGLE to Range(rotate = -3f..3f),
        Primitive.LIGHTPULSE to Range(),
        Primitive.STREAK to Range(tx = -40f..34f),
        Primitive.SPIN to Range(rotate = 0f..360f),
        Primitive.BEAT to Range(scaleX = 0.98f..1.08f),
        Primitive.WAG to Range(rotate = -4f..4f),
    )

    /** A copy of buildSrc's CardMotion ranges over the whole cycle: only fading primitives go further. */
    private val FULL = SHOWING + mapOf(
        Primitive.DASH to Range(tx = -22f..10f),
        Primitive.RISE to Range(ty = -30f..0f, scaleX = 0.8f..1.1f),
        Primitive.STREAK to Range(tx = -80f..50f),
    )
}
