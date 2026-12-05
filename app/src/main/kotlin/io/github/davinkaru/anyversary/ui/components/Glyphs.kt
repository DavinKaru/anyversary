package io.github.davinkaru.anyversary.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// Small hand-drawn glyphs, so the app needs no icon library.

/** A clock face with an anticlockwise arrow: the time machine. */
@Composable
fun TimeMachineGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val stroke = 1.75.dp.toPx()
        val radius = size.minDimension / 2 - stroke * 1.5f
        val gapStart = 200f
        val gapEnd = 250f

        // Face, with a gap at the upper left where the arrow points.
        drawArc(
            color = color,
            startAngle = gapEnd,
            sweepAngle = 360f - (gapEnd - gapStart),
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )

        // Arrowhead at the gap, pointing anticlockwise (back in time).
        val angle = Math.toRadians(gapEnd.toDouble())
        val tip = Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
        val direction = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
        val normal = Offset(-direction.y, direction.x)
        val wing = 3.5.dp.toPx()
        drawLine(color, tip, tip - direction * wing + normal * wing, stroke, StrokeCap.Round)
        drawLine(color, tip, tip - direction * wing - normal * wing, stroke, StrokeCap.Round)

        // Hands.
        drawLine(color, center, center + Offset(0f, -radius * 0.55f), stroke, StrokeCap.Round)
        drawLine(color, center, center + Offset(radius * 0.4f, radius * 0.25f), stroke, StrokeCap.Round)
    }
}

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
