/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import android.app.Application
import android.os.Build
import io.github.davinkaru.anyversary.core.storage.AtomicFileMomentStore
import io.github.davinkaru.anyversary.core.storage.PendingDeletion
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import io.github.davinkaru.anyversary.data.DeleteAllUndo
import io.github.davinkaru.anyversary.data.LockedMomentRepository
import io.github.davinkaru.anyversary.debug.DebugEntry
import io.github.davinkaru.anyversary.reminders.AndroidNotifications
import io.github.davinkaru.anyversary.reminders.Reminders
import io.github.davinkaru.anyversary.settings.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/** Builds the app-wide [AppServices] once. Plain construction, no dependency-injection framework. */
class AnyversaryApplication : Application() {

    /** Lives as long as the app process: reminder work started from receivers runs here. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val notifications: AndroidNotifications by lazy { AndroidNotifications(this) }

    val services: AppServices by lazy {
        val moments = LockedMomentRepository(
            StoredMomentRepository(AtomicFileMomentStore(File(filesDir, MOMENTS_FILE_NAME))),
        )
        val preferences = AppPreferences(AtomicFileMomentStore(File(filesDir, AppPreferences.FILE_NAME)))
        AppServices(
            moments = moments,
            reminders = Reminders(
                moments = moments,
                state = AtomicFileMomentStore(File(filesDir, Reminders.STATE_FILE_NAME)),
                platform = notifications,
                milestoneDefaults = { preferences.settings.value.milestones },
            ),
            preferences = preferences,
            deletion = DeleteAllUndo(PendingDeletion(moments, AtomicFileMomentStore(File(filesDir, DeleteAllUndo.FILE_NAME)))),
            version = runCatching {
                val info = packageManager.getPackageInfo(packageName, 0)
                @Suppress("DEPRECATION")
                val build = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
                versionWithBuild(info.versionName, build.toString())
            }.getOrDefault(""),
        )
    }

    override fun onCreate() {
        super.onCreate()
        notifications.createChannels()
        // Debug builds only: "Developer tools" in Settings (release builds get null).
        services.openDebugTools = DebugEntry.opener(this)
        // Keeps the daily alarm armed and in step with the moments.
        services.reminders.start(scope)
        // Read now, while the first screen is being set up, so no illustration flashes blank.
        scope.launch { services.preloadForFirstScreen() }
    }

    companion object {
        /**
         * The moments file, in the app's private files folder. Named in
         * `res/xml/data_extraction_rules.xml` and `res/xml-v28/backup_rules.xml`, which allow it in
         * phone-to-phone transfers only.
         */
        const val MOMENTS_FILE_NAME = "moments.json"
    }
}
