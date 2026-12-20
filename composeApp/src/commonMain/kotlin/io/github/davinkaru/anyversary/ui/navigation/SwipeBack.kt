/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Pages whose back step follows the finger: the iOS swipe from the left edge and Android's
 * predictive back move the page away as far as the gesture has gone, and letting go finishes it
 * ([onBack]) or, if the gesture is cancelled, slides the page back into place. A back button or
 * the back gesture without progress goes back as usual. [previous] is where back leads; null when
 * there's nowhere to go, so the gesture is left to the system.
 *
 * [transitionSpec] is told whether a back swipe is driving the change. With reduced motion or the
 * Still setting nothing follows the finger: the gesture still goes back, at once.
 *
 * Once the finger lets go, a page slide glides the rest of the way, or back if the swipe is
 * cancelled. A change for which [ownPace] is true (a moment's card shrinking back into its tile,
 * its parts landing first and its edge just after) plays the rest at its own pace instead, as the
 * back button's would: hurried into the glide, a quick flick would snap it shut.
 */
@OptIn(ExperimentalTransitionApi::class)
@Composable
fun <S : Any> SwipeBackContent(
    current: S,
    previous: S?,
    onBack: () -> Unit,
    transitionSpec: AnimatedContentTransitionScope<S>.(swipingBack: Boolean) -> ContentTransform,
    modifier: Modifier = Modifier,
    contentKey: (S) -> Any? = { it },
    label: String = "pages",
    ownPace: (from: S, to: S) -> Boolean = { _, _ -> false },
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val still = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val pages = remember { SeekableTransitionState(current) }
    var swiping by remember { mutableStateOf(false) }
    val gesture = rememberNavigationEventState(NavigationEventInfo.None)
    // Only a page that's really different from the one behind it can be dragged away.
    val canFollow = !still && previous != null && contentKey(previous) != contentKey(current)

    NavigationBackHandler(
        state = gesture,
        isBackEnabled = previous != null,
        onBackCancelled = {
            if (swiping) {
                scope.launch {
                    pages.animateTo(current, letGo(ownPace(pages.targetState, current), pages.fraction))
                    swiping = false
                }
            }
        },
        onBackCompleted = onBack,
    )

    // Each step of a back swipe moves the pages that far towards the one behind.
    LaunchedEffect(gesture, canFollow, previous) {
        snapshotFlow { gesture.transitionState }.collectLatest { state ->
            val behind = previous ?: return@collectLatest
            if (!canFollow) return@collectLatest
            if (state is NavigationEventTransitionState.InProgress && state.direction == NavigationEventTransitionState.TRANSITIONING_BACK) {
                swiping = true
                pages.seekTo(state.latestEvent.progress.coerceIn(0f, 1f), behind)
            }
        }
    }

    // Any other change of page (and the end of a swipe, carrying on from where the finger left off).
    LaunchedEffect(current) {
        val finishingSwipe = swiping && pages.targetState == current
        if (!finishingSwipe) swiping = false
        val finish = if (finishingSwipe) letGo(ownPace(pages.currentState, current), 1f - pages.fraction) else null
        pages.animateTo(current, finish)
        swiping = false
    }

    val transition = rememberTransition(pages, label)
    CompositionLocalProvider(LocalPageChange provides transition) {
        transition.AnimatedContent(
            modifier = modifier,
            transitionSpec = { transitionSpec(swiping) },
            contentKey = contentKey,
            content = content,
        )
    }
}

/**
 * The change of page under way in [SwipeBackContent]: its `currentState` is the page being left
 * and its `targetState` the page coming (the same page when nothing is changing), so a part of a
 * page can move one way for one kind of change and another way for others.
 */
val LocalPageChange = staticCompositionLocalOf<Transition<*>?> { null }

/**
 * How the pages move once the finger lets go, with [remaining] (0 to 1) of the way still to go:
 * at the change's [ownPace] (null: the rest of the change plays as the back button's would), or
 * in a quick glide ([settle]).
 */
private fun letGo(ownPace: Boolean, remaining: Float): FiniteAnimationSpec<Float>? =
    if (ownPace) null else settle(remaining)

/**
 * After the finger lets go: the rest of the way ([remaining], 0 to 1) in a quick glide that slows
 * as it lands, taking longer the further there is to go.
 */
private fun settle(remaining: Float) =
    tween<Float>(durationMillis = (SETTLE_MILLIS * remaining.coerceIn(0f, 1f)).toInt().coerceAtLeast(MIN_SETTLE_MILLIS), easing = LinearOutSlowInEasing)

private const val SETTLE_MILLIS = 300
private const val MIN_SETTLE_MILLIS = 120
