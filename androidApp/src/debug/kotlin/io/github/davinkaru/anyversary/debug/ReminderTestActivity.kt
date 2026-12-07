/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import io.github.davinkaru.anyversary.AnyversaryApplication
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Debug builds only (androidApp's debug source set): the reminder test screen, opened from its own
 * launcher icon, "Anyversary tests".
 *
 * A test notification is held for a minute in the app process, then posted the same way the daily
 * check posts. Leave the app with Home rather than swiping it away, or the process may end first.
 */
class ReminderTestActivity : ComponentActivity() {

    private val app get() = application as AnyversaryApplication

    private var permissionAnswer: CompletableDeferred<Boolean>? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionAnswer?.complete(granted)
        permissionAnswer = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val tools = ReminderTestTools(
            services = app.services,
            deliverInOneMinute = { postInOneMinute(it) },
            requestPermission = ::requestNotificationPermission,
        )
        // adb shell am start -n io.github.davinkaru.anyversary/.debug.ReminderTestActivity --ez gallery true
        val startOnGallery = intent.getBooleanExtra(EXTRA_GALLERY, false)
        setContent { ReminderTestApp(tools, onClose = ::finish, startOnGallery = startOnGallery) }
    }

    override fun onDestroy() {
        permissionAnswer?.complete(false)
        super.onDestroy()
    }

    private fun postInOneMinute(planned: PlannedNotification) {
        app.scope.launch {
            delay(ONE_MINUTE_MILLIS)
            app.notifications.post(listOf(planned))
        }
    }

    private suspend fun requestNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        val answer = CompletableDeferred<Boolean>()
        runOnUiThread {
            permissionAnswer = answer
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        return answer.await()
    }

    private companion object {
        const val ONE_MINUTE_MILLIS = 60_000L
        const val EXTRA_GALLERY = "gallery"
    }
}
