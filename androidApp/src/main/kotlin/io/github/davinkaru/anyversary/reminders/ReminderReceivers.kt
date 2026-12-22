/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.davinkaru.anyversary.AnyversaryApplication
import kotlinx.coroutines.launch

/** The daily alarm: shows today's notifications, then sets tomorrow's alarm. */
class DailyCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AnyversaryApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                app.notifications.dailyAlarm.arrived { app.services.reminders.runDailyCheck() }
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Re-arms the daily alarm after a reboot, an app update, a clock change or a time-zone change
 * (alarms don't survive a reboot, and the delivery time moves with the clock). If today's check
 * time has already passed, it runs the check now. A time-zone change also rebuilds the milestone
 * engine, because full-moon dates depend on the zone.
 */
class RearmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in REARM_ACTIONS) return
        val app = context.applicationContext as AnyversaryApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                app.services.reminders.catchUp()
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        /** The system broadcasts listed for this receiver in the manifest. */
        val REARM_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
