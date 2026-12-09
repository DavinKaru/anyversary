/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerCompositingStrategy

/**
 * Where the frosted bars sit over a scrolling page, in pixels from the page's top: the header ends
 * at [headerBottom], the fog starts at [fogTop]. Set by the bars as they're measured.
 */
@Stable
class FrostedBars {
    var headerBottom by mutableFloatStateOf(0f)
    var fogTop by mutableFloatStateOf(Float.MAX_VALUE)

    /** The page's own height, so the room the fog takes can be worked out. */
    var pageHeight by mutableFloatStateOf(0f)

    /** Where the page is laid out, to place [panes] on it. Set by [frostedBackdrop]. */
    internal var page: LayoutCoordinates? = null

    /** Glass floating above the bars (such as "Back to today"): the page shows blurred beneath each. */
    val panes = mutableStateListOf<FrostedPane>()
}

/**
 * A piece of glass floating over the page, above the bars: a rounded outline with the page blurred
 * beneath it. Drawn by [frostedBackdrop] at [alpha], so it can fade in and out with what sits on it.
 */
@Stable
class FrostedPane(val cornerRadius: Dp) {
    /** The outline, in the page's own coordinates; null until it's placed. */
    var bounds by mutableStateOf<Rect?>(null)
    var alpha by mutableFloatStateOf(1f)

    /** Places the pane where [coordinates] are, on the page under [bars]. */
    fun place(bars: FrostedBars, coordinates: LayoutCoordinates) {
        val page = bars.page?.takeIf { it.isAttached } ?: return
        if (coordinates.isAttached) bounds = page.localBoundingBoxOf(coordinates, clipBounds = false)
    }
}

@Composable
fun rememberFrostedBars(): FrostedBars = remember { FrostedBars() }

/**
 * Draws the page between the bars as usual and a blurred copy of it under the header and under
 * the fog, so the bars drawn on top look like frosted glass with the page scrolling beneath. The
 * sharp page is never drawn under the header, and under the fog it fades out as the blur fades in
 * from clear at the fog's top edge: the page has no background of its own, so a sharp page drawn
 * beneath its see-through blurred copy would show straight through the glass. Where the platform
 * can't blur (Android before 12), the copy is sharp and the bars' own tint does the work.
 *
 * Each copy is recorded straight from the page at its full size and only cut to its bar as it's
 * drawn. Copies recorded from another copy, at a bar's own size and shifted into place, came out
 * blank on iOS.
 */
fun Modifier.frostedBackdrop(bars: FrostedBars): Modifier = composed {
    val header = rememberGraphicsLayer()
    val fog = rememberGraphicsLayer()
    val sharpFog = rememberGraphicsLayer()
    val glass = rememberGraphicsLayer()
    onGloballyPositioned { bars.page = it }.drawWithContent {
        val headerBottom = bars.headerBottom.coerceIn(0f, size.height)
        val fogTop = bars.fogTop.coerceIn(headerBottom, size.height)
        // The fog's mask over the whole page: nothing above the fog, clear at its top edge, whole
        // from 55% of the way down.
        val fogMask = Brush.verticalGradient(
            0f to Color.Transparent,
            0.55f to Color.Black,
            1f to Color.Black,
            startY = fogTop,
            endY = size.height,
        )

        val underFog = fogTop < size.height
        if (underFog) {
            // Under the fog: the page fading out...
            sharpFog.compositingStrategy = LayerCompositingStrategy.Offscreen
            sharpFog.record {
                this@drawWithContent.drawContent()
                drawRect(fogMask, blendMode = BlendMode.DstOut)
            }
            // ...as its blurred copy fades in.
            fog.compositingStrategy = LayerCompositingStrategy.Offscreen
            fog.renderEffect = BlurEffect(FOG_BLUR.toPx(), FOG_BLUR.toPx(), TileMode.Clamp)
            fog.record {
                this@drawWithContent.drawContent()
                drawRect(fogMask, blendMode = BlendMode.DstIn)
            }
        }
        if (headerBottom > 0f) {
            header.renderEffect = BlurEffect(BLUR.toPx(), BLUR.toPx(), TileMode.Clamp)
            header.record { this@drawWithContent.drawContent() }
        }

        // The page with its bars: itself between them, the fog's fade below, the header's blur above.
        fun backdrop() {
            clipRect(top = headerBottom, bottom = fogTop) { this@drawWithContent.drawContent() }
            if (underFog) {
                clipRect(top = fogTop) { drawLayer(sharpFog) }
                clipRect(top = fogTop) { drawLayer(fog) }
            }
            if (headerBottom > 0f) clipRect(bottom = headerBottom) { drawLayer(header) }
        }

        // Under each floating pane, only the page blurred: the sharp page is cut out there, or it
        // would show through the pane's tint. As a pane fades, the two cross-fade.
        val panes = bars.panes.mapNotNull { pane ->
            val area = pane.bounds ?: return@mapNotNull null
            if (pane.alpha <= 0f) return@mapNotNull null
            Triple(pane, area, Path().apply { addRoundRect(RoundRect(area, CornerRadius(pane.cornerRadius.toPx()))) })
        }
        if (panes.isEmpty()) {
            backdrop()
        } else {
            glass.renderEffect = BlurEffect(BLUR.toPx(), BLUR.toPx(), TileMode.Clamp)
            glass.record { this@drawWithContent.drawContent() }
            val cut = Path().apply { panes.forEach { (_, _, outline) -> addPath(outline) } }
            clipPath(cut, ClipOp.Difference) { backdrop() }
            panes.forEach { (pane, area, outline) ->
                clipPath(outline) {
                    if (pane.alpha < 1f) faded(area, 1f - pane.alpha) { backdrop() }
                    faded(area, pane.alpha) { drawLayer(glass) }
                }
            }
        }
    }
}

/** Draws [draw] at [alpha], within [area]. */
private inline fun DrawScope.faded(area: Rect, alpha: Float, draw: () -> Unit) {
    drawIntoCanvas { it.saveLayer(area, Paint().apply { this.alpha = alpha }) }
    draw()
    drawIntoCanvas { it.restore() }
}

/** The header's blur, strong, and the fog's, softer. */
private val BLUR = 22.dp
private val FOG_BLUR = 14.dp

/**
 * Fades a scrolling page toward the bars and fully beneath them: transparent at the screen's top
 * edge, 80% at the header's edge, whole a little further in, and the same toward the fog. Nothing
 * visible between the bars drops below 80%, so it all stays readable.
 */
fun Modifier.edgeFade(bars: FrostedBars): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val height = size.height
        if (height <= 0f) return@drawWithContent
        val head = (bars.headerBottom / height).coerceIn(0.01f, 0.45f)
        val foot = (bars.fogTop / height).coerceIn(0.55f, 0.99f)
        val gap = 0.12f
        val inTop = (head + gap).coerceAtMost((head + foot) / 2)
        val inBottom = (foot - gap).coerceAtLeast(inTop)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                head to Color.Black.copy(alpha = 0.8f),
                inTop to Color.Black,
                inBottom to Color.Black,
                foot to Color.Black.copy(alpha = 0.8f),
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
