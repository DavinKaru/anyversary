/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import io.github.davinkaru.anyversary.core.settings.MotionPreference

/**
 * `true` when nothing should move: the person has asked their phone for less motion (Android's
 * "Remove animations", iOS's "Reduce Motion") or chosen Still in Settings.
 *
 * Every animation in the app reads this (directly, or through [motionSpec]) and either skips
 * the motion or swaps it for a still alternative. Provided by [AnyversaryTheme].
 */
val LocalReducedMotion = compositionLocalOf { false }

/** How illustrations play right now, after the system setting and the person's choice. */
enum class IllustrationPlayback {
    /** Loop as designed (Follow my phone, when the phone doesn't ask for less motion). */
    LOOP,

    /** Play twice when shown, then rest on the still frame; a tap replays once. */
    GENTLE,

    /** Never move. */
    STILL,
    ;

    companion object {
        /**
         * The phone's reduced-motion setting always wins, whatever the person chose in the app:
         * when it's on, nothing moves.
         */
        fun resolve(preference: MotionPreference, systemReducedMotion: Boolean): IllustrationPlayback = when {
            systemReducedMotion -> STILL
            preference == MotionPreference.STILL -> STILL
            preference == MotionPreference.GENTLE -> GENTLE
            else -> LOOP
        }
    }
}

/** How illustrations play. Provided by [AnyversaryTheme]; Gentle until the settings have loaded. */
val LocalIllustrationPlayback = compositionLocalOf { IllustrationPlayback.GENTLE }

/**
 * Returns [spec] normally, or an instant [snap] when the person has asked for reduced motion.
 */
@Composable
fun <T> motionSpec(spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else spec

/**
 * Platform seam: follows the system reduced-motion setting, updating live if the person changes it
 * while the app is open. Android: animator duration scale of 0. iOS: Reduce Motion.
 */
@Composable
internal expect fun rememberSystemReducedMotion(): Boolean

/**
 * Platform seam: whether the phone asks for more contrast, which turns Higher contrast on whatever
 * the app's own switch says. Android 14 and later: the system contrast level. iOS: Increase
 * Contrast. Follows changes while the app is open.
 */
@Composable
internal expect fun rememberSystemHigherContrast(): Boolean
