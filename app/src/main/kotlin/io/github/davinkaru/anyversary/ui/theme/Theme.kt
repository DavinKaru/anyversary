package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Anyversary's theme: dark only for now, Material 3 as a base with the app's own palette and
 * type, plus [LocalReducedMotion] for the system "Remove animations" setting.
 */
@Composable
fun AnyversaryTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReducedMotion provides rememberSystemReducedMotion()) {
        MaterialTheme(
            colorScheme = AnyversaryColorScheme,
            typography = AnyversaryTypography,
            content = content,
        )
    }
}
