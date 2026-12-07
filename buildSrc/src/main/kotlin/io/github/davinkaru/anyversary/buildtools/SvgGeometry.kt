/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.build

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** A 2D affine transform, as in SVG's `matrix(a b c d e f)`. */
internal data class Affine(val a: Double, val b: Double, val c: Double, val d: Double, val e: Double, val f: Double) {
    /** This transform after [other] has been applied first: `this · other`. */
    operator fun times(other: Affine) = Affine(
        a * other.a + c * other.b,
        b * other.a + d * other.b,
        a * other.c + c * other.d,
        b * other.c + d * other.d,
        a * other.e + c * other.f + e,
        b * other.e + d * other.f + f,
    )

    fun x(px: Double, py: Double) = a * px + c * py + e
    fun y(px: Double, py: Double) = b * px + d * py + f

    val isIdentity get() = this == IDENTITY

    companion object {
        val IDENTITY = Affine(1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
        fun translate(x: Double, y: Double) = Affine(1.0, 0.0, 0.0, 1.0, x, y)
        fun scale(x: Double, y: Double) = Affine(x, 0.0, 0.0, y, 0.0, 0.0)
        fun rotate(degrees: Double, cx: Double = 0.0, cy: Double = 0.0): Affine {
            val r = degrees * PI / 180
            val rotation = Affine(cos(r), sin(r), -sin(r), cos(r), 0.0, 0.0)
            return translate(cx, cy) * rotation * translate(-cx, -cy)
        }

        /** Parses an SVG `transform` attribute: translate, scale, rotate and matrix, in order. */
        fun parse(text: String): Affine {
            var result = IDENTITY
            val call = Regex("""([a-zA-Z]+)\s*\(([^)]*)\)""")
            val leftover = call.replace(text, "").trim().trim(',')
            require(leftover.isEmpty()) { "Can't read transform \"$text\"" }
            call.findAll(text).forEach { match ->
                val args = numbers(match.groupValues[2])
                val next = when (match.groupValues[1]) {
                    "translate" -> translate(args[0], args.getOrElse(1) { 0.0 })
                    "scale" -> scale(args[0], args.getOrElse(1) { args[0] })
                    "rotate" -> rotate(args[0], args.getOrElse(1) { 0.0 }, args.getOrElse(2) { 0.0 })
                    "matrix" -> Affine(args[0], args[1], args[2], args[3], args[4], args[5])
                    else -> error("Unsupported transform \"${match.groupValues[1]}\" in \"$text\"")
                }
                result *= next
            }
            return result
        }
    }
}

/** A box: `minX, minY, maxX, maxY`. */
internal data class Box(val minX: Double, val minY: Double, val maxX: Double, val maxY: Double) {
    val width get() = maxX - minX
    val height get() = maxY - minY
    fun union(other: Box?) = if (other == null) this else Box(min(minX, other.minX), min(minY, other.minY), max(maxX, other.maxX), max(maxY, other.maxY))
}

/** One drawing command, in absolute coordinates. Every shape becomes moves, lines and cubics. */
internal sealed interface Segment {
    data class Move(val x: Double, val y: Double) : Segment
    data class Line(val x: Double, val y: Double) : Segment
    data class Cubic(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val x: Double, val y: Double) : Segment
    data object Close : Segment
}

internal fun List<Segment>.transformed(m: Affine): List<Segment> = if (m.isIdentity) this else map { s ->
    when (s) {
        is Segment.Move -> Segment.Move(m.x(s.x, s.y), m.y(s.x, s.y))
        is Segment.Line -> Segment.Line(m.x(s.x, s.y), m.y(s.x, s.y))
        is Segment.Cubic -> Segment.Cubic(m.x(s.x1, s.y1), m.y(s.x1, s.y1), m.x(s.x2, s.y2), m.y(s.x2, s.y2), m.x(s.x, s.y), m.y(s.x, s.y))
        Segment.Close -> s
    }
}

/** The tight bounds of the geometry (curve extremes, not control points), after [m]. */
internal fun List<Segment>.bounds(m: Affine = Affine.IDENTITY): Box? {
    var box: Box? = null
    fun add(x: Double, y: Double) {
        box = Box(x, y, x, y).union(box)
    }
    var cx = 0.0
    var cy = 0.0
    // A move only counts once something is drawn from it.
    transformed(m).forEach { s ->
        when (s) {
            is Segment.Move -> { cx = s.x; cy = s.y }
            is Segment.Line -> { add(cx, cy); add(s.x, s.y); cx = s.x; cy = s.y }
            is Segment.Cubic -> {
                add(cx, cy)
                add(s.x, s.y)
                for (t in cubicExtremes(cx, s.x1, s.x2, s.x) + cubicExtremes(cy, s.y1, s.y2, s.y)) {
                    add(cubicAt(cx, s.x1, s.x2, s.x, t), cubicAt(cy, s.y1, s.y2, s.y, t))
                }
                cx = s.x; cy = s.y
            }
            Segment.Close -> Unit
        }
    }
    return box
}

private fun cubicAt(p0: Double, p1: Double, p2: Double, p3: Double, t: Double): Double {
    val u = 1 - t
    return u * u * u * p0 + 3 * u * u * t * p1 + 3 * u * t * t * p2 + t * t * t * p3
}

/** Where a cubic's derivative is zero, within (0, 1). */
private fun cubicExtremes(p0: Double, p1: Double, p2: Double, p3: Double): List<Double> {
    val a = -p0 + 3 * p1 - 3 * p2 + p3
    val b = 2 * (p0 - 2 * p1 + p2)
    val c = p1 - p0
    val roots = if (abs(a) < 1e-12) {
        if (abs(b) < 1e-12) emptyList() else listOf(-c / b)
    } else {
        val disc = b * b - 4 * a * c
        if (disc < 0) emptyList() else listOf((-b + sqrt(disc)) / (2 * a), (-b - sqrt(disc)) / (2 * a))
    }
    return roots.filter { it > 0 && it < 1 }
}

private val NUMBER = Regex("""[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?""")

internal fun numbers(text: String): List<Double> = NUMBER.findAll(text).map { it.value.toDouble() }.toList()

/** Parses SVG path data into absolute moves, lines and cubics (arcs and quadratics become cubics). */
internal fun parsePath(d: String): List<Segment> {
    val out = ArrayList<Segment>()
    val tokens = Regex("""[MmLlHhVvCcSsQqTtAaZz]|[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?""").findAll(d).map { it.value }.toList()
    val leftover = Regex("""[MmLlHhVvCcSsQqTtAaZz]|[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?|[\s,]""").replace(d, "")
    require(leftover.isEmpty()) { "Can't read path data \"$d\"" }
    var i = 0
    var command = ' '
    var x = 0.0
    var y = 0.0
    var startX = 0.0
    var startY = 0.0
    var lastControlX = 0.0
    var lastControlY = 0.0
    var lastWasCubic = false
    var lastQuadX = 0.0
    var lastQuadY = 0.0
    var lastWasQuad = false

    fun isCommand(t: String) = t.length == 1 && t[0].isLetter()
    fun num(): Double = tokens[i++].toDouble()

    while (i < tokens.size) {
        if (isCommand(tokens[i])) command = tokens[i++][0] else require(command != ' ') { "Path data must start with a command: \"$d\"" }
        val relative = command.isLowerCase()
        val ox = if (relative) x else 0.0
        val oy = if (relative) y else 0.0
        var cubic = false
        var quad = false
        when (command.uppercaseChar()) {
            'M' -> {
                x = ox + num(); y = oy + num()
                out += Segment.Move(x, y)
                startX = x; startY = y
                command = if (relative) 'l' else 'L' // Further pairs are lines.
            }
            'L' -> { x = ox + num(); y = oy + num(); out += Segment.Line(x, y) }
            'H' -> { x = ox + num(); out += Segment.Line(x, y) }
            'V' -> { y = oy + num(); out += Segment.Line(x, y) }
            'C' -> {
                val x1 = ox + num(); val y1 = oy + num()
                val x2 = ox + num(); val y2 = oy + num()
                x = ox + num(); y = oy + num()
                out += Segment.Cubic(x1, y1, x2, y2, x, y)
                lastControlX = x2; lastControlY = y2; cubic = true
            }
            'S' -> {
                val x1 = if (lastWasCubic) 2 * x - lastControlX else x
                val y1 = if (lastWasCubic) 2 * y - lastControlY else y
                val x2 = ox + num(); val y2 = oy + num()
                x = ox + num(); y = oy + num()
                out += Segment.Cubic(x1, y1, x2, y2, x, y)
                lastControlX = x2; lastControlY = y2; cubic = true
            }
            'Q', 'T' -> {
                val (qx, qy) = if (command.uppercaseChar() == 'Q') {
                    (ox + num()) to (oy + num())
                } else if (lastWasQuad) {
                    (2 * x - lastQuadX) to (2 * y - lastQuadY)
                } else {
                    x to y
                }
                val ex = ox + num(); val ey = oy + num()
                out += Segment.Cubic(x + 2.0 / 3 * (qx - x), y + 2.0 / 3 * (qy - y), ex + 2.0 / 3 * (qx - ex), ey + 2.0 / 3 * (qy - ey), ex, ey)
                x = ex; y = ey
                lastQuadX = qx; lastQuadY = qy; quad = true
            }
            'A' -> {
                val rx = num(); val ry = num(); val rotation = num()
                val large = flagValue(tokens, i).also { i = it.second }.first
                val sweep = flagValue(tokens, i).also { i = it.second }.first
                val ex = ox + num(); val ey = oy + num()
                out += arcToCubics(x, y, rx, ry, rotation, large, sweep, ex, ey)
                x = ex; y = ey
            }
            'Z' -> {
                out += Segment.Close
                x = startX; y = startY
            }
            else -> error("Unsupported path command '$command' in \"$d\"")
        }
        lastWasCubic = cubic
        lastWasQuad = quad
    }
    return out
}

/** Reads one arc flag at [index]; flags may be packed against the next number ("01" or "1-4"). */
private fun flagValue(tokens: List<String>, index: Int): Pair<Boolean, Int> {
    val t = tokens[index]
    require(t.startsWith("0") || t.startsWith("1")) { "Bad arc flag \"$t\"" }
    require(t == "0" || t == "1") { "Packed arc flags (\"$t\") aren't supported; separate them with spaces" }
    return (t == "1") to index + 1
}

/** SVG arc to cubic Béziers (SVG 1.1 appendix F.6.5), in pieces of at most 90 degrees. */
private fun arcToCubics(
    x1: Double, y1: Double, rxIn: Double, ryIn: Double, angle: Double,
    large: Boolean, sweep: Boolean, x2: Double, y2: Double,
): List<Segment> {
    if (x1 == x2 && y1 == y2) return emptyList()
    var rx = abs(rxIn)
    var ry = abs(ryIn)
    if (rx == 0.0 || ry == 0.0) return listOf(Segment.Line(x2, y2))
    val phi = angle * PI / 180
    val cosPhi = cos(phi)
    val sinPhi = sin(phi)
    val dx = (x1 - x2) / 2
    val dy = (y1 - y2) / 2
    val x1p = cosPhi * dx + sinPhi * dy
    val y1p = -sinPhi * dx + cosPhi * dy
    val lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry)
    if (lambda > 1) {
        rx *= sqrt(lambda); ry *= sqrt(lambda)
    }
    val sign = if (large == sweep) -1 else 1
    val num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p
    val den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
    val coef = sign * sqrt(max(0.0, num / den))
    val cxp = coef * (rx * y1p / ry)
    val cyp = coef * -(ry * x1p / rx)
    val cx = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2
    val cy = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2

    fun angleBetween(ux: Double, uy: Double, vx: Double, vy: Double): Double {
        val a = atan2(ux * vy - uy * vx, ux * vx + uy * vy)
        return a
    }
    val theta1 = angleBetween(1.0, 0.0, (x1p - cxp) / rx, (y1p - cyp) / ry)
    var delta = angleBetween((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
    if (!sweep && delta > 0) delta -= 2 * PI
    if (sweep && delta < 0) delta += 2 * PI

    val pieces = ceil(abs(delta) / (PI / 2)).toInt().coerceAtLeast(1)
    val step = delta / pieces
    val k = 4.0 / 3 * tan(step / 4)
    val out = ArrayList<Segment>()
    var t = theta1
    repeat(pieces) {
        val cos1 = cos(t); val sin1 = sin(t)
        val cos2 = cos(t + step); val sin2 = sin(t + step)
        fun px(ex: Double, ey: Double) = cx + rx * ex * cosPhi - ry * ey * sinPhi
        fun py(ex: Double, ey: Double) = cy + rx * ex * sinPhi + ry * ey * cosPhi
        val c1x = cos1 - k * sin1; val c1y = sin1 + k * cos1
        val c2x = cos2 + k * sin2; val c2y = sin2 - k * cos2
        out += Segment.Cubic(px(c1x, c1y), py(c1x, c1y), px(c2x, c2y), py(c2x, c2y), px(cos2, sin2), py(cos2, sin2))
        t += step
    }
    return out
}

/** A full ellipse as four cubics. */
internal fun ellipse(cx: Double, cy: Double, rx: Double, ry: Double): List<Segment> {
    val k = 0.5522847498307936
    return listOf(
        Segment.Move(cx + rx, cy),
        Segment.Cubic(cx + rx, cy + k * ry, cx + k * rx, cy + ry, cx, cy + ry),
        Segment.Cubic(cx - k * rx, cy + ry, cx - rx, cy + k * ry, cx - rx, cy),
        Segment.Cubic(cx - rx, cy - k * ry, cx - k * rx, cy - ry, cx, cy - ry),
        Segment.Cubic(cx + k * rx, cy - ry, cx + rx, cy - k * ry, cx + rx, cy),
        Segment.Close,
    )
}

/** An SVG rect, with rounded corners when rx/ry are set (clamped to half the size, as SVG does). */
internal fun rect(x: Double, y: Double, w: Double, h: Double, rxIn: Double?, ryIn: Double?): List<Segment> {
    val rx = min((rxIn ?: ryIn ?: 0.0), w / 2)
    val ry = min((ryIn ?: rxIn ?: 0.0), h / 2)
    if (rx <= 0 || ry <= 0) {
        return listOf(Segment.Move(x, y), Segment.Line(x + w, y), Segment.Line(x + w, y + h), Segment.Line(x, y + h), Segment.Close)
    }
    val k = 0.5522847498307936
    val kx = k * rx
    val ky = k * ry
    return listOf(
        Segment.Move(x + rx, y),
        Segment.Line(x + w - rx, y),
        Segment.Cubic(x + w - rx + kx, y, x + w, y + ry - ky, x + w, y + ry),
        Segment.Line(x + w, y + h - ry),
        Segment.Cubic(x + w, y + h - ry + ky, x + w - rx + kx, y + h, x + w - rx, y + h),
        Segment.Line(x + rx, y + h),
        Segment.Cubic(x + rx - kx, y + h, x, y + h - ry + ky, x, y + h - ry),
        Segment.Line(x, y + ry),
        Segment.Cubic(x, y + ry - ky, x + rx - kx, y, x + rx, y),
        Segment.Close,
    )
}

/** Compact absolute path data: `M1,2L3,4C…Z`, two decimals at most. */
internal fun List<Segment>.toPathData(): String = buildString {
    for (s in this@toPathData) {
        when (s) {
            is Segment.Move -> append('M').append(n(s.x)).append(',').append(n(s.y))
            is Segment.Line -> append('L').append(n(s.x)).append(',').append(n(s.y))
            is Segment.Cubic -> append('C').append(listOf(s.x1, s.y1, s.x2, s.y2, s.x, s.y).joinToString(",") { n(it) })
            Segment.Close -> append('Z')
        }
    }
}

/** A number with at most two decimals and no trailing zeros. */
internal fun n(value: Double): String {
    val rounded = Math.round(value * 100) / 100.0
    if (rounded == 0.0) return "0"
    val text = "%.2f".format(java.util.Locale.ROOT, rounded).trimEnd('0').trimEnd('.')
    return text
}
