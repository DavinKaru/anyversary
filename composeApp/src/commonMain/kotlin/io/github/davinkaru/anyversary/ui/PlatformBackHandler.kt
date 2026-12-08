/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * The system back action, for a step back inside one screen (a setup step, an onboarding page,
 * leaving unsaved changes): Android's back button and gesture, and the iOS swipe from the left
 * edge. Compose delivers both as the same back events, so there's no platform code. The latest
 * enabled handler composed wins, so a screen's own handler goes before the app's. Pages that slide
 * with the finger use [io.github.davinkaru.anyversary.ui.navigation.SwipeBackContent] instead.
 */
@Composable
internal fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(state = state, isBackEnabled = enabled, onBackCompleted = onBack)
}
