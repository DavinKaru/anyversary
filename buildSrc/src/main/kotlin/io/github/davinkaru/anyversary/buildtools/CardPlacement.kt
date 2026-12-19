/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.build

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

/**
 * The moment card's art box (`cardArt` in art/motifs.json), in dp: a [width] × [height] area in the
 * card's top-right corner, beside the text and above everything that follows it. The card clips
 * the box at its own top and right edges, and rounds its top-right corner with [corner].
 */
internal class CardBox(val width: Double, val height: Double, val corner: Double)

/**
 * One illustration's placement on the moment card (`card` in art/motifs.json):
 *
 * - [keep]: the must-show area, in drawing units (eyes, faces, wheels: what must never be cut).
 *   Moving parts are always must-show; they need not be listed here.
 * - [size]: the drawing's longer side as a fraction of the box's height.
 * - [x], [y]: where the drawing's centre sits, as fractions of the box's width and height.
 * - [rotate]: degrees, clockwise (negative tilts a right-facing shoe or car nose up).
 * - [mirror]: flipped left to right before rotating (a wreath that faces into the card).
 */
internal class CardPlacement(val keep: Box, val size: Double, val x: Double, val y: Double, val rotate: Double, val mirror: Boolean) {
    /** Drawing units → box dp: scale (and mirror) about the drawing's centre, rotate, then move. */
    fun matrix(drawingWidth: Double, drawingHeight: Double, box: CardBox): Affine {
        val k = size * box.height / max(drawingWidth, drawingHeight)
        return Affine.translate(x * box.width, y * box.height) *
            Affine.rotate(rotate) *
            Affine.scale(if (mirror) -k else k, k) *
            Affine.translate(-drawingWidth / 2, -drawingHeight / 2)
    }
}

/**
 * A point on a drawn outline, in drawing units, with its stroke's half width ([radius]).
 * [mustShow] marks points of moving parts while they show (see [CardMotion]); every point, those
 * included, counts for keeping clear of the text.
 */
internal class DrawnPoint(val x: Double, val y: Double, val radius: Double, val mustShow: Boolean)

/**
 * Checks a placement on the card, so the build fails rather than an illustration losing its life:
 *
 * 1. Nothing is drawn on the text's side: no part of the drawing, through all of any motion (even
 *    where it fades out), reaches past the box's left or bottom edge (the text runs to the left of
 *    the box, and the card goes on below it). Only the card's own top and right edges may cut it.
 * 2. The must-show area and every moving part, through its motion while it shows, show whole:
 *    inside the box and inside the card's rounded corner.
 *
 * The box doesn't change with the phone's width or the text size (the text wraps beside it, and
 * the card grows below it), so one check holds for every phone and text size.
 */
internal object CardCheck {
    /** How far (dp) a point may stray before it counts: less than a pixel's anti-aliasing. */
    private const val TOLERANCE = 0.5

    fun problems(id: String, points: List<DrawnPoint>, placement: CardPlacement, width: Double, height: Double, box: CardBox): List<String> {
        val problems = mutableListOf<String>()
        if (placement.size <= 0) problems += "$id: card \"size\" must be more than 0"
        val keep = placement.keep
        if (keep.minX < 0 || keep.minY < 0 || keep.maxX > width || keep.maxY > height || keep.width <= 0 || keep.height <= 0) {
            problems += "$id: card \"keep\" must be a box inside the drawing (0 0 ${n(width)} ${n(height)}), as [left, top, right, bottom]"
        }
        if (problems.isNotEmpty()) return problems
        val m = placement.matrix(width, height, box)
        val k = m.scaleFactor()

        // 1. The text's side.
        var left = 0.0
        var below = 0.0
        for (p in points) {
            val x = m.x(p.x, p.y)
            val y = m.y(p.x, p.y)
            val r = p.radius * k
            left = max(left, -(x - r))
            below = max(below, y + r - box.height)
        }
        if (left > TOLERANCE) problems += "$id: on the card, the drawing reaches ${n(left)} dp past the art box's left edge, under the text"
        if (below > TOLERANCE) problems += "$id: on the card, the drawing reaches ${n(below)} dp below the art box, into what follows"

        // 2. What must show.
        val keepCorners = listOf(keep.minX to keep.minY, keep.maxX to keep.minY, keep.maxX to keep.maxY, keep.minX to keep.maxY)
        val keepCut = keepCorners.maxOf { (x, y) -> outside(m.x(x, y), m.y(x, y), 0.0, box) }
        if (keepCut > TOLERANCE) problems += "$id: on the card, the must-show area is cut by ${n(keepCut)} dp"
        val movingCut = points.filter { it.mustShow }.maxOfOrNull { outside(m.x(it.x, it.y), m.y(it.x, it.y), it.radius * k, box) } ?: 0.0
        if (movingCut > TOLERANCE) problems += "$id: on the card, a moving part is cut by ${n(movingCut)} dp during its motion"
        return problems
    }

    /** How far a disc of [r] at ([x], [y]) reaches outside the box with its rounded top-right corner. */
    fun outside(x: Double, y: Double, r: Double, box: CardBox): Double {
        var worst = maxOf(-(x - r), x + r - box.width, -(y - r), y + r - box.height, 0.0)
        val cx = box.width - box.corner
        val cy = box.corner
        if (x > cx && y < cy) worst = max(worst, hypot(x - cx, y - cy) + r - box.corner)
        return worst
    }
}

/**
 * How far each motion primitive (art/motion.css) carries a part, for the card check: [FULL] over
 * its whole cycle, for keeping clear of the text; [SHOWING] while the part shows (opacity 0.5 or
 * more: a streak or rising steam fades out at its ends) and at rest, for what must show. Both
 * include Gentle's easing in and out, which blends a pose (and its opacity) toward rest. A test
 * in composeApp checks both against the renderer's keyframes.
 */
internal object CardMotion {
    class Envelope(
        val tx: ClosedFloatingPointRange<Double> = 0.0..0.0,
        val ty: ClosedFloatingPointRange<Double> = 0.0..0.0,
        val rotate: ClosedFloatingPointRange<Double> = 0.0..0.0,
        val scaleX: ClosedFloatingPointRange<Double> = 1.0..1.0,
        val scaleY: ClosedFloatingPointRange<Double> = scaleX,
    )

    private val SHOWING = mapOf(
        "flick" to Envelope(rotate = -2.0..2.0, scaleX = 0.95..1.0, scaleY = 1.0..1.05),
        "glow" to Envelope(),
        "bob" to Envelope(ty = -5.0..0.0),
        "run" to Envelope(ty = -6.0..0.0, rotate = -3.0..2.0),
        "dash" to Envelope(tx = -11.0..5.0),
        "sway" to Envelope(rotate = -4.0..4.0),
        "rise" to Envelope(ty = -21.0..0.0, scaleX = 0.85..1.05),
        "float" to Envelope(tx = 0.0..2.0, ty = -6.0..0.0, rotate = 0.0..25.0),
        "twinkle" to Envelope(scaleX = 0.7..1.05),
        "swing" to Envelope(rotate = -7.0..7.0),
        "press" to Envelope(ty = 0.0..4.0),
        "lift" to Envelope(ty = -8.0..5.0, rotate = -3.0..2.0),
        "clinkl" to Envelope(rotate = -12.0..0.0),
        "clinkr" to Envelope(rotate = 0.0..12.0),
        "glide" to Envelope(tx = -10.0..9.0, ty = -7.0..7.0, rotate = -5.0..4.0),
        "step" to Envelope(),
        "pop" to Envelope(scaleX = 0.6..1.0),
        "wiggle" to Envelope(rotate = -3.0..3.0),
        "lightpulse" to Envelope(),
        "streak" to Envelope(tx = -40.0..34.0),
        "spin" to Envelope(rotate = 0.0..360.0),
        "beat" to Envelope(scaleX = 0.98..1.08),
        "wag" to Envelope(rotate = -4.0..4.0),
    )

    /** Only the primitives that fade out at their ends travel further than [SHOWING]. */
    private val FULL = SHOWING + mapOf(
        "dash" to Envelope(tx = -22.0..10.0),
        "rise" to Envelope(ty = -30.0..0.0, scaleX = 0.8..1.1),
        "streak" to Envelope(tx = -80.0..50.0),
    )

    fun knows(primitive: String): Boolean = primitive in SHOWING

    /**
     * The poses that bound [primitive]'s motion about its pivot, over its [full] cycle or while it
     * shows: every corner of its ranges, with the turn in steps of at most 3°, plus the rest pose.
     * In the renderer's order: translate, scale, rotate.
     */
    fun poses(primitive: String, full: Boolean): List<Affine> {
        val e = (if (full) FULL else SHOWING)[primitive] ?: return listOf(Affine.IDENTITY)
        val steps = maxOf(1, Math.ceil((e.rotate.endInclusive - e.rotate.start) / 3.0).toInt())
        val angles = (0..steps).map { e.rotate.start + (e.rotate.endInclusive - e.rotate.start) * it / steps }
        val poses = LinkedHashSet<Affine>()
        poses += Affine.IDENTITY
        for (tx in listOf(e.tx.start, e.tx.endInclusive)) for (ty in listOf(e.ty.start, e.ty.endInclusive)) {
            for (sx in listOf(e.scaleX.start, e.scaleX.endInclusive)) for (sy in listOf(e.scaleY.start, e.scaleY.endInclusive)) {
                for (a in angles) poses += Affine.translate(tx, ty) * Affine.scale(sx, sy) * Affine.rotate(a)
            }
        }
        return poses.toList()
    }
}

/** How much [this] scales lengths (the square root of its area scale). */
internal fun Affine.scaleFactor(): Double = sqrt(abs(a * d - b * c))

/**
 * Points along an outline, close enough together for the card check: every line's ends, and each
 * curve at sixteenths (a curve's chord never strays more than a fraction of a unit at that step).
 */
internal fun outlinePoints(segments: List<Segment>): List<Pair<Double, Double>> {
    val out = ArrayList<Pair<Double, Double>>()
    var cx = 0.0
    var cy = 0.0
    for (s in segments) {
        when (s) {
            is Segment.Move -> { cx = s.x; cy = s.y }
            is Segment.Line -> { out += cx to cy; out += s.x to s.y; cx = s.x; cy = s.y }
            is Segment.Cubic -> {
                for (i in 0..16) {
                    val t = i / 16.0
                    val u = 1 - t
                    val x = u * u * u * cx + 3 * u * u * t * s.x1 + 3 * u * t * t * s.x2 + t * t * t * s.x
                    val y = u * u * u * cy + 3 * u * u * t * s.y1 + 3 * u * t * t * s.y2 + t * t * t * s.y
                    out += x to y
                }
                cx = s.x; cy = s.y
            }
            Segment.Close -> Unit
        }
    }
    return out
}
