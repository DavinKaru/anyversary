/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Anyversary's theme: dark only for now, Material 3 as a base with the app's own palette and
 * type, plus [LocalReducedMotion] for the system reduced-motion setting.
 */
@Composable
fun AnyversaryTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReducedMotion provides rememberSystemReducedMotion()) {
        MaterialTheme(
            colorScheme = AnyversaryColorScheme,
            typography = anyversaryTypography(),
            content = content,
        )
    }
}
