/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

/** Which way the back stack last moved, so the screen change can slide the right way. */
enum class NavigationMove {
    /** A screen opened on top. */
    FORWARD,

    /** Back to the screen underneath. */
    BACK,

    /** Swapped in place: a home tab, a page of the moment deck, a fresh start. */
    REPLACE,
}

/** How long a page takes to slide in or away. */
const val PAGE_SLIDE_MILLIS: Int = 350

// Quick out of the gate and settling gently, as both platforms' own page pushes do.
private val PageEasing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)

/**
 * The phone's own page push, the same on both platforms: going [forward], the new page slides in
 * from the right edge over the old one, which drifts a third of the way left; going back, the page
 * slides away to the right and the one underneath drifts back into place. With [still] (reduced
 * motion, or the app's Still setting) pages change at once.
 *
 * With [followFinger] (a back swipe driving it) the slide is linear, so the page sits exactly as
 * far across as the finger has gone; the curve would put it well ahead of the finger.
 */
fun <S> AnimatedContentTransitionScope<S>.pageSlide(forward: Boolean, still: Boolean, followFinger: Boolean = false): ContentTransform {
    if (still) return EnterTransition.None togetherWith ExitTransition.None
    val spec = tween<IntOffset>(PAGE_SLIDE_MILLIS, easing = if (followFinger) LinearEasing else PageEasing)
    return if (forward) {
        slideInHorizontally(spec) { width -> width } togetherWith slideOutHorizontally(spec) { width -> -width / 3 }
    } else {
        // The page leaving stays on top as it slides away.
        (slideInHorizontally(spec) { width -> -width / 3 } togetherWith slideOutHorizontally(spec) { width -> width })
            .apply { targetContentZIndex = -1f }
    }
}
