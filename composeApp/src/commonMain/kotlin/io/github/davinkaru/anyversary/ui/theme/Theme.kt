/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.davinkaru.anyversary.core.settings.MotionPreference

/**
 * Anyversary's theme: dark only for now, Material 3 as a base with the app's own palette and
 * type, plus the motion locals: [LocalIllustrationPlayback] and [LocalReducedMotion], worked out
 * from the person's [motion] choice and the system reduced-motion setting. When nothing may move,
 * Material's own motion snaps too ([StillMotionScheme]), and so does scrolling a focused control
 * into view ([StillBringIntoView]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnyversaryTheme(
    motion: MotionPreference = MotionPreference.GENTLE,
    higherContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val playback = IllustrationPlayback.resolve(motion, rememberSystemReducedMotion())
    val palette = if (higherContrast) HigherContrastPalette else StandardPalette
    val still = playback == IllustrationPlayback.STILL
    CompositionLocalProvider(
        LocalIllustrationPlayback provides playback,
        LocalReducedMotion provides still,
        LocalAppPalette provides palette,
        LocalBringIntoViewSpec provides if (still) StillBringIntoView else LocalBringIntoViewSpec.current,
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            motionScheme = if (still) StillMotionScheme else MaterialTheme.motionScheme,
            typography = anyversaryTypography(),
            content = content,
        )
    }
}
