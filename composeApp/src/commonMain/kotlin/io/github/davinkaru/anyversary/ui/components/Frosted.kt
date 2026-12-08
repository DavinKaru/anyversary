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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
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
 */
fun Modifier.frostedBackdrop(bars: FrostedBars): Modifier = composed {
    val page = rememberGraphicsLayer()
    val header = rememberGraphicsLayer()
    val fog = rememberGraphicsLayer()
    val fogMasked = rememberGraphicsLayer()
    val sharpFog = rememberGraphicsLayer()
    drawWithContent {
        val blur = BlurEffect(BLUR.toPx(), BLUR.toPx(), TileMode.Clamp)
        val fogBlur = BlurEffect(FOG_BLUR.toPx(), FOG_BLUR.toPx(), TileMode.Clamp)
        page.record { this@drawWithContent.drawContent() }

        val width = size.width.roundToInt()
        val headerHeight = bars.headerBottom.roundToInt().coerceIn(0, size.height.roundToInt())
        val fogTop = bars.fogTop.coerceIn(headerHeight.toFloat(), size.height)
        val fogHeight = (size.height - fogTop).roundToInt()
        // The fog's mask: clear at its top edge, whole from 55% down.
        val fogMask = Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Black, 1f to Color.Black)

        // Between the bars: the page itself.
        clipRect(top = headerHeight.toFloat(), bottom = fogTop) { drawLayer(page) }

        // Under the fog: the page fading out as its blurred copy fades in.
        if (fogHeight > 0 && width > 0) {
            sharpFog.clip = true
            sharpFog.compositingStrategy = LayerCompositingStrategy.Offscreen
            sharpFog.record(IntSize(width, fogHeight)) {
                translate(top = -fogTop) { drawLayer(page) }
                drawRect(fogMask, blendMode = BlendMode.DstOut)
            }
            translate(top = fogTop) { drawLayer(sharpFog) }
        }

        if (headerHeight > 0 && width > 0) {
            header.clip = true
            header.renderEffect = blur
            header.record(IntSize(width, headerHeight)) { drawLayer(page) }
            drawLayer(header)
        }

        if (fogHeight > 0 && width > 0) {
            fog.clip = true
            fog.renderEffect = fogBlur
            fog.record(IntSize(width, fogHeight)) { translate(top = -fogTop) { drawLayer(page) } }
            fogMasked.clip = true
            fogMasked.compositingStrategy = LayerCompositingStrategy.Offscreen
            fogMasked.record(IntSize(width, fogHeight)) {
                drawLayer(fog)
                drawRect(fogMask, blendMode = BlendMode.DstIn)
            }
            translate(top = fogTop) { drawLayer(fogMasked) }
        }
    }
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
