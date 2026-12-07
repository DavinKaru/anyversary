/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.reminders.Reminders
import io.github.davinkaru.anyversary.ui.AnyversaryApp
import io.github.davinkaru.anyversary.ui.theme.AnyversaryTheme

/**
 * The app-wide objects, built once by each platform's entry point (Android's
 * `AnyversaryApplication`, iOS's `MainViewController`) and handed to [App]. Plain construction,
 * no dependency-injection framework.
 *
 * Seams still to come plug in here as more properties: the share sheet and haptics (Phase 6d).
 *
 * @property moments every saved moment, on this device only.
 * @property reminders milestone notifications, heads-ups and celebrations waiting to be seen.
 */
class AppServices(
    val moments: MomentRepository,
    val reminders: Reminders,
)

/** The [AppServices] for the running app. */
val LocalAppServices = staticCompositionLocalOf<AppServices> {
    error("No AppServices: wrap the UI in App(services).")
}

/** The whole app, shared by Android and iOS. */
@Composable
fun App(services: AppServices) {
    // Celebrations that arrived while the app was closed wait for the next open.
    LaunchedEffect(services) { services.reminders.checkWaitingCelebrations() }
    CompositionLocalProvider(LocalAppServices provides services) {
        AnyversaryTheme {
            AnyversaryApp()
        }
    }
}
