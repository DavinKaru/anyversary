/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.ui.illustration.Motion
import io.github.davinkaru.anyversary.ui.illustration.Primitive
import io.github.davinkaru.anyversary.ui.illustration.TransformOrder
import io.github.davinkaru.anyversary.ui.illustration.pose
import io.github.davinkaru.anyversary.ui.illustration.towardsRest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** One sample of a drawing's ink: a point and how far the ink reaches around it. */
internal class Disc(val x: Float, val y: Float, val r: Float)

/** A drawing's size (drawing units) and everything it can ever paint, as [Disc]s. */
internal class DrawnArea(val id: String, val width: Float, val height: Float, val discs: List<Disc>)

/**
 * Everything each illustration can paint, read straight from the renderer's data file
 * (`illustrations.txt`, the converter's output) in plain numbers, so it runs on the JVM without
 * platform drawing objects. It errs on the side of more ink, never less:
 *
 * - every outline is sampled at most half a drawing unit apart, and a filled shape's ink lies
 *   inside its outline, so the samples reach as far in every direction as the fill does;
 * - a stroke widens each sample by half its width, more at square caps and sharp mitred corners;
 * - clip regions and dashes are ignored (they only take ink away);
 * - with [moving], each moving part is placed at every pose of its motion (the renderer's own
 *   [Motion.pose]), also part-way back to rest as Gentle motion eases in and settles.
 */
internal object DrawnAreas {

    fun read(text: String, moving: Boolean): Map<String, DrawnArea> {
        val out = LinkedHashMap<String, DrawnArea>()
        var id: String? = null
        var width = 0f
        var height = 0f
        var discs = HashMap<Long, Disc>()
        var stack = ArrayList<List<Affine>>()
        fun finish() {
            id?.let { out[it] = DrawnArea(it, width, height, discs.values.toList()) }
        }
        text.lineSequence().forEach { raw ->
            val t = raw.trim().split(' ')
            when (t[0]) {
                "i" -> {
                    finish()
                    id = t[1]
                    width = t[2].toFloat()
                    height = t[3].toFloat()
                    discs = HashMap()
                    stack = arrayListOf(listOf(Affine.Identity))
                }
                "g" -> stack.add(combine(stack.last(), matrix(t[1]), if (moving) poses(t[2]) else listOf(Affine.Identity)))
                "e" -> stack.removeAt(stack.lastIndex)
                "p" -> {
                    val stroked = t[3] != "-"
                    val half = if (stroked) t[5].toFloat() / 2 else 0f
                    val cap = if (stroked && t[6] == "s") SQRT2 else 1f
                    val transforms = combine(stack.last(), matrix(t[9]), if (moving) poses(t[10]) else listOf(Affine.Identity))
                    for (sample in outline(t[12], mitred = stroked && t[7] == "m")) {
                        val reach = half * max(cap, sample.miter)
                        for (m in transforms) {
                            val (x, y) = m.apply(sample.x, sample.y)
                            // Slack of a quarter unit covers the gaps between samples.
                            add(discs, Disc(x, y, reach * m.scale + SLACK))
                        }
                    }
                }
            }
        }
        finish()
        return out
    }

    /** Keeps one disc per quarter-unit cell, the widest: the outlines are sampled densely. */
    private fun add(discs: HashMap<Long, Disc>, disc: Disc) {
        val key = ((disc.x * 4).roundToInt().toLong() shl 32) or ((disc.y * 4).roundToInt().toLong() and 0xFFFFFFFFL)
        val old = discs[key]
        if (old == null || old.r < disc.r) discs[key] = disc
    }

    private fun combine(parents: List<Affine>, own: Affine, poses: List<Affine>): List<Affine> =
        parents.flatMap { parent -> poses.map { pose -> parent * own * pose } }

    private fun matrix(token: String): Affine {
        if (token == "-") return Affine.Identity
        val v = token.split(',').map { it.toFloat() }
        return Affine(v[0], v[1], v[2], v[3], v[4], v[5])
    }

    /**
     * Every pose a moving part takes: its whole cycle, at full motion and halfway back to rest,
     * and at rest. As the renderer draws it: translate(pivot) · the primitive · translate(−pivot).
     */
    private fun poses(token: String): List<Affine> {
        if (token == "-") return listOf(Affine.Identity)
        val t = token.split(',')
        val motion = Motion(Primitive.named(t[0]), t[1].toFloat(), t[2].toFloat(), t[3] == "1", t[4].toFloat(), t[5].toFloat())
        val out = arrayListOf(Affine.Identity)
        for (step in 0 until POSE_STEPS) {
            val full = motion.pose(motion.delay + motion.cycleSeconds * step / POSE_STEPS)
            for (weight in floatArrayOf(0.5f, 1f)) {
                val pose = full.towardsRest(weight, motion.primitive.stillAlpha)
                val moved = when (motion.primitive.order) {
                    TransformOrder.TRANSLATE_ROTATE -> Affine.translate(pose.translateX, pose.translateY) * Affine.rotate(pose.rotate)
                    TransformOrder.TRANSLATE_SCALE -> Affine.translate(pose.translateX, pose.translateY) * Affine.scale(pose.scaleX, pose.scaleY)
                    TransformOrder.SCALE_ROTATE -> Affine.scale(pose.scaleX, pose.scaleY) * Affine.rotate(pose.rotate)
                }
                out += Affine.translate(motion.pivotX, motion.pivotY) * moved * Affine.translate(-motion.pivotX, -motion.pivotY)
            }
        }
        return out
    }

    private class Sample(val x: Float, val y: Float, val miter: Float)

    /** Samples along an absolute `M`/`L`/`C`/`Z` path, with how far a mitred corner pokes out there. */
    private fun outline(data: String, mitred: Boolean): List<Sample> {
        val out = ArrayList<Sample>()
        val tokens = Regex("[MLCZ]|-?[0-9.]+").findAll(data.replace("-", " -").replace(",", " ")).map { it.value }.toList()
        var i = 0
        var x = 0f
        var y = 0f
        var startX = 0f
        var startY = 0f
        var lastDir: Pair<Float, Float>? = null
        var firstDir: Pair<Float, Float>? = null
        fun num() = tokens[i++].toFloat()
        fun corner(dx: Float, dy: Float) {
            // A mitred join pokes out 1 / sin(θ/2) half-widths at a corner of angle θ, up to the miter limit.
            val prev = lastDir
            if (mitred && prev != null) {
                val turn = angleBetween(prev, dx to dy)
                val miter = if (turn < 1e-3f) 1f else min(MITER_LIMIT, 1f / sin((PI.toFloat() - turn) / 2).coerceAtLeast(1e-3f))
                out += Sample(x, y, miter)
            }
        }
        fun lineTo(nx: Float, ny: Float) {
            val dx = nx - x
            val dy = ny - y
            if (dx == 0f && dy == 0f) return
            corner(dx, dy)
            if (firstDir == null) firstDir = dx to dy
            val n = max(1, (hypot(dx, dy) / STEP).toInt() + 1)
            for (k in 1..n) out += Sample(x + dx * k / n, y + dy * k / n, 1f)
            x = nx
            y = ny
            lastDir = dx to dy
        }
        while (i < tokens.size) {
            when (tokens[i++]) {
                "M" -> {
                    x = num(); y = num(); startX = x; startY = y
                    lastDir = null; firstDir = null
                    out += Sample(x, y, 1f)
                }
                "L" -> lineTo(num(), num())
                "C" -> {
                    val x1 = num(); val y1 = num(); val x2 = num(); val y2 = num(); val x3 = num(); val y3 = num()
                    val inDir = if (x1 != x || y1 != y) (x1 - x) to (y1 - y) else (x2 - x) to (y2 - y)
                    corner(inDir.first, inDir.second)
                    if (firstDir == null) firstDir = inDir
                    val length = hypot(x1 - x, y1 - y) + hypot(x2 - x1, y2 - y1) + hypot(x3 - x2, y3 - y2)
                    val n = max(8, (length / STEP).toInt() + 1)
                    for (k in 1..n) {
                        val u = k.toFloat() / n
                        val v = 1 - u
                        out += Sample(
                            v * v * v * x + 3 * v * v * u * x1 + 3 * v * u * u * x2 + u * u * u * x3,
                            v * v * v * y + 3 * v * v * u * y1 + 3 * v * u * u * y2 + u * u * u * y3,
                            1f,
                        )
                    }
                    lastDir = if (x3 != x2 || y3 != y2) (x3 - x2) to (y3 - y2) else (x3 - x1) to (y3 - y1)
                    x = x3; y = y3
                }
                "Z" -> {
                    lineTo(startX, startY)
                    firstDir?.let { corner(it.first, it.second) }
                    lastDir = null
                }
            }
        }
        return out
    }

    /** How far the direction turns from [a] to [b], in radians (0 straight on, π back on itself). */
    private fun angleBetween(a: Pair<Float, Float>, b: Pair<Float, Float>): Float {
        val dot = a.first * b.first + a.second * b.second
        val len = hypot(a.first, a.second) * hypot(b.first, b.second)
        return kotlin.math.acos((dot / len).coerceIn(-1f, 1f))
    }

    private const val STEP = 0.5f
    private const val SLACK = 0.25f
    private const val POSE_STEPS = 24
    private const val MITER_LIMIT = 4f // Compose's and SVG's default
    private val SQRT2 = sqrt(2f)
}

/** A 2D affine transform, SVG order: x' = a·x + c·y + e, y' = b·x + d·y + f. */
internal class Affine(val a: Float, val b: Float, val c: Float, val d: Float, val e: Float, val f: Float) {
    operator fun times(o: Affine) = Affine(
        a * o.a + c * o.b, b * o.a + d * o.b,
        a * o.c + c * o.d, b * o.c + d * o.d,
        a * o.e + c * o.f + e, b * o.e + d * o.f + f,
    )

    fun apply(x: Float, y: Float): Pair<Float, Float> = (a * x + c * y + e) to (b * x + d * y + f)

    /** How much it scales lengths, at most. */
    val scale: Float get() = max(hypot(a, b), hypot(c, d))

    companion object {
        val Identity = Affine(1f, 0f, 0f, 1f, 0f, 0f)
        fun translate(x: Float, y: Float) = Affine(1f, 0f, 0f, 1f, x, y)
        fun scale(x: Float, y: Float) = Affine(x, 0f, 0f, y, 0f, 0f)

        /** Clockwise on screen for positive [degrees] (y points down), as Compose rotates. */
        fun rotate(degrees: Float): Affine {
            val r = degrees * PI.toFloat() / 180f
            return Affine(cos(r), sin(r), -sin(r), cos(r), 0f, 0f)
        }
    }
}
