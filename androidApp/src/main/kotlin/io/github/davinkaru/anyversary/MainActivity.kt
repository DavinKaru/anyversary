/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import io.github.davinkaru.anyversary.debug.DebugEntry
import io.github.davinkaru.anyversary.reminders.AndroidNotifications
import io.github.davinkaru.anyversary.reminders.NotificationTap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

/** The single activity. Draws edge-to-edge, shows the shared [App] and receives notification taps. */
class MainActivity : ComponentActivity() {

    private val app get() = application as AnyversaryApplication

    private var permissionAnswer: CompletableDeferred<Boolean>? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionAnswer?.complete(granted)
        permissionAnswer = null
    }

    private val askForPermission: suspend () -> Boolean = { requestNotificationPermission() }

    /** Android 13 and later ask at runtime; earlier versions allow notifications unless turned off. */
    private suspend fun requestNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        val answer = CompletableDeferred<Boolean>()
        runOnUiThread {
            permissionAnswer = answer
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        return answer.await()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Debug builds only: extras that pick where the app opens. A rebuilt window keeps its place.
        if (savedInstanceState == null) DebugEntry.readLaunchExtras(intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The app's first frame is the splash itself (the same mark on the same background, held
            // until the first screen is ready), so the system's splash goes at once, with no fade.
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        // The app is dark-only for now, so system bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        app.notifications.permissionRequester = askForPermission
        // Only a tap that opened this window. Android hands the same intent back when it rebuilds the
        // window (a new text size, say) or reopens the app from Recents, and the tap is done by then.
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) handleNotificationTap(intent)
        setContent {
            App(app.services)
        }
    }

    /**
     * Back in the app while it was still open: look for celebrations that arrived meanwhile, as on
     * iOS. The daily alarm is left alone. Setting it again after the delivery time would move it to
     * tomorrow, and today's check would be lost if the system was still holding it back.
     */
    override fun onRestart() {
        super.onRestart()
        app.scope.launch { app.services.reminders.checkWaitingCelebrations() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationTap(intent)
    }

    override fun onDestroy() {
        if (app.notifications.permissionRequester === askForPermission) app.notifications.permissionRequester = null
        permissionAnswer?.complete(false)
        super.onDestroy()
    }

    private fun handleNotificationTap(intent: Intent?) {
        if (intent?.action != AndroidNotifications.ACTION_OPEN_NOTIFICATION) return
        val id = intent.getStringExtra(AndroidNotifications.EXTRA_MOMENT_ID) ?: return
        val kind = intent.getStringExtra(AndroidNotifications.EXTRA_KIND)
            ?.let { name -> NotificationKind.entries.firstOrNull { it.name == name } } ?: return
        app.services.reminders.onNotificationTapped(NotificationTap(MomentId(id), kind))
    }
}
