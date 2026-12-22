/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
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
import io.github.davinkaru.anyversary.ui.theme.IllustrationPlayback
import io.github.davinkaru.anyversary.ui.theme.LocalIllustrationPlayback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.math.min

/**
 * Draws illustration [id] at any size, coloured from [colour] in [mode] (art/README.md).
 *
 * How it moves follows [LocalIllustrationPlayback]: Gentle (the default) plays the motion twice when
 * the illustration appears, but never for more than five seconds, then rests on its still frame, and
 * a tap replays it the same way; Follow my phone loops; Still never moves, nor does anything when the phone asks for reduced motion. Set [still]
 * for an illustration that must never move whatever the setting (remembrance). Quiet illustrations
 * have no motion to play.
 *
 * A tap that replays the motion isn't consumed, so a card the illustration sits on still gets it.
 * Draws nothing until the illustration data has loaded (the app preloads it at launch), or if [id]
 * is unknown.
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
    PlayedIllustration(id, colour, modifier, mode, still, contentDescription)
}

/**
 * Illustration [id] as it sits on the moment card: in the card's art box ([cardArtBox]), placed as
 * chosen for it (art/motifs.json `card`: its size, offset, tilt and mirroring), so it shows at its
 * best and nothing that matters is cut. Plays like [Illustration].
 *
 * Put it in the card's top-right corner, sized to the art box, and let the card clip it: the
 * drawing may run past the box's top and right edges (the card's own), never past its left or
 * bottom (the text's side). An illustration without a placement is fitted in the box.
 *
 * It is drawn as an [Illustration] fitted in a square ([CardSquare]) laid out in the box, turned
 * and mirrored as placed; [square] goes on that square before it turns, as on a tile, so the
 * illustration can travel between a tile and the card as one square.
 */
@Composable
fun CardIllustration(
    id: String,
    colour: Color,
    modifier: Modifier = Modifier,
    mode: IllustrationMode = IllustrationMode.NORMAL,
    still: Boolean = false,
    contentDescription: String? = null,
    square: Modifier = Modifier,
) {
    val drawings by produceState<Map<String, Drawing>?>(initialValue = IllustrationLibrary.loadedOrNull()) {
        value = IllustrationLibrary.load()
    }
    val place = drawings?.get(id)?.card?.square
    Box(modifier) {
        val placed = if (place == null) {
            Modifier.fillMaxSize().then(square)
        } else {
            // The square may be larger than the box (most are): unbounded, so it keeps its size.
            Modifier
                .offset(place.left.dp, place.top.dp)
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(place.side.dp)
                .then(square)
                .graphicsLayer {
                    rotationZ = place.rotation
                    scaleX = if (place.mirrored) -1f else 1f
                }
        }
        PlayedIllustration(id, colour, placed, mode, still, contentDescription)
    }
}

/**
 * The moment card's art box, once the illustration data has loaded (the app preloads it at
 * launch): the size to give [CardIllustration], and the space the card's text keeps clear of.
 */
fun cardArtBox(): CardArtBox? = IllustrationLibrary.loadedSetOrNull()?.cardBox

/**
 * Illustration [id]'s must-show area as it lands in the card's art box: its four corners in box dp,
 * for drawing an outline when reviewing placements. Null until the data has loaded, or for an
 * illustration without a placement.
 */
internal fun cardPlacementOutline(id: String): List<Offset>? {
    val placement = IllustrationLibrary.loadedOrNull()?.get(id)?.card ?: return null
    val keep = placement.keep
    return listOf(keep.topLeft, keep.topRight, keep.bottomRight, keep.bottomLeft).map { placement.matrix.map(it) }
}

@Composable
private fun PlayedIllustration(
    id: String,
    colour: Color,
    modifier: Modifier,
    mode: IllustrationMode,
    still: Boolean,
    contentDescription: String?,
) {
    val drawings by produceState<Map<String, Drawing>?>(initialValue = IllustrationLibrary.loadedOrNull()) {
        value = IllustrationLibrary.load()
    }
    val drawing = drawings?.get(id)
    val palette = remember(colour, mode) { IllustrationPalette.of(colour, mode) }
    val playback = if (drawing == null || !drawing.animated || still) IllustrationPlayback.STILL else LocalIllustrationPlayback.current

    // Seconds into the motion and how much of it shows (1 full, 0 the still frame); read only while
    // drawing, so each frame redraws the canvas without recomposing.
    val clock = remember { mutableFloatStateOf(0f) }
    val weight = remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(false) }
    var plays by remember(id) { mutableIntStateOf(GentlePlayback.PLAYS_ON_APPEAR) }
    var taps by remember(id) { mutableIntStateOf(0) }

    LaunchedEffect(drawing, playback, taps) {
        when (playback) {
            IllustrationPlayback.STILL -> playing = false
            IllustrationPlayback.LOOP -> {
                playing = true
                weight.floatValue = 1f
                val start = withFrameNanos { it }
                while (true) {
                    withFrameNanos { now -> clock.floatValue = (now - start) / NANOS_PER_SECOND }
                }
            }
            IllustrationPlayback.GENTLE -> {
                val total = GentlePlayback.seconds(drawing!!, plays)
                playing = true
                val start = withFrameNanos { it }
                var elapsed = 0f
                while (elapsed < total) {
                    withFrameNanos { now ->
                        elapsed = (now - start) / NANOS_PER_SECOND
                        clock.floatValue = elapsed
                        weight.floatValue = GentlePlayback.weight(elapsed, total)
                    }
                }
                playing = false
            }
        }
    }

    val replay = if (playback == IllustrationPlayback.GENTLE) {
        Modifier.pointerInput(id) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                // Not consumed, so whatever the illustration sits on still gets the tap.
                if (waitForUpOrCancellation() != null && !playing) {
                    plays = GentlePlayback.PLAYS_ON_TAP
                    taps++
                }
            }
        }
    } else {
        Modifier
    }
    val semantics = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Canvas(modifier.then(semantics).then(replay)) {
        if (drawing != null) {
            val seconds = if (playing) clock.floatValue else null
            val shown = if (playing) weight.floatValue else 0f
            drawIllustration(drawing, palette, seconds, shown)
        }
    }
}

/**
 * Draws [drawing] fitted and centred in the current size. [seconds] is where the motion is, or
 * null for the still frame (all motion at rest); [weight] blends the motion with the still frame
 * (1 full motion, 0 at rest), so Gentle motion eases in and settles.
 */
internal fun DrawScope.drawIllustration(drawing: Drawing, palette: IllustrationPalette, seconds: Float?, weight: Float = 1f) {
    val fit = min(size.width / drawing.width, size.height / drawing.height)
    val dx = (size.width - drawing.width * fit) / 2
    val dy = (size.height - drawing.height * fit) / 2
    withTransform({
        translate(dx, dy)
        scale(fit, fit, pivot = Offset.Zero)
    }) {
        drawing.parts.forEach { drawPart(it, palette, seconds, weight, 1f) }
    }
}

private fun DrawScope.drawPart(part: Part, palette: IllustrationPalette, seconds: Float?, weight: Float, inheritedAlpha: Float) {
    val motion = part.motion
    val pose = if (motion != null && seconds != null) motion.pose(seconds).towardsRest(weight, motion.primitive.stillAlpha) else null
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
            clipPath(clip) { drawContent(part, palette, seconds, weight, inheritedAlpha, alpha) }
        } else {
            drawContent(part, palette, seconds, weight, inheritedAlpha, alpha)
        }
    }
}

private fun DrawScope.drawContent(part: Part, palette: IllustrationPalette, seconds: Float?, weight: Float, inheritedAlpha: Float, alpha: Float) {
    when (part) {
        is Shape -> drawShape(part, palette, inheritedAlpha * alpha)
        is Group -> if (alpha < 1f) {
            // A group fades as one, like CSS opacity: draw it into a layer, then blend the layer.
            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(-LAYER, -LAYER, LAYER, LAYER), Paint().apply { this.alpha = alpha })
            part.parts.forEach { drawPart(it, palette, seconds, weight, inheritedAlpha) }
            canvas.restore()
        } else {
            part.parts.forEach { drawPart(it, palette, seconds, weight, inheritedAlpha) }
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

private const val NANOS_PER_SECOND = 1_000_000_000f

/**
 * Reads the illustration data now, so the first screen never shows an illustration blank. Each
 * platform calls it as the app starts; [App][io.github.davinkaru.anyversary.App] waits for it before
 * its first screen. Safe to call more than once.
 */
suspend fun preloadIllustrations() {
    IllustrationLibrary.load()
}

/** Whether the illustration data has been read. */
fun illustrationsLoaded(): Boolean = IllustrationLibrary.loadedOrNull() != null

/** The converted illustrations, read from resources once per app run. */
internal object IllustrationLibrary {
    private val mutex = Mutex()
    private var loaded: IllustrationSet? = null

    fun loadedOrNull(): Map<String, Drawing>? = loaded?.drawings

    fun loadedSetOrNull(): IllustrationSet? = loaded

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): Map<String, Drawing> = (loaded ?: mutex.withLock {
        loaded ?: withContext(Dispatchers.Default) {
            IllustrationDataReader.read(Res.readBytes("files/illustrations.txt").decodeToString())
        }.also { loaded = it }
    }).drawings
}
