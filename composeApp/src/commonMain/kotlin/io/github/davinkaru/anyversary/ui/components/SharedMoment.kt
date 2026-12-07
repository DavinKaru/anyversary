/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.ContentScale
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
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedMomentPart(id: MomentId, part: MomentPart, enabled: Boolean = true): Modifier = composed {
    val shared = LocalSharedTransitionScope.current
    val screen = LocalScreenTransitionScope.current
    if (!enabled || shared == null || screen == null || LocalReducedMotion.current) {
        Modifier
    } else {
        with(shared) {
            Modifier.sharedBounds(
                rememberSharedContentState("moment-${id.value}-${part.name}"),
                animatedVisibilityScope = screen,
                // Scaled rather than re-laid out, so text grows and shrinks instead of re-wrapping.
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.CenterStart),
            )
        }
    }
}
