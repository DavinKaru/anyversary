/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.navigation.rememberNavigator
import io.github.davinkaru.anyversary.ui.screens.AddMomentScreen
import io.github.davinkaru.anyversary.ui.screens.CelebrationScreen
import io.github.davinkaru.anyversary.ui.screens.HomeScreen
import io.github.davinkaru.anyversary.ui.screens.MomentScreen
import io.github.davinkaru.anyversary.ui.screens.SettingsScreen
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion

/** The app's root: holds the back stack and shows the current [Screen]. */
@Composable
fun AnyversaryApp() {
    val navigator = rememberNavigator()
    val reducedMotion = LocalReducedMotion.current

    PlatformBackHandler(enabled = navigator.canGoBack) { navigator.back() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        AnimatedContent(
            targetState = navigator.current,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(durationMillis = 220)) togetherWith fadeOut(tween(durationMillis = 160))
                }
            },
            // Both home tabs share one screen, so switching tabs doesn't fade the whole page.
            contentKey = { screen -> if (screen.isHomeTab) "home" else screen },
            label = "screen",
        ) { screen ->
            when (screen) {
                Screen.Timeline, Screen.Tiles -> HomeScreen(
                    selectedTab = screen,
                    onSelectTab = navigator::showTab,
                    onNavigate = navigator::navigate,
                )
                is Screen.Moment -> MomentScreen(
                    screen = screen,
                    onBack = { navigator.back() },
                    onPreviewCelebration = { navigator.navigate(Screen.Celebration) },
                )
                Screen.AddMoment -> AddMomentScreen(onBack = { navigator.back() })
                Screen.Celebration -> CelebrationScreen(onBack = { navigator.back() })
                Screen.Settings -> SettingsScreen(onBack = { navigator.back() })
            }
        }
    }
}
