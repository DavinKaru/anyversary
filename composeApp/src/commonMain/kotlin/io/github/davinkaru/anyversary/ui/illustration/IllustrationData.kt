/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin

/** A colour in the drawing: one of the five palette slots, or a fixed colour that never changes. */
internal sealed interface Ink {
    enum class Slot : Ink { KEY, DEEPER, LIGHTER, CREAM, DARK }
    class Fixed(val color: Color) : Ink
}

/** One part of a drawing: a group of parts or a shape. */
internal sealed interface Part {
    /** The part's own transform (SVG `transform`), or null. */
    val matrix: Matrix?
    val motion: Motion?
    /** The clip region (from a `<clipPath>` or `<mask>`), or null. */
    val clip: Path?
}

internal class Group(
    override val matrix: Matrix?,
    override val motion: Motion?,
    override val clip: Path?,
    val parts: List<Part>,
) : Part

internal class Shape(
    override val matrix: Matrix?,
    override val motion: Motion?,
    override val clip: Path?,
    val path: Path,
    val fill: Ink?,
    val fillAlpha: Float,
    val stroke: Ink?,
    val strokeAlpha: Float,
    val strokeWidth: Float,
    val cap: StrokeCap,
    val join: StrokeJoin,
    val dash: FloatArray?,
) : Part

/**
 * The moment card's art box, in dp: the area in the card's top-right corner, beside the text, that
 * every illustration's [CardPlacement] is made for (`cardArt` in art/motifs.json). The card clips
 * it at its own top and right edges and rounds the corner with [corner]; the text keeps to its left
 * and what follows starts below it.
 */
class CardArtBox(val width: Float, val height: Float, val corner: Float)

/**
 * Where an illustration sits in the [CardArtBox], chosen for it so it shows at its best
 * (`card` in art/motifs.json): [matrix] takes drawing units to box dp (scale, mirror, rotation and
 * offset in one), worked out at build time. [keep] is the must-show area in drawing units; the
 * build has checked that it, and every moving part through its motion, shows whole in the box.
 */
internal class CardPlacement(val keep: Rect, val matrix: Matrix)

/** The illustrations as read: each [Drawing] by id, and the card's art box. */
internal class IllustrationSet(val drawings: Map<String, Drawing>, val cardBox: CardArtBox?)

/** One illustration, ready to draw: [width] × [height] drawing units (160 × 160 for Wave 1). */
internal class Drawing(val id: String, val width: Float, val height: Float, val parts: List<Part>, val card: CardPlacement? = null) {
    val animated: Boolean = parts.any { it.moves() }

    /** The longest cycle of any moving part, in seconds; 0 for a drawing that doesn't move. */
    val cycleSeconds: Float = parts.maxOfOrNull { it.longestCycle() } ?: 0f

    private fun Part.moves(): Boolean = motion != null || (this is Group && parts.any { it.moves() })

    private fun Part.longestCycle(): Float = maxOf(
        motion?.cycleSeconds ?: 0f,
        (this as? Group)?.parts?.maxOfOrNull { it.longestCycle() } ?: 0f,
    )
}

/**
 * Reads `files/illustrations.txt`, written at build time by buildSrc's IllustrationConverter (its
 * documentation describes the format). The converter has already checked the art, so a line this
 * can't read is a bug and fails loudly.
 */
internal object IllustrationDataReader {
    fun read(text: String): IllustrationSet {
        val drawings = LinkedHashMap<String, Drawing>()
        var cardBox: CardArtBox? = null
        var current: DrawingBuilder? = null
        fun finish() {
            current?.let { drawings[it.id] = it.build() }
            current = null
        }
        text.lineSequence().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val t = line.split(' ')
            try {
                when (t[0]) {
                    "v" -> require(t[1] == "2") { "Unsupported illustration data version ${t[1]}" }
                    "b" -> cardBox = CardArtBox(t[1].toFloat(), t[2].toFloat(), t[3].toFloat())
                    "q" -> current!!.card = CardPlacement(
                        t[1].split(',').map { it.toFloat() }.let { (l, top, r, b) -> Rect(l, top, r, b) },
                        matrix(t[2])!!,
                    )
                    "i" -> {
                        finish()
                        current = DrawingBuilder(t[1], t[2].toFloat(), t[3].toFloat())
                    }
                    "k" -> current!!.clip(t[1].toInt(), t[2] == "i", path(t[3]))
                    "g" -> current!!.openGroup(matrix(t[1]), motion(t[2]), current!!.clipRef(t[3]))
                    "e" -> current!!.closeGroup()
                    "p" -> current!!.add(
                        Shape(
                            fill = ink(t[1]), fillAlpha = t[2].toFloat(),
                            stroke = ink(t[3]), strokeAlpha = t[4].toFloat(), strokeWidth = t[5].toFloat(),
                            cap = when (t[6]) { "r" -> StrokeCap.Round; "s" -> StrokeCap.Square; else -> StrokeCap.Butt },
                            join = when (t[7]) { "r" -> StrokeJoin.Round; "b" -> StrokeJoin.Bevel; else -> StrokeJoin.Miter },
                            dash = if (t[8] == "-") null else t[8].split(',').map { it.toFloat() }.toFloatArray(),
                            matrix = matrix(t[9]), motion = motion(t[10]), clip = current!!.clipRef(t[11]),
                            path = path(t[12]),
                        ),
                    )
                    else -> error("Unknown record \"${t[0]}\"")
                }
            } catch (e: Exception) {
                throw IllegalStateException("illustrations.txt line ${index + 1}: ${e.message}", e)
            }
        }
        finish()
        return IllustrationSet(drawings, cardBox)
    }

    private class DrawingBuilder(val id: String, val width: Float, val height: Float) {
        private val clipParts = LinkedHashMap<Int, MutableList<Pair<Boolean, Path>>>()
        private val clips = HashMap<Int, Path>()
        private val stack = ArrayList<Triple<Matrix?, Motion?, Path?>>()
        private val children = arrayListOf(ArrayList<Part>())
        var card: CardPlacement? = null

        fun clip(index: Int, include: Boolean, path: Path) {
            clipParts.getOrPut(index) { ArrayList() } += include to path
        }

        /** A clip region: the included outlines, less the excluded ones (a mask's black). */
        fun clipRef(token: String): Path? {
            if (token == "-") return null
            val index = token.removePrefix("c").toInt()
            return clips.getOrPut(index) {
                val parts = clipParts[index] ?: error("Clip $index isn't defined")
                val keep = Path().apply { parts.filter { it.first }.forEach { addPath(it.second) } }
                val cut = parts.filterNot { it.first }
                if (cut.isEmpty()) {
                    keep
                } else {
                    val remove = Path().apply { cut.forEach { addPath(it.second) } }
                    Path().apply { op(keep, remove, PathOperation.Difference) }
                }
            }
        }

        fun openGroup(matrix: Matrix?, motion: Motion?, clip: Path?) {
            stack.add(Triple(matrix, motion, clip))
            children.add(ArrayList())
        }

        fun closeGroup() {
            val (matrix, motion, clip) = stack.removeAt(stack.lastIndex)
            val parts = children.removeAt(children.lastIndex)
            add(Group(matrix, motion, clip, parts))
        }

        fun add(part: Part) {
            children.last() += part
        }

        fun build(): Drawing {
            check(stack.isEmpty()) { "$id: a group isn't closed" }
            return Drawing(id, width, height, children.single(), card)
        }
    }

    private fun ink(token: String): Ink? = when (token) {
        "-" -> null
        "C" -> Ink.Slot.KEY
        "S" -> Ink.Slot.DEEPER
        "L" -> Ink.Slot.LIGHTER
        "K" -> Ink.Slot.CREAM
        "D" -> Ink.Slot.DARK
        else -> Ink.Fixed(Color(0xFF000000 or token.toLong(16)))
    }

    private fun matrix(token: String): Matrix? {
        if (token == "-") return null
        val (a, b, c, d, e, f) = token.split(',').map { it.toFloat() }
        return Matrix().apply {
            values[Matrix.ScaleX] = a
            values[Matrix.SkewY] = b
            values[Matrix.SkewX] = c
            values[Matrix.ScaleY] = d
            values[Matrix.TranslateX] = e
            values[Matrix.TranslateY] = f
        }
    }

    private fun motion(token: String): Motion? {
        if (token == "-") return null
        val t = token.split(',')
        return Motion(
            primitive = Primitive.named(t[0]),
            delay = t[1].toFloat(),
            duration = t[2].toFloat(),
            reverse = t[3] == "1",
            pivotX = t[4].toFloat(),
            pivotY = t[5].toFloat(),
        )
    }

    /** Absolute `M`, `L`, `C` and `Z`, numbers separated by commas. */
    private fun path(data: String): Path {
        val path = Path()
        var i = 0
        fun numbers(count: Int): FloatArray {
            val out = FloatArray(count)
            for (n in 0 until count) {
                val start = i
                while (i < data.length && (data[i].isDigit() || data[i] == '.' || data[i] == '-')) {
                    if (data[i] == '-' && i > start) break
                    i++
                }
                out[n] = data.substring(start, i).toFloat()
                if (i < data.length && data[i] == ',') i++
            }
            return out
        }
        while (i < data.length) {
            val command = data[i++]
            when (command) {
                'M' -> numbers(2).let { path.moveTo(it[0], it[1]) }
                'L' -> numbers(2).let { path.lineTo(it[0], it[1]) }
                'C' -> numbers(6).let { path.cubicTo(it[0], it[1], it[2], it[3], it[4], it[5]) }
                'Z' -> path.close()
                else -> error("Unknown path command '$command'")
            }
        }
        return path
    }

    private operator fun <T> List<T>.component6(): T = this[5]
}
