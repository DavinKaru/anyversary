/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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
 * With [clipTo], the part is cropped by that card while it travels, as it is at rest: the card's
 * illustration bleeds off its edge, and without this it would show whole until the move ended.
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

/** A card's outline on screen (set as it's laid out) and its corner radius, for [sharedMomentPart]. */
@Stable
class CardClip(val cornerRadius: Dp) {
    var bounds by mutableStateOf<Rect?>(null)
}

/** Clips a travelling part to its card's rounded outline; nothing is clipped before the card is placed. */
@OptIn(ExperimentalSharedTransitionApi::class)
private class CardOverlayClip(private val card: CardClip) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? {
        val area = card.bounds ?: return null
        val radius = with(density) { card.cornerRadius.toPx() }
        return Path().apply { addRoundRect(RoundRect(area, CornerRadius(radius))) }
    }
}
