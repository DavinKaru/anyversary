/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.davinkaru.anyversary.core.settings.MotionPreference

/**
 * Anyversary's theme: dark only for now, Material 3 as a base with the app's own palette and
 * type, plus the motion locals: [LocalIllustrationPlayback] and [LocalReducedMotion], worked out
 * from the person's [motion] choice and the system reduced-motion setting.
 */
@Composable
fun AnyversaryTheme(
    motion: MotionPreference = MotionPreference.GENTLE,
    higherContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val playback = IllustrationPlayback.resolve(motion, rememberSystemReducedMotion())
    val palette = if (higherContrast) HigherContrastPalette else StandardPalette
    CompositionLocalProvider(
        LocalIllustrationPlayback provides playback,
        LocalReducedMotion provides (playback == IllustrationPlayback.STILL),
        LocalAppPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = anyversaryTypography(),
            content = content,
        )
    }
}
