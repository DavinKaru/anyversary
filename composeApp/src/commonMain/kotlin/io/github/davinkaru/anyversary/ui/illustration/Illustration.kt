/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.math.min

/**
 * Draws illustration [id] at any size, coloured from [colour] in [mode] (art/README.md). It plays
 * its motion unless [still] is set or the person has asked for reduced motion (Android's "Remove
 * animations", iOS's "Reduce Motion"); quiet illustrations have no motion to play.
 *
 * Draws nothing until the illustration data has loaded (once per app run), or if [id] is unknown.
 */
@Composable
fun Illustration(
    id: String,
    colour: Color,
    modifier: Modifier = Modifier,
    mode: IllustrationMode = IllustrationMode.NORMAL,
    still: Boolean = false,
    contentDescription: String? = null,
) {
    val drawings by produceState<Map<String, Drawing>?>(initialValue = IllustrationLibrary.loadedOrNull()) {
        value = IllustrationLibrary.load()
    }
    val drawing = drawings?.get(id)
    val palette = remember(colour, mode) { IllustrationPalette.of(colour, mode) }
    val moving = drawing != null && drawing.animated && !still && !LocalReducedMotion.current

    // Seconds since this illustration started moving; read only while drawing, so each frame
    // redraws the canvas without recomposing.
    val clock = remember { mutableFloatStateOf(0f) }
    if (moving) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it }
            while (true) {
                withFrameNanos { now -> clock.floatValue = (now - start) / 1_000_000_000f }
            }
        }
    }

    val semantics = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Canvas(modifier.then(semantics)) {
        if (drawing != null) drawIllustration(drawing, palette, if (moving) clock.floatValue else null)
    }
}

/**
 * Draws [drawing] fitted and centred in the current size. [seconds] is where the motion is, or
 * null for the still frame (all motion at rest).
 */
internal fun DrawScope.drawIllustration(drawing: Drawing, palette: IllustrationPalette, seconds: Float?) {
    val fit = min(size.width / drawing.width, size.height / drawing.height)
    val dx = (size.width - drawing.width * fit) / 2
    val dy = (size.height - drawing.height * fit) / 2
    withTransform({
        translate(dx, dy)
        scale(fit, fit, pivot = Offset.Zero)
    }) {
        drawing.parts.forEach { drawPart(it, palette, seconds, 1f) }
    }
}

private fun DrawScope.drawPart(part: Part, palette: IllustrationPalette, seconds: Float?, inheritedAlpha: Float) {
    val motion = part.motion
    val pose = if (motion != null && seconds != null) motion.pose(seconds) else null
    val alpha = when {
        pose != null -> pose.alpha
        motion != null -> motion.primitive.stillAlpha
        else -> 1f
    }
    withTransform({
        part.matrix?.let { transform(it) }
        if (pose != null && motion != null) {
            // CSS: translate(pivot) · the primitive's functions, in their written order · translate(−pivot).
            translate(motion.pivotX, motion.pivotY)
            when (motion.primitive.order) {
                TransformOrder.TRANSLATE_ROTATE -> {
                    translate(pose.translateX, pose.translateY)
                    rotate(pose.rotate, pivot = Offset.Zero)
                }
                TransformOrder.TRANSLATE_SCALE -> {
                    translate(pose.translateX, pose.translateY)
                    scale(pose.scaleX, pose.scaleY, pivot = Offset.Zero)
                }
                TransformOrder.SCALE_ROTATE -> {
                    scale(pose.scaleX, pose.scaleY, pivot = Offset.Zero)
                    rotate(pose.rotate, pivot = Offset.Zero)
                }
            }
            translate(-motion.pivotX, -motion.pivotY)
        }
    }) {
        val clip = part.clip
        if (clip != null) {
            clipPath(clip) { drawContent(part, palette, seconds, inheritedAlpha, alpha) }
        } else {
            drawContent(part, palette, seconds, inheritedAlpha, alpha)
        }
    }
}

private fun DrawScope.drawContent(part: Part, palette: IllustrationPalette, seconds: Float?, inheritedAlpha: Float, alpha: Float) {
    when (part) {
        is Shape -> drawShape(part, palette, inheritedAlpha * alpha)
        is Group -> if (alpha < 1f) {
            // A group fades as one, like CSS opacity: draw it into a layer, then blend the layer.
            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(-LAYER, -LAYER, LAYER, LAYER), Paint().apply { this.alpha = alpha })
            part.parts.forEach { drawPart(it, palette, seconds, inheritedAlpha) }
            canvas.restore()
        } else {
            part.parts.forEach { drawPart(it, palette, seconds, inheritedAlpha) }
        }
    }
}

private fun DrawScope.drawShape(shape: Shape, palette: IllustrationPalette, alpha: Float) {
    shape.fill?.let { drawPath(shape.path, palette.color(it), alpha = (shape.fillAlpha * alpha).coerceIn(0f, 1f), style = Fill) }
    shape.stroke?.let {
        drawPath(
            shape.path,
            palette.color(it),
            alpha = (shape.strokeAlpha * alpha).coerceIn(0f, 1f),
            style = Stroke(
                width = shape.strokeWidth,
                cap = shape.cap,
                join = shape.join,
                pathEffect = shape.dash?.let { dash -> PathEffect.dashPathEffect(dash) },
            ),
        )
    }
}

private fun IllustrationPalette.color(ink: Ink): Color = when (ink) {
    Ink.Slot.KEY -> key
    Ink.Slot.DEEPER -> deeper
    Ink.Slot.LIGHTER -> lighter
    Ink.Slot.CREAM -> cream
    Ink.Slot.DARK -> dark
    is Ink.Fixed -> ink.color
}

/** Big enough to hold any part of a drawing, in drawing units. */
private const val LAYER = 10_000f

/** The converted illustrations, read from resources once per app run. */
internal object IllustrationLibrary {
    private val mutex = Mutex()
    private var drawings: Map<String, Drawing>? = null

    fun loadedOrNull(): Map<String, Drawing>? = drawings

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): Map<String, Drawing> = drawings ?: mutex.withLock {
        drawings ?: withContext(Dispatchers.Default) {
            IllustrationDataReader.read(Res.readBytes("files/illustrations.txt").decodeToString())
        }.also { drawings = it }
    }
}
