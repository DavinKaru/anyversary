/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.launch

import androidx.compose.runtime.LaunchedEffect
import io.github.davinkaru.anyversary.ui.haptics.LAUNCH_LANDING_THUD
import io.github.davinkaru.anyversary.ui.haptics.LocalHaptics
import io.github.davinkaru.anyversary.ui.haptics.HapticEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.ui.theme.AnyversaryColours
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** What plays as the app opens from cold. */
enum class LaunchKind {
    /** First launch: the splash's mark grows into the Welcome thread. */
    WELCOME,

    /** Every later launch: today's moment lands on the Today marker as home comes alive. */
    HOME,

    /** A 0.2 s cross-fade from the splash (reduced motion, Still, or opened from a notification). */
    PLAIN,
}

/**
 * The launch sequence: a clock that starts as the splash hands over to the first screen, and what
 * the screens tell it. The splash (drawn by [LaunchOverlay], identical to the system's) holds until
 * the first screen calls [ready], so the motion never waits on data. Screens read [clock] for their
 * own kind of launch, which is [DONE] for any other, so everything is at rest after (and outside)
 * the launch. Decorative only: nothing here changes what screen readers hear.
 */
@Stable
class LaunchSequence(val kind: LaunchKind, played: Boolean) {
    /** Milliseconds since the splash handed over, or [DONE]. */
    var elapsed by mutableFloatStateOf(if (played) DONE else 0f)
        private set

    /** The splash has handed over (the clock is running or done). */
    var started by mutableStateOf(played)
        private set

    /** Everything has settled; the overlay is gone. */
    var finished by mutableStateOf(played)
        private set

    private var contentReady by mutableStateOf(played || kind == LaunchKind.PLAIN)

    /** The splash's centre: the middle of the window, in root coordinates. */
    var splashCentre by mutableStateOf(Offset.Unspecified)

    /** Where the thread meets home's Today marker, in root coordinates; null with no marker (Tiles). */
    var todayTarget by mutableStateOf<Offset?>(null)

    /** The first screen is laid out and can be shown. */
    fun ready() {
        contentReady = true
    }

    /** The clock for [kind] in milliseconds: [DONE] unless that is what's playing. */
    fun clock(kind: LaunchKind): Float = if (this.kind == kind) elapsed else DONE

    /** How far (0 to 1, eased) a part that starts at [start] ms and lasts [duration] ms has come. */
    fun progress(kind: LaunchKind, start: Float, duration: Float, easing: Easing = LinearEasing): Float =
        easing.transform(((clock(kind) - start) / duration).coerceIn(0f, 1f))

    /** Holds the splash until the first screen is ready (a few seconds at most), then runs the clock. */
    internal suspend fun play() {
        if (finished) return
        withTimeoutOrNull(HOLD_LIMIT_MILLIS) { snapshotFlow { contentReady }.first { it } }
        // A few frames for the first screen to settle (the timeline puts Today mid-screen), then go.
        repeat(SETTLE_FRAMES) { withFrameNanos { } }
        started = true
        val total = when (kind) {
            LaunchKind.WELCOME -> WELCOME_MILLIS
            LaunchKind.HOME -> HOME_MILLIS
            LaunchKind.PLAIN -> PLAIN_MILLIS
        }
        val startNanos = withFrameNanos { it }
        while (elapsed < total) {
            elapsed = withFrameNanos { it - startNanos } / 1_000_000f
        }
        elapsed = DONE
        finished = true
    }

    companion object {
        /** The clock once everything has settled. */
        const val DONE = 1_000_000f

        private const val WELCOME_MILLIS = 3_700f
        private const val HOME_MILLIS = 1_250f
        private const val PLAIN_MILLIS = 200f
        private const val SETTLE_FRAMES = 3

        /** Longest the splash waits for the first screen before handing over anyway. */
        private const val HOLD_LIMIT_MILLIS = 4_000L
    }
}

/** When today's moment reaches the Today marker on a later launch, in ms. */
private const val LANDING_MILLIS = 450f

/** The launch sequence playing now; at rest (nothing plays) outside the app's own launch. */
val LocalLaunch = staticCompositionLocalOf { LaunchSequence(LaunchKind.PLAIN, played = true) }

/** The launch's curves, as specified in CSS terms. */
object LaunchEasing {
    /** The splash mark growing into the Welcome thread. */
    val Grow = CubicBezierEasing(0.6f, 0f, 0.2f, 1f)

    /** A moment coming alive, a pill popping in: a small overshoot. */
    val Alive = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    /** Rising or dropping into place, and the glow's bloom. */
    val Settle = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    /** Today's moment gliding to the Today marker. */
    val Glide = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    /** "Add a moment" rising with a small spring. */
    val Spring = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)

    /** CSS's plain `ease`, for fades. */
    val Ease = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
}

/**
 * A there-and-back keyframe (1 → [peak] → 1, the peak at [peakAt] of the way) at [t] from 0 to 1,
 * with [easing] on each half as CSS applies it.
 */
fun pulse(t: Float, peak: Float, peakAt: Float, easing: Easing): Float = when {
    t <= 0f || t >= 1f -> 1f
    t < peakAt -> mix(1f, peak, easing.transform(t / peakAt))
    else -> mix(peak, 1f, easing.transform((t - peakAt) / (1f - peakAt)))
}

/** Part way from [from] to [to]. */
fun mix(from: Float, to: Float, t: Float): Float = from + (to - from) * t

/**
 * The thread mark's shape: the line, today's glow (two layers) and the three moments, measured from
 * the middle. [Splash] is the icon's mark as the splash shows it; [welcome] is the Welcome thread.
 */
class MarkGeometry(
    val lineHalf: Dp,
    val lineWidth: Dp,
    val lineColour: Color,
    val gap: Dp,
    val momentRadius: Dp,
    val todayRadius: Dp,
    val glowOuter: Dp,
    val glowOuterAlpha: Float,
    val glowInner: Dp,
    val glowInnerAlpha: Float,
) {
    companion object {
        /**
         * The splash: the icon's foreground (108 units) drawn 288 dp across, so a unit is 8/3 dp;
         * the thread stops at the 192 dp circle the splash shows.
         */
        val Splash: MarkGeometry = (8f / 3f).let { unit ->
            MarkGeometry(
                lineHalf = 96.dp,
                lineWidth = (2.16f * unit).dp,
                lineColour = AnyversaryColours.TextPrimary.copy(alpha = 0.35f),
                gap = (23.76f * unit).dp,
                momentRadius = (3.6f * unit).dp,
                todayRadius = (5.76f * unit).dp,
                glowOuter = (16.56f * unit).dp,
                glowOuterAlpha = 0.14f,
                glowInner = (10.8f * unit).dp,
                glowInnerAlpha = 0.25f,
            )
        }

        /** The Welcome screen's thread, 120 by 250, with its line in [hairline]. */
        fun welcome(hairline: Color) = MarkGeometry(
            lineHalf = 125.dp,
            lineWidth = 2.dp,
            lineColour = hairline,
            gap = 73.dp,
            momentRadius = 6.dp,
            todayRadius = 8.dp,
            glowOuter = 26.dp,
            glowOuterAlpha = 0.12f,
            glowInner = 15.dp,
            glowInnerAlpha = 0.22f,
        )

        /** Part way from [from] to [to]. */
        fun between(from: MarkGeometry, to: MarkGeometry, t: Float) = MarkGeometry(
            lineHalf = lerp(from.lineHalf, to.lineHalf, t),
            lineWidth = lerp(from.lineWidth, to.lineWidth, t),
            lineColour = lerp(from.lineColour, to.lineColour, t),
            gap = lerp(from.gap, to.gap, t),
            momentRadius = lerp(from.momentRadius, to.momentRadius, t),
            todayRadius = lerp(from.todayRadius, to.todayRadius, t),
            glowOuter = lerp(from.glowOuter, to.glowOuter, t),
            glowOuterAlpha = mix(from.glowOuterAlpha, to.glowOuterAlpha, t),
            glowInner = lerp(from.glowInner, to.glowInner, t),
            glowInnerAlpha = mix(from.glowInnerAlpha, to.glowInnerAlpha, t),
        )
    }
}

/** How each part of the mark is drawn right now: its opacity and scale. 1 is as designed. */
class MarkState(
    val lineAlpha: Float = 1f,
    val glowAlpha: Float = 1f,
    val roseAlpha: Float = 1f,
    val todayAlpha: Float = 1f,
    val lilacAlpha: Float = 1f,
    val roseScale: Float = 1f,
    val todayScale: Float = 1f,
    val lilacScale: Float = 1f,
    val glowInnerScale: Float = 1f,
    val glowOuterScale: Float = 1f,
    val glowInnerOpacity: Float = 1f,
    val glowOuterOpacity: Float = 1f,
)

/** Draws the thread mark around [centre]. Colours are the moments' own (rose, amber, lilac). */
fun DrawScope.drawThreadMark(centre: Offset, shape: MarkGeometry, state: MarkState = MarkState()) {
    val amber = MomentColour.AMBER.toColor()
    val half = shape.lineHalf.toPx()
    if (state.lineAlpha > 0f) {
        drawLine(
            shape.lineColour.copy(alpha = shape.lineColour.alpha * state.lineAlpha),
            Offset(centre.x, centre.y - half),
            Offset(centre.x, centre.y + half),
            strokeWidth = shape.lineWidth.toPx(),
        )
    }
    if (state.glowAlpha > 0f) {
        drawCircle(amber.copy(alpha = shape.glowOuterAlpha * state.glowOuterOpacity * state.glowAlpha), shape.glowOuter.toPx() * state.glowOuterScale, centre)
        drawCircle(amber.copy(alpha = shape.glowInnerAlpha * state.glowInnerOpacity * state.glowAlpha), shape.glowInner.toPx() * state.glowInnerScale, centre)
    }
    val gap = shape.gap.toPx()
    if (state.roseAlpha > 0f) {
        drawCircle(MomentColour.ROSE.toColor().copy(alpha = state.roseAlpha), shape.momentRadius.toPx() * state.roseScale, Offset(centre.x, centre.y - gap))
    }
    if (state.todayAlpha > 0f) {
        drawCircle(amber.copy(alpha = state.todayAlpha), shape.todayRadius.toPx() * state.todayScale, centre)
    }
    if (state.lilacAlpha > 0f) {
        drawCircle(MomentColour.LILAC.toColor().copy(alpha = state.lilacAlpha), shape.momentRadius.toPx() * state.lilacScale, Offset(centre.x, centre.y + gap))
    }
}

/**
 * The splash over the app as it opens: the same mark on the same background as the system's, so
 * the handover can't be seen. It holds until the first screen is ready, then: on first launch it
 * goes at once (the Welcome thread carries the mark on); on later launches the background and the
 * mark fade while today's amber moment glides to the Today marker and settles into it; otherwise
 * it cross-fades in 0.2 s. Decorative and never touchable.
 */
@Composable
fun LaunchOverlay(launch: LaunchSequence, modifier: Modifier = Modifier) {
    // Optional, and off for now: a soft thud as today's moment lands on the Today marker.
    if (LAUNCH_LANDING_THUD && launch.kind == LaunchKind.HOME && !launch.finished) {
        val haptics = LocalHaptics.current
        LaunchedEffect(launch) {
            snapshotFlow { launch.clock(LaunchKind.HOME) >= LANDING_MILLIS }.first { it }
            if (launch.todayTarget != null) haptics.play(HapticEvent.THUD)
        }
    }
    if (launch.finished) return
    Canvas(modifier.fillMaxSize().clearAndSetSemantics { }) {
        val centre = if (launch.splashCentre.isSpecified) launch.splashCentre else this.center
        val background = AnyversaryColours.Background
        if (!launch.started) {
            drawRect(background)
            drawThreadMark(centre, MarkGeometry.Splash)
            return@Canvas
        }
        when (launch.kind) {
            // The Welcome screen draws the mark from here on.
            LaunchKind.WELCOME -> Unit
            LaunchKind.PLAIN -> {
                val left = 1f - launch.progress(LaunchKind.PLAIN, 0f, 200f)
                drawRect(background.copy(alpha = left))
                drawThreadMark(centre, MarkGeometry.Splash, MarkState(left, left, left, left, left))
            }
            LaunchKind.HOME -> {
                val backdrop = 1f - launch.progress(LaunchKind.HOME, 0f, 300f)
                val parts = 1f - launch.progress(LaunchKind.HOME, 0f, 250f)
                drawRect(background.copy(alpha = backdrop))
                val target = launch.todayTarget
                drawThreadMark(
                    centre,
                    MarkGeometry.Splash,
                    MarkState(lineAlpha = parts, glowAlpha = parts, roseAlpha = parts, lilacAlpha = parts, todayAlpha = if (target == null) parts else 0f),
                )
                if (target != null) {
                    // Glides down to the Today marker, ending at 75% of its size, then settles into it.
                    val glide = launch.progress(LaunchKind.HOME, 0f, 450f, LaunchEasing.Glide)
                    val settle = launch.progress(LaunchKind.HOME, 450f, 200f, LaunchEasing.Ease)
                    val radius = MarkGeometry.Splash.todayRadius.toPx() * mix(1f, 0.75f, glide) * (1f - settle)
                    if (radius > 0f) {
                        drawCircle(MomentColour.AMBER.toColor().copy(alpha = 1f - settle), radius, lerp(centre, target, glide))
                    }
                }
            }
        }
    }
}

/**
 * Home's Today pill as the app opens: tells [onPlaced] where the thread crosses it ([threadFromLeft]
 * in from its left edge, halfway down), so today's moment can land there, and pops in (0.9 → 1 with
 * a fade, 0.3 s) as the moment settles into it.
 */
@Composable
fun Modifier.landingPill(onPlaced: ((Offset) -> Unit)?, threadFromLeft: Dp): Modifier {
    val launch = LocalLaunch.current
    val thread = with(LocalDensity.current) { threadFromLeft.toPx() }
    return this
        .then(
            if (onPlaced == null) {
                Modifier
            } else {
                Modifier.onGloballyPositioned {
                    val bounds = it.boundsInRoot()
                    onPlaced(Offset(bounds.left + thread, bounds.center.y))
                }
            },
        )
        .graphicsLayer {
            val pop = launch.progress(LaunchKind.HOME, 450f, 300f, LaunchEasing.Alive)
            scaleX = 0.9f + 0.1f * pop
            scaleY = scaleX
            alpha = launch.progress(LaunchKind.HOME, 450f, 300f).coerceIn(0f, 1f)
        }
}
