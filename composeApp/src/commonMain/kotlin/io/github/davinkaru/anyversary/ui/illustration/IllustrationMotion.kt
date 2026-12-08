/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing

/** CSS's `ease-in-out` and `ease-out`, as in art/motion.css. */
private val EaseInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private val EaseOut: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/**
 * One property's keyframes: [offsets] from 0 to 1 and the [values] at them. As in CSS, the easing
 * applies to each stretch between two keyframes, not to the whole cycle.
 */
internal class Track(private val offsets: FloatArray, private val values: FloatArray) {
    fun at(progress: Float, easing: Easing): Float {
        if (progress <= offsets.first()) return values.first()
        for (i in 1 until offsets.size) {
            if (progress <= offsets[i]) {
                val span = offsets[i] - offsets[i - 1]
                val local = if (span <= 0f) 1f else (progress - offsets[i - 1]) / span
                val eased = easing.transform(local)
                return values[i - 1] + (values[i] - values[i - 1]) * eased
            }
        }
        return values.last()
    }
}

/** A keyframe track of [values] at even steps 0, 0.5, 1 (the common "0%,100% / 50%" shape). */
private fun swing(rest: Float, peak: Float) = Track(floatArrayOf(0f, 0.5f, 1f), floatArrayOf(rest, peak, rest))

private fun track(vararg pairs: Pair<Float, Float>) = Track(pairs.map { it.first }.toFloatArray(), pairs.map { it.second }.toFloatArray())

/** The order a primitive's transform functions are written in CSS (left to right). */
internal enum class TransformOrder { TRANSLATE_ROTATE, TRANSLATE_SCALE, SCALE_ROTATE }

/**
 * The motion primitives of art/motion.css, re-implemented: keyframes, duration and easing. Moving
 * parts in the drawing data name a primitive, plus a phase delay, an optional duration, a
 * direction and a pivot (worked out by the converter from `transform-origin`).
 *
 * @property stillAlpha the opacity of the part in the still frame. The still frame is the drawing
 *   with motion at rest; a glow is the one part whose drawn opacity (a solid disc) isn't a rest pose,
 *   so it rests at the middle of its pulse.
 */
internal enum class Primitive(
    val seconds: Float,
    val easing: Easing,
    val order: TransformOrder = TransformOrder.TRANSLATE_ROTATE,
    val translateX: Track? = null,
    val translateY: Track? = null,
    val rotate: Track? = null,
    val scaleX: Track? = null,
    val scaleY: Track? = null,
    val alpha: Track? = null,
    val stillAlpha: Float = 1f,
) {
    FLICK(2.6f, EaseInOut, TransformOrder.SCALE_ROTATE, scaleX = swing(1f, 0.95f), scaleY = swing(1f, 1.05f), rotate = swing(-2f, 2f)),
    GLOW(3.2f, EaseInOut, alpha = swing(0.34f, 0.52f), stillAlpha = 0.43f),
    BOB(3f, EaseInOut, translateY = swing(0f, -5f)),
    RUN(1.2f, EaseInOut, translateY = swing(0f, -6f), rotate = swing(-3f, 2f)),
    DASH(1.8f, LinearEasing, translateX = track(0f to 10f, 1f to -22f), alpha = track(0f to 0f, 0.3f to 0.9f, 1f to 0f)),
    SWAY(5f, EaseInOut, rotate = swing(-4f, 4f)),
    RISE(
        3.6f, EaseOut, TransformOrder.TRANSLATE_SCALE,
        translateY = track(0f to 0f, 1f to -30f),
        scaleX = track(0f to 0.8f, 1f to 1.1f), scaleY = track(0f to 0.8f, 1f to 1.1f),
        alpha = track(0f to 0f, 0.3f to 0.9f, 1f to 0f),
    ),
    FLOAT(4f, EaseInOut, translateX = swing(0f, 2f), translateY = swing(0f, -6f), rotate = swing(0f, 25f)),
    TWINKLE(3f, EaseInOut, TransformOrder.TRANSLATE_SCALE, scaleX = swing(0.7f, 1.05f), scaleY = swing(0.7f, 1.05f), alpha = swing(0.45f, 1f)),
    SWING(3.6f, EaseInOut, rotate = swing(-7f, 7f)),
    PRESS(2.6f, EaseInOut, translateY = track(0f to 0f, 0.3f to 4f, 0.6f to 0f, 1f to 0f)),
    LIFT(3f, EaseInOut, translateY = swing(5f, -8f), rotate = swing(-3f, 2f)),
    CLINKL(3.2f, EaseInOut, rotate = swing(-12f, -4f)),
    CLINKR(3.2f, EaseInOut, rotate = swing(12f, 4f)),
    GLIDE(5f, EaseInOut, translateX = swing(-10f, 9f), translateY = swing(7f, -7f), rotate = swing(-5f, 4f)),
    STEP(3.6f, EaseInOut, alpha = track(0f to 0.2f, 0.3f to 1f, 0.7f to 1f, 1f to 0.2f)),
    POP(
        4f, EaseInOut, TransformOrder.TRANSLATE_SCALE,
        scaleX = track(0f to 0.6f, 0.4f to 1f, 0.75f to 1f, 1f to 0.6f),
        scaleY = track(0f to 0.6f, 0.4f to 1f, 0.75f to 1f, 1f to 0.6f),
    ),
    WIGGLE(3f, EaseInOut, rotate = swing(-3f, 3f)),
    LIGHTPULSE(3.4f, EaseInOut, alpha = swing(0.82f, 1f)),
    STREAK(2.6f, LinearEasing, translateX = track(0f to 50f, 1f to -80f), alpha = track(0f to 0f, 0.25f to 1f, 1f to 0f)),
    SPIN(4f, LinearEasing, rotate = track(0f to 0f, 1f to 360f)),
    BEAT(
        2.6f, EaseInOut, TransformOrder.TRANSLATE_SCALE,
        scaleX = track(0f to 1f, 0.12f to 1.08f, 0.24f to 0.98f, 0.36f to 1.05f, 1f to 1f),
        scaleY = track(0f to 1f, 0.12f to 1.08f, 0.24f to 0.98f, 0.36f to 1.05f, 1f to 1f),
    ),

    /** `.mo-wag` plays the sway keyframes faster. */
    WAG(1.6f, EaseInOut, rotate = swing(-4f, 4f)),
    ;

    companion object {
        private val byName = entries.associateBy { it.name.lowercase() }
        fun named(name: String): Primitive = byName[name] ?: error("Unknown motion primitive \"$name\"")
    }
}

/** A moving part: which [primitive], its phase [delay], its own [duration] if any, and its pivot. */
internal class Motion(
    val primitive: Primitive,
    val delay: Float,
    val duration: Float,
    val reverse: Boolean,
    val pivotX: Float,
    val pivotY: Float,
) {
    /** How long one cycle of this part takes. */
    val cycleSeconds: Float get() = if (duration > 0f) duration else primitive.seconds

    /** Where in its cycle the part is at [seconds]: 0 to 1. The delay is a phase offset. */
    fun progress(seconds: Float): Float {
        val length = cycleSeconds
        var p = ((seconds - delay) / length) % 1f
        if (p < 0f) p += 1f
        return if (reverse) 1f - p else p
    }
}

/** A part's pose at one moment: its transform functions and opacity. */
internal class Pose(
    val translateX: Float,
    val translateY: Float,
    val rotate: Float,
    val scaleX: Float,
    val scaleY: Float,
    val alpha: Float,
)

/**
 * Gentle motion: an illustration plays its motion twice when it appears, then rests on its still
 * frame; a tap replays it the same way. It never moves for more than [MAX_SECONDS]: when two
 * cycles don't fit, it plays until then and settles. The motion eases in from the still frame and
 * settles back into it over [EASE_SECONDS], so a part never jumps between its moving and resting
 * poses. The cap keeps moving content within five seconds (WCAG 2.2.2) without a pause control.
 */
internal object GentlePlayback {
    /** Plays when an illustration appears. */
    const val PLAYS_ON_APPEAR = 2

    /** Plays after a tap: the same as when it appears. */
    const val PLAYS_ON_TAP = PLAYS_ON_APPEAR

    /** The longest any Gentle play lasts, settling included. */
    const val MAX_SECONDS = 5f

    /** How long the motion takes to ease in from rest, and to settle back. */
    const val EASE_SECONDS = 0.6f

    /**
     * How long [plays] cycles of [drawing] last (its longest moving part sets the pace), but no
     * longer than [MAX_SECONDS].
     */
    fun seconds(drawing: Drawing, plays: Int): Float = minOf(drawing.cycleSeconds * plays, MAX_SECONDS)

    /**
     * How much of the motion shows at [elapsed] seconds into a play of [total] seconds: 0 is the
     * still frame, 1 full motion. Eases in over the first [EASE_SECONDS], out over the last.
     */
    fun weight(elapsed: Float, total: Float): Float {
        if (elapsed <= 0f || elapsed >= total) return 0f
        val ease = minOf(EASE_SECONDS, total / 2)
        val edge = minOf(elapsed, total - elapsed) / ease
        return smooth(edge.coerceAtMost(1f))
    }

    /** Smoothstep: slow at both ends, like the designs' ease-in-out. */
    private fun smooth(x: Float) = x * x * (3 - 2 * x)
}

/**
 * [pose] blended with the still frame: [weight] 1 is the full pose, 0 the part at rest (no
 * transform, and its still opacity).
 */
internal fun Pose.towardsRest(weight: Float, stillAlpha: Float): Pose = if (weight >= 1f) this else Pose(
    translateX = translateX * weight,
    translateY = translateY * weight,
    rotate = rotate * weight,
    scaleX = 1f + (scaleX - 1f) * weight,
    scaleY = 1f + (scaleY - 1f) * weight,
    alpha = stillAlpha + (alpha - stillAlpha) * weight,
)

internal fun Motion.pose(seconds: Float): Pose {
    val p = progress(seconds)
    val e = primitive.easing
    return Pose(
        translateX = primitive.translateX?.at(p, e) ?: 0f,
        translateY = primitive.translateY?.at(p, e) ?: 0f,
        rotate = primitive.rotate?.at(p, e) ?: 0f,
        scaleX = primitive.scaleX?.at(p, e) ?: 1f,
        scaleY = primitive.scaleY?.at(p, e) ?: 1f,
        alpha = primitive.alpha?.at(p, e) ?: 1f,
    )
}
