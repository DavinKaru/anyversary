/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.material3.MotionScheme

/**
 * Material's motion when nothing may move (the phone's reduced-motion setting, or Still): every
 * spec is an instant [snap]. Material's components animate through the theme's motion scheme, so
 * with this a bottom sheet appears and leaves at once (its scrim too), and switches and text fields
 * change without moving.
 */
internal object StillMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

/**
 * How a scrolling page brings a focused control into view (keyboard, switch access, a screen
 * reader, or a field the app focuses) when nothing may move: straight there, by the platform's own
 * distance. Lazy lists and pagers wrap this spec without its animation, so they still glide; there
 * is no public way to change that yet.
 */
@OptIn(ExperimentalFoundationApi::class)
@Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
internal object StillBringIntoView : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = snap()
}
