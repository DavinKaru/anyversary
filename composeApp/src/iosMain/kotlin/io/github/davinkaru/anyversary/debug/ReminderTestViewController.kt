/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import androidx.compose.ui.window.ComposeUIViewController
import io.github.davinkaru.anyversary.IosServices
import io.github.davinkaru.anyversary.reminders.IosNotifications
import platform.UIKit.UIViewController

/**
 * The reminder test screen for iOS. Only `#if DEBUG` Swift code in `iosApp/iosApp/ContentView.swift`
 * opens it (shake the device, or launch with -ReminderTests, or with -IllustrationGallery to open
 * straight on the illustration gallery), so a release build never shows it.
 */
@Suppress("FunctionName", "unused") // Called from Swift, in debug builds only.
fun ReminderTestViewController(onClose: () -> Unit, startOnGallery: Boolean): UIViewController {
    val notifications = IosNotifications()
    val tools = ReminderTestTools(
        services = IosServices.services,
        deliverInOneMinute = { notifications.scheduleTest(it, seconds = 60.0) },
        requestPermission = { notifications.requestPermission() },
        pendingNotifications = { notifications.pendingSummaries() },
    )
    return ComposeUIViewController { ReminderTestApp(tools, onClose, startOnGallery) }
}
