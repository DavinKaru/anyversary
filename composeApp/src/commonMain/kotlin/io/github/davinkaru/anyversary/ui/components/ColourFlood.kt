/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import kotlin.math.max
import kotlin.math.sqrt

/** How long the new colour takes to fill the page. */
const val COLOUR_FLOOD_MILLIS: Int = 520

/**
 * A page's background that floods in a new colour from the swatch that was tapped: a circle of the
 * new colour grows from the swatch until it covers the page. A colour that changes any other way
 * (a new step, a different kind) changes at once, and so does every change when nothing may move.
 */
@Stable
class ColourFlood internal constructor(initial: Color) {
    internal var base by mutableStateOf(initial)
    internal var incoming by mutableStateOf<Color?>(null)
    internal var origin by mutableStateOf(Offset.Zero)
    internal val radius = Animatable(0f)
    internal var page = Rect.Zero

    /** Where the next colour change was tapped, in root coordinates; a [Swatch] sets it. */
    var from: Offset? = null

    /** How far the circle has to grow from [at] to cover every corner of the page. */
    internal fun reach(at: Offset): Float = listOf(page.topLeft, page.topRight, page.bottomLeft, page.bottomRight)
        .fold(0f) { far, corner -> max(far, (corner - at).let { sqrt(it.x * it.x + it.y * it.y) }) }
}

/** Remembers a [ColourFlood] that follows [colour], flooding when a swatch set where it came from. */
@Composable
fun rememberColourFlood(colour: Color): ColourFlood {
    val flood = remember { ColourFlood(colour) }
    val still = LocalReducedMotion.current
    LaunchedEffect(colour) {
        val from = flood.from.also { flood.from = null }
        if (colour == flood.base && flood.incoming == null) return@LaunchedEffect
        if (from == null || still) {
            flood.base = colour
            flood.incoming = null
            return@LaunchedEffect
        }
        // A flood still running is overtaken: its colour becomes the page, and the new one floods over it.
        flood.incoming?.let { flood.base = it }
        flood.incoming = colour
        flood.origin = from
        flood.radius.snapTo(0f)
        flood.radius.animateTo(flood.reach(from), tween(COLOUR_FLOOD_MILLIS, easing = FastOutSlowInEasing))
        flood.base = colour
        flood.incoming = null
    }
    return flood
}

/** Paints the page's background from [flood]: the current colour, and the new one as it floods in. */
fun Modifier.floodBackground(flood: ColourFlood): Modifier = composed {
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    onGloballyPositioned { coordinates ->
        topLeft = coordinates.positionInRoot()
        flood.page = Rect(topLeft, coordinates.size.toSize())
    }.drawBehind {
        drawRect(flood.base)
        flood.incoming?.let { colour -> drawCircle(colour, flood.radius.value, flood.origin - topLeft) }
    }
}
