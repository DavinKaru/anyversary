/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Small hand-drawn glyphs, so the app needs no icon library.

/** Two sliders: settings. */
@Composable
fun SettingsGlyph(color: Color, background: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val stroke = 1.75.dp.toPx()
        val inset = 3.dp.toPx()
        val knob = 3.dp.toPx()
        listOf(0.35f to 0.34f, 0.65f to 0.66f).forEach { (y, x) ->
            val lineY = size.height * y
            drawLine(color, Offset(inset, lineY), Offset(size.width - inset, lineY), stroke, StrokeCap.Round)
            val knobCentre = Offset(size.width * x, lineY)
            drawCircle(background, knob, knobCentre)
            drawCircle(color, knob, knobCentre, style = Stroke(stroke))
        }
    }
}

/** A tick: chosen, or already passed. */
@Composable
fun CheckGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.12f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.8f, size.height * 0.3f)
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** A magnifying glass: search. */
@Composable
fun SearchGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension * 0.3f
        val centre = androidx.compose.ui.geometry.Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(color, radius, centre, style = Stroke(stroke))
        val reach = radius * 0.7071f
        drawLine(
            color,
            start = androidx.compose.ui.geometry.Offset(centre.x + reach, centre.y + reach),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/** A short level line: one step down ("Earlier"). */
@Composable
fun MinusGlyph(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier) {
        val mid = size.minDimension / 2
        drawLine(color, Offset(size.minDimension * 0.2f, mid), Offset(size.minDimension * 0.8f, mid), 2.dp.toPx(), StrokeCap.Round)
    }
}

/** A rounded warning triangle with an exclamation mark: something worth doing soon. */
@Composable
fun WarningGlyph(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val triangle = androidx.compose.ui.graphics.Path().apply {
            moveTo(12f * u, 3.4f * u)
            lineTo(21.4f * u, 19.6f * u)
            lineTo(2.6f * u, 19.6f * u)
            close()
        }
        drawPath(triangle, color, style = stroke)
        drawLine(color, Offset(12f * u, 9f * u), Offset(12f * u, 13f * u), 2.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(12f * u, 16.6f * u), Offset(12f * u, 16.8f * u), 2.dp.toPx(), StrokeCap.Round)
    }
}

/** A page with its corner folded and a cross on it: a file that couldn't be read. */
@Composable
fun UnreadableFileGlyph(color: Color, modifier: Modifier = Modifier.size(40.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        // Strokes scale with the size, as drawn (1.6 of 24).
        val stroke = Stroke(1.6f * u, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val page = androidx.compose.ui.graphics.Path().apply {
            moveTo(6f * u, 3f * u)
            lineTo(15f * u, 3f * u)
            lineTo(19f * u, 7f * u)
            lineTo(19f * u, 21f * u)
            lineTo(6f * u, 21f * u)
            close()
        }
        drawPath(page, color, style = stroke)
        val fold = androidx.compose.ui.graphics.Path().apply {
            moveTo(15f * u, 3f * u)
            lineTo(15f * u, 7f * u)
            lineTo(19f * u, 7f * u)
        }
        drawPath(fold, color, style = stroke)
        drawLine(color, Offset(10f * u, 12f * u), Offset(14f * u, 16f * u), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(14f * u, 12f * u), Offset(10f * u, 16f * u), stroke.width, StrokeCap.Round)
    }
}

/** A circle with an exclamation mark: something needs the person's attention. */
@Composable
fun AlertGlyph(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val width = 2f * u
        drawCircle(color, radius = 9f * u, center = Offset(12f * u, 12f * u), style = Stroke(width))
        drawLine(color, Offset(12f * u, 8f * u), Offset(12f * u, 13f * u), width, StrokeCap.Round)
        drawLine(color, Offset(12f * u, 16f * u), Offset(12f * u, 16.2f * u), width, StrokeCap.Round)
    }
}

/** A left-pointing chevron: back. */
@Composable
fun BackGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.2f)
            lineTo(size.width * 0.32f, size.height * 0.5f)
            lineTo(size.width * 0.62f, size.height * 0.8f)
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** A right-pointing chevron: next, or a row that opens more. */
@Composable
fun ForwardGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.38f, size.height * 0.2f)
            lineTo(size.width * 0.68f, size.height * 0.5f)
            lineTo(size.width * 0.38f, size.height * 0.8f)
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** An arrow pointing [up] or down: which way today is from here. */
@Composable
fun ArrowGlyph(up: Boolean, color: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val x = size.width / 2
        val tip = if (up) size.height * 0.16f else size.height * 0.84f
        val tail = if (up) size.height * 0.84f else size.height * 0.16f
        val barb = if (up) size.height * 0.28f else -size.height * 0.28f
        drawLine(color, Offset(x, tail), Offset(x, tip), stroke, cap = StrokeCap.Round)
        val head = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.22f, tip + barb)
            lineTo(x, tip)
            lineTo(size.width * 0.78f, tip + barb)
        }
        drawPath(head, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** A pencil: change this moment. */
@Composable
fun EditGlyph(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = 1.75.dp.toPx()
        val w = size.width
        val h = size.height
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.2f, h * 0.8f)
            lineTo(w * 0.24f, h * 0.62f)
            lineTo(w * 0.66f, h * 0.2f)
            lineTo(w * 0.8f, h * 0.34f)
            lineTo(w * 0.38f, h * 0.76f)
            close()
        }
        drawPath(body, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawLine(color, Offset(w * 0.56f, h * 0.3f), Offset(w * 0.7f, h * 0.44f), stroke, StrokeCap.Round)
    }
}

/** A plus: add. Decorative beside its button's words. */
@Composable
fun PlusGlyph(color: Color, modifier: Modifier = Modifier.size(18.dp), strokeWidth: Dp = 2.dp) {
    Canvas(modifier) {
        val stroke = strokeWidth.toPx()
        val a = size.minDimension * 0.2f
        val b = size.minDimension * 0.8f
        val mid = size.minDimension / 2
        drawLine(color, Offset(mid, a), Offset(mid, b), stroke, StrokeCap.Round)
        drawLine(color, Offset(a, mid), Offset(b, mid), stroke, StrokeCap.Round)
    }
}

/** A cross: close. */
@Composable
fun CloseGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val a = size.minDimension * 0.25f
        val b = size.minDimension * 0.75f
        drawLine(color, Offset(a, a), Offset(b, b), stroke, StrokeCap.Round)
        drawLine(color, Offset(b, a), Offset(a, b), stroke, StrokeCap.Round)
    }
}

/** A box with an arrow leaving it: the link opens outside the app. */
@Composable
fun ExternalLinkGlyph(color: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier) {
        val stroke = 1.6.dp.toPx()
        val w = size.width
        val h = size.height
        val box = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.45f, h * 0.2f)
            lineTo(w * 0.2f, h * 0.2f)
            lineTo(w * 0.2f, h * 0.8f)
            lineTo(w * 0.8f, h * 0.8f)
            lineTo(w * 0.8f, h * 0.55f)
        }
        drawPath(box, color, style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawLine(color, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.85f, h * 0.15f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.6f, h * 0.15f), Offset(w * 0.85f, h * 0.15f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.85f, h * 0.15f), Offset(w * 0.85f, h * 0.4f), stroke, StrokeCap.Round)
    }
}

/** Two crossing arrows: shuffle. */
@Composable
fun ShuffleGlyph(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val w = size.width
        val h = size.height
        val style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val down = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, h * 0.3f)
            cubicTo(w * 0.45f, h * 0.3f, w * 0.5f, h * 0.7f, w * 0.85f, h * 0.7f)
        }
        val up = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, h * 0.7f)
            cubicTo(w * 0.45f, h * 0.7f, w * 0.5f, h * 0.3f, w * 0.85f, h * 0.3f)
        }
        drawPath(down, color, style = style)
        drawPath(up, color, style = style)
        listOf(h * 0.3f, h * 0.7f).forEach { y ->
            drawLine(color, Offset(w * 0.85f, y), Offset(w * 0.72f, y - h * 0.12f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.85f, y), Offset(w * 0.72f, y + h * 0.12f), stroke, StrokeCap.Round)
        }
    }
}

/**
 * A moment on the welcome screen's thread. With [glow], today's light: two soft see-through layers
 * of its colour around the dot (the same treatment as the app icon's glow), not a blur.
 */
@Composable
fun ThreadDot(color: Color, glow: Boolean, modifier: Modifier = Modifier.size(28.dp)) {
    Canvas(modifier) {
        val centre = Offset(size.width / 2, size.height / 2)
        val outer = size.minDimension / 2
        if (glow) {
            drawCircle(color.copy(alpha = 0.14f), radius = outer, center = centre)
            drawCircle(color.copy(alpha = 0.26f), radius = outer * 0.6f, center = centre)
            drawCircle(color, radius = outer * 0.28f, center = centre)
        } else {
            drawCircle(color, radius = outer * 0.36f, center = centre)
        }
    }
}

/** A small line icon for the privacy rows: a crossed-out signal, a crossed-out person, or a tag. */
@Composable
fun PrivacyGlyph(kind: PrivacyGlyphKind, color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val w = size.width
        val h = size.height
        val style = Stroke(stroke, cap = StrokeCap.Round)
        when (kind) {
            PrivacyGlyphKind.NO_INTERNET -> {
                listOf(0.42f, 0.28f).forEach { r ->
                    drawArc(color, 200f, 140f, false, Offset(w / 2 - w * r, h * 0.62f - h * r), androidx.compose.ui.geometry.Size(w * r * 2, h * r * 2), style = style)
                }
                drawCircle(color, radius = stroke, center = Offset(w / 2, h * 0.68f))
            }
            PrivacyGlyphKind.NO_ACCOUNT -> {
                drawCircle(color, radius = w * 0.16f, center = Offset(w / 2, h * 0.34f), style = style)
                drawArc(color, 180f, 180f, false, Offset(w * 0.22f, h * 0.6f), androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.5f), style = style)
            }
            PrivacyGlyphKind.OPEN_SOURCE -> {
                // "</>": the code is open for anyone to read.
                val u = w / 24f
                val join = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                fun chevron(x0: Float, x1: Float) = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x0 * u, 9 * u)
                    lineTo(x1 * u, 12 * u)
                    lineTo(x0 * u, 15 * u)
                }
                drawPath(chevron(8f, 4f), color, style = join)
                drawPath(chevron(16f, 20f), color, style = join)
                drawLine(color, Offset(13.5f * u, 6 * u), Offset(10.5f * u, 18 * u), stroke, StrokeCap.Round)
            }
        }
        // Internet and accounts are things the app doesn't do, so they're crossed out.
        if (kind != PrivacyGlyphKind.OPEN_SOURCE) {
            drawLine(color, Offset(w * 0.125f, h * 0.125f), Offset(w * 0.875f, h * 0.875f), stroke, StrokeCap.Round)
        }
    }
}

/** Which privacy row a [PrivacyGlyph] is for. */
enum class PrivacyGlyphKind { NO_INTERNET, NO_ACCOUNT, OPEN_SOURCE }

/** Outline icons for onboarding's "helps you hold on" steps. */
enum class StepGlyphKind { BOOKMARK, SPARKLE, BELL }

/** An outline step icon: 20 dp, 1.9 dp stroke, in [color]. Decorative. */
@Composable
fun StepGlyph(kind: StepGlyphKind, color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val path = androidx.compose.ui.graphics.Path()
        when (kind) {
            StepGlyphKind.BOOKMARK -> path.apply {
                moveTo(w * 0.25f, h * 0.12f)
                lineTo(w * 0.75f, h * 0.12f)
                lineTo(w * 0.75f, h * 0.9f)
                lineTo(w * 0.5f, h * 0.7f)
                lineTo(w * 0.25f, h * 0.9f)
                close()
            }
            StepGlyphKind.SPARKLE -> path.apply {
                // A four-pointed star with softly curved sides.
                moveTo(w * 0.5f, h * 0.08f)
                quadraticTo(w * 0.56f, h * 0.44f, w * 0.92f, h * 0.5f)
                quadraticTo(w * 0.56f, h * 0.56f, w * 0.5f, h * 0.92f)
                quadraticTo(w * 0.44f, h * 0.56f, w * 0.08f, h * 0.5f)
                quadraticTo(w * 0.44f, h * 0.44f, w * 0.5f, h * 0.08f)
                close()
            }
            StepGlyphKind.BELL -> {
                path.apply {
                    moveTo(w * 0.2f, h * 0.72f)
                    lineTo(w * 0.8f, h * 0.72f)
                    cubicTo(w * 0.72f, h * 0.62f, w * 0.72f, h * 0.5f, w * 0.72f, h * 0.42f)
                    cubicTo(w * 0.72f, h * 0.26f, w * 0.62f, h * 0.16f, w * 0.5f, h * 0.16f)
                    cubicTo(w * 0.38f, h * 0.16f, w * 0.28f, h * 0.26f, w * 0.28f, h * 0.42f)
                    cubicTo(w * 0.28f, h * 0.5f, w * 0.28f, h * 0.62f, w * 0.2f, h * 0.72f)
                    close()
                }
                // The clapper.
                drawArc(
                    color, 20f, 140f, false,
                    Offset(w * 0.4f, h * 0.7f), androidx.compose.ui.geometry.Size(w * 0.2f, h * 0.16f),
                    style = style,
                )
            }
        }
        drawPath(path, color, style = style)
    }
}
