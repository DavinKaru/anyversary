/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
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
 * tapped to its place on the moment's card: the illustration grows into the card's, and so do the
 * title and number on a card that shows them. A part the card doesn't have fades with its tile. Only
 * one of each may be [enabled] on a screen at once (the tapped timeline row, the tab showing, the
 * card on show). Nothing travels when nothing may move.
 *
 * A part inside a card that grows from its tile ([sharedMomentCard]) is cropped by that growing
 * card. With [clipTo], a part travelling without one (from a timeline row) is cropped by the
 * moment's card instead, as it is at rest: the card's illustration bleeds off its edge, and without
 * this it would show whole until the move ended.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedMomentPart(id: MomentId, part: MomentPart, enabled: Boolean = true, clipTo: CardClip? = null): Modifier = composed {
    val shared = LocalSharedTransitionScope.current
    val screen = LocalScreenTransitionScope.current
    val cardOverlayClip = remember(clipTo) { clipTo?.let(::CardOverlayClip) }
    if (!enabled || shared == null || screen == null || LocalReducedMotion.current) {
        Modifier
    } else {
        with(shared) {
            val state = rememberSharedContentState("moment-${id.value}-${part.name}")
            // Scaled rather than re-laid out, so text grows and shrinks instead of re-wrapping.
            val resize = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.CenterStart)
            if (cardOverlayClip != null) {
                Modifier.sharedBounds(state, screen, resizeMode = resize, clipInOverlayDuringTransition = cardOverlayClip)
            } else {
                Modifier.sharedBounds(state, screen, resizeMode = resize)
            }
        }
    }
}

/**
 * Marks this as the card of the moment [id]: a tile on home and the moment's own card share it, so
 * opening the moment grows the tile into the card and going back shrinks the card into the tile.
 * What each shows cross-fades inside, scaled rather than re-laid out (text never re-wraps), and the
 * growing card's rounded edge, [cornerRadius] at each end, crops everything in it, its parts
 * included. Only one may be [enabled] for a moment on a screen at once. Nothing moves when nothing
 * may move.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedMomentCard(id: MomentId, cornerRadius: Dp, enabled: Boolean = true): Modifier = composed {
    val shared = LocalSharedTransitionScope.current
    val screen = LocalScreenTransitionScope.current
    val key = "moment-${id.value}-CARD"
    val end = remember { GrowingCardEnd(cornerRadius) }
    val clip = remember(key) { GrowingCardClip(key) }
    if (!enabled || shared == null || screen == null || LocalReducedMotion.current) {
        Modifier
    } else {
        DisposableEffect(key, end) {
            GrowingCards.add(key, end)
            onDispose { GrowingCards.remove(key, end) }
        }
        with(shared) {
            // The card's width where it comes to rest (the lookahead pass), to tell how far it has grown.
            val resting = Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                if (isLookingAhead) end.width = placeable.width.toFloat()
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            resting.sharedBounds(
                rememberSharedContentState(key),
                screen,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
                // Growing, the card stays a little ahead of what travels inside it; shrinking, a little
                // behind, so nothing reaches the edge before the card has made room or lands outside it.
                boundsTransform = { initial, target -> if (target.width >= initial.width) GrowCard else ShrinkCard },
                clipInOverlayDuringTransition = clip,
            )
        }
    }
}

/**
 * How fast the card grows and shrinks, against the parts inside it (Compose's default, a spring of
 * medium-low stiffness, no bounce): a stiffer spring when growing keeps it ahead of them throughout,
 * a softer one when shrinking keeps it behind, so it closes onto the tile just after they land.
 */
private val GrowCard = spring(stiffness = 600f, visibilityThreshold = Rect.VisibilityThreshold)
private val ShrinkCard = spring(stiffness = 280f, visibilityThreshold = Rect.VisibilityThreshold)

/** One end of a growing card: its corner radius and the width it rests at. */
private class GrowingCardEnd(val cornerRadius: Dp) {
    /** Set as it's measured and read as it's drawn, so not observed. */
    var width = 0f
}

/** The two ends of each growing card, by its key: the tile and the moment's card. */
private object GrowingCards {
    private val ends = mutableMapOf<String, MutableList<GrowingCardEnd>>()

    fun add(key: String, end: GrowingCardEnd) {
        ends.getOrPut(key) { mutableListOf() }.add(end)
    }

    fun remove(key: String, end: GrowingCardEnd) {
        val list = ends[key] ?: return
        list.remove(end)
        if (list.isEmpty()) ends.remove(key)
    }

    fun measured(key: String): List<GrowingCardEnd> = ends[key].orEmpty().filter { it.width > 0f }
}

/**
 * The growing card's own rounded edge, wherever it is: its corners go from one end's radius to the
 * other's as its width does.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class GrowingCardClip(private val key: String) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val ends = GrowingCards.measured(key)
        val radius = with(density) {
            val a = ends.getOrNull(0)
            val b = ends.getOrNull(1)
            when {
                a == null -> 0f
                b == null || b.width == a.width -> a.cornerRadius.toPx()
                else -> {
                    val t = ((bounds.width - a.width) / (b.width - a.width)).coerceIn(0f, 1f)
                    a.cornerRadius.toPx() + (b.cornerRadius.toPx() - a.cornerRadius.toPx()) * t
                }
            }
        }
        return Path().apply { addRoundRect(RoundRect(bounds, CornerRadius(radius))) }
    }
}

/** A card's outline on screen (set as it's laid out) and its corner radius, for [sharedMomentPart]. */
@Stable
class CardClip(val cornerRadius: Dp) {
    var bounds by mutableStateOf<Rect?>(null)
}

/**
 * Crops a travelling part to the card growing around it when there is one, else to its card's
 * rounded outline. Nothing is cropped before the card is placed.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class CardOverlayClip(private val card: CardClip) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? {
        sharedContentState.parentSharedContentState
            ?.takeIf { it.isMatchFound }
            ?.clipPathInOverlay
            ?.let { return it }
        val area = card.bounds ?: return null
        val radius = with(density) { card.cornerRadius.toPx() }
        return Path().apply { addRoundRect(RoundRect(area, CornerRadius(radius))) }
    }
}
