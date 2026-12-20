/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import platform.UIKit.UIColor
import androidx.compose.ui.window.ComposeUIViewController
import io.github.davinkaru.anyversary.core.storage.FileMomentStore
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import io.github.davinkaru.anyversary.core.storage.PendingDeletion
import io.github.davinkaru.anyversary.data.DeleteAllUndo
import io.github.davinkaru.anyversary.data.LockedMomentRepository
import io.github.davinkaru.anyversary.reminders.IosNotifications
import io.github.davinkaru.anyversary.reminders.NotificationTapDelegate
import io.github.davinkaru.anyversary.reminders.Reminders
import io.github.davinkaru.anyversary.settings.AppPreferences
import io.github.davinkaru.anyversary.ui.DebugLaunch
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSSystemTimeZoneDidChangeNotification
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.resetSystemTimeZone
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIViewController
import platform.UserNotifications.UNUserNotificationCenter

/** The iOS entry point: the shared UI in a view controller, called from `iosApp/iosApp/ContentView.swift`. */
@Suppress("FunctionName", "unused") // Called from Swift.
fun MainViewController(): UIViewController {
    startAnyversary()
    // The view starts in the launch screen's colour, so nothing flashes before Compose's first frame.
    return ComposeUIViewController { App(IosServices.services) }.apply {
        view.backgroundColor = UIColor(red = 0x14 / 255.0, green = 0x13 / 255.0, blue = 0x14 / 255.0, alpha = 1.0)
    }
}

/**
 * Starts the app-wide work: notification taps, and keeping the notification window up to date.
 * Called from `iosApp/iosApp/iOSApp.swift` as the app launches (before it finishes launching, so a
 * notification tap that opened the app reaches it). Safe to call more than once.
 */
@Suppress("unused") // Called from Swift.
fun startAnyversary() = IosServices.start()

/**
 * Debug builds only, from `#if DEBUG` Swift: gives Settings a "Developer tools" button that runs
 * [open] (presenting the reminder test screen). Release builds never call it, so no button shows.
 */
@Suppress("unused") // Called from Swift, in debug builds only.
fun enableDebugTools(open: () -> Unit) {
    IosServices.services.openDebugTools = open
}

/**
 * Debug builds only, from `#if DEBUG` Swift, before [MainViewController]: where the app opens, for
 * screenshots and recordings. [startTab] is "tiles" or "timeline"; [openMoment] is a moment's id,
 * whose card opens over home. Release builds never call it.
 */
@Suppress("unused") // Called from Swift, in debug builds only.
fun debugLaunch(startTab: String?, openMoment: String?) {
    DebugLaunch.set(startTab, openMoment)
}

/** The app-wide objects on iOS, built once. */
internal object IosServices {
    private val scope = MainScope()
    private var started = false

    val services: AppServices by lazy {
        val moments = LockedMomentRepository(StoredMomentRepository(FileMomentStore(fileUrl(MOMENTS_FILE_NAME))))
        val preferences = AppPreferences(FileMomentStore(fileUrl(AppPreferences.FILE_NAME)))
        AppServices(
            moments = moments,
            reminders = Reminders(
                moments = moments,
                state = FileMomentStore(fileUrl(Reminders.STATE_FILE_NAME)),
                platform = IosNotifications(),
                milestoneDefaults = { preferences.settings.value.milestones },
            ),
            preferences = preferences,
            deletion = DeleteAllUndo(PendingDeletion(moments, FileMomentStore(fileUrl(DeleteAllUndo.FILE_NAME)))),
            version = versionWithBuild(
                NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String,
                NSBundle.mainBundle.infoDictionary?.get("CFBundleVersion") as? String,
            ),
        )
    }

    // The notification centre holds its delegate weakly, so keep it here.
    private val tapDelegate = NotificationTapDelegate { tap -> services.reminders.onNotificationTapped(tap) }

    fun start() {
        if (started) return
        started = true
        UNUserNotificationCenter.currentNotificationCenter().delegate = tapDelegate

        // On launch and whenever the moments change.
        services.reminders.start(scope)
        // Read now, while the first screen is being set up, so no illustration flashes blank.
        scope.launch { services.preloadForFirstScreen() }

        val notifications = NSNotificationCenter.defaultCenter
        notifications.addObserverForName(UIApplicationWillEnterForegroundNotification, `object` = null, queue = NSOperationQueue.mainQueue) { _ ->
            scope.launch {
                services.reminders.refresh()
                services.reminders.checkWaitingCelebrations()
            }
            // Back from the phone's notification settings, say: settings home shows the status as
            // it is now. Off the main thread, and only once the app's own read after its first
            // frame is done: a scene-based app can be told this as it first launches, too.
            if (services.reminders.notificationsAllowed.value != null) {
                scope.launch(Dispatchers.Default) { services.reminders.readSettingsValues() }
            }
        }
        notifications.addObserverForName(NSSystemTimeZoneDidChangeNotification, `object` = null, queue = NSOperationQueue.mainQueue) { _ ->
            // Foundation caches the system time zone until told to reset it; the milestone engine
            // then rebuilds for the new zone (full-moon dates depend on it).
            NSTimeZone.resetSystemTimeZone()
            scope.launch { services.reminders.refresh() }
        }
    }

    /** A file in Application Support: private to the app, and excluded from backups by the store. */
    @OptIn(ExperimentalForeignApi::class)
    private fun fileUrl(name: String): NSURL {
        val folder = NSFileManager.defaultManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: error("No Application Support folder.")
        return folder.URLByAppendingPathComponent(name) ?: error("Couldn't build the URL for $name.")
    }

    private const val MOMENTS_FILE_NAME = "moments.json"
}
