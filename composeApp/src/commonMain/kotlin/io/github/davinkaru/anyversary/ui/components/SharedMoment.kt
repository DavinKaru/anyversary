/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion

/** The app root's shared transition, so a moment's parts can travel between screens; null in previews. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** The screen change the current screen is part of, as it comes in or goes. */
val LocalScreenTransitionScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** The parts of a moment that travel from home into its card, and back. */
enum class MomentPart { TITLE, NUMBER, ILLUSTRATION }

/**
 * Marks this as [part] of the moment [id], so that opening the moment carries it from where it was
 * tapped to its place on the moment's card: the number grows into the card's number, the title
 * moves up to the card's title. Only one of each may be [enabled] on a screen at once (the tapped
 * timeline row, the tab showing, the card on show). Nothing travels when nothing may move.
 *
 * With [clipTo], the part is cropped by its card while it travels, as it is at rest: an
 * illustration bleeds off its card's edge, and without this it would show whole until the move
 * ended. When both ends crop it (the moment's card and its tile), the crop moves from one card's
 * outline to the other's as the part travels, so it fits whichever card it's nearer, either way.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedMomentPart(id: MomentId, part: MomentPart, enabled: Boolean = true, clipTo: CardClip? = null): Modifier = composed {
    val shared = LocalSharedTransitionScope.current
    val screen = LocalScreenTransitionScope.current
    val key = "moment-${id.value}-${part.name}"
    val cardOverlayClip = remember(clipTo, key) { clipTo?.let { CardOverlayClip(key) } }
    if (!enabled || shared == null || screen == null || LocalReducedMotion.current) {
        Modifier
    } else {
        if (clipTo != null) {
            DisposableEffect(key, clipTo) {
                SharedCrops.add(key, clipTo)
                onDispose { SharedCrops.remove(key, clipTo) }
            }
        }
        with(shared) {
            // Where the part comes to rest in its card, from the lookahead pass (where things will
            // land), not where the move has it now: the measure of how far it has travelled.
            val resting = if (clipTo == null) Modifier else Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val lookingAhead = isLookingAhead
                layout(placeable.width, placeable.height) {
                    val here = coordinates
                    if (!lookingAhead && here != null) {
                        val topLeft = lookaheadScopeCoordinates.localLookaheadPositionOf(here)
                        clipTo.part = Rect(topLeft, Size(placeable.width.toFloat(), placeable.height.toFloat()))
                    }
                    placeable.place(0, 0)
                }
            }
            val state = rememberSharedContentState(key)
            // Scaled rather than re-laid out, so text grows and shrinks instead of re-wrapping.
            val resize = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.CenterStart)
            if (cardOverlayClip != null) {
                resting.sharedBounds(state, screen, resizeMode = resize, clipInOverlayDuringTransition = cardOverlayClip)
            } else {
                Modifier.sharedBounds(state, screen, resizeMode = resize)
            }
        }
    }
}

/**
 * A card's outline on screen (set as it's laid out) and its corner radius, for [sharedMomentPart],
 * and where the part it crops rests in it.
 */
@Stable
class CardClip(val cornerRadius: Dp) {
    var bounds by mutableStateOf<Rect?>(null)

    /** Set as it's placed and read as it's drawn, so not observed: nothing needs redrawing for it. */
    internal var part: Rect? = null
}

/** The cards cropping each travelling part, by its key: the one it leaves and the one it goes to. */
private object SharedCrops {
    private val crops = mutableMapOf<String, MutableList<CardClip>>()

    fun add(key: String, clip: CardClip) {
        crops.getOrPut(key) { mutableListOf() }.add(clip)
    }

    fun remove(key: String, clip: CardClip) {
        val list = crops[key] ?: return
        list.remove(clip)
        if (list.isEmpty()) crops.remove(key)
    }

    fun placed(key: String): List<CardClip> = crops[key].orEmpty().filter { it.bounds != null && it.part != null }
}

/**
 * Crops a travelling part to its cards' rounded outlines: between the two, by how far the part has
 * travelled from where it rests in one card to where it rests in the other; to the one card when
 * only one crops it. Nothing is cropped before a card is placed.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class CardOverlayClip(private val key: String) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? {
        val cards = SharedCrops.placed(key)
        val from = cards.getOrNull(0) ?: return null
        val to = cards.getOrNull(1)
        val fromArea = from.bounds ?: return null
        val fromRadius = with(density) { from.cornerRadius.toPx() }
        val (area, radius) = if (to == null) {
            fromArea to fromRadius
        } else {
            val t = travelled(from.part!!, to.part!!, bounds)
            val toRadius = with(density) { to.cornerRadius.toPx() }
            lerp(fromArea, to.bounds!!, t) to fromRadius + (toRadius - fromRadius) * t
        }
        return Path().apply { addRoundRect(RoundRect(area, CornerRadius(radius))) }
    }
}

/** How far [now] has moved from [from] towards [to], 0 to 1, by their centres. */
private fun travelled(from: Rect, to: Rect, now: Rect): Float {
    val way = to.center - from.center
    val length = way.x * way.x + way.y * way.y
    if (length == 0f) return 0f
    val gone = now.center - from.center
    return ((gone.x * way.x + gone.y * way.y) / length).coerceIn(0f, 1f)
}
