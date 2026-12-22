/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import io.github.davinkaru.anyversary.MainActivity
import io.github.davinkaru.anyversary.R
import io.github.davinkaru.anyversary.core.reminder.NotificationGroup
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.core.storage.AtomicFileMomentStore
import java.io.File

/**
 * Android's side of [NotificationPlatform]: one inexact daily alarm at the delivery time (no exact-alarm
 * permission), and notifications posted when the daily check runs.
 */
class AndroidNotifications(private val context: Context) : NotificationPlatform {

    /** Asks for the notification permission; set by [MainActivity] while it is on screen. */
    @Volatile
    var permissionRequester: (suspend () -> Boolean)? = null

    /** The daily check's alarm. */
    val dailyAlarm = DailyAlarm(AtomicFileMomentStore(File(context.noBackupFilesDir, DAILY_ALARM_FILE_NAME))) { at ->
        val alarms = context.getSystemService(AlarmManager::class.java)
        // Inexact and allowed while idle: no exact-alarm permission, a few minutes' drift at most.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, dailyCheckIntent())
    }

    private val notifications get() = context.getSystemService(NotificationManager::class.java)

    /** One channel each, so people can tune them in the system settings. Remembrance is quiet. */
    fun createChannels() {
        notifications.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_MILESTONES, context.getString(R.string.channel_milestones), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_milestones_description)
                },
                NotificationChannel(CHANNEL_HEADS_UP, context.getString(R.string.channel_heads_up), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_heads_up_description)
                },
                NotificationChannel(CHANNEL_REMEMBRANCE, context.getString(R.string.channel_remembrance), NotificationManager.IMPORTANCE_LOW).apply {
                    description = context.getString(R.string.channel_remembrance_description)
                    setSound(null, null)
                    enableVibration(false)
                },
            ),
        )
    }

    override suspend fun schedule(upcoming: List<PlannedNotification>, nextDailyCheckEpochMillis: Long) {
        dailyAlarm.arm(nextDailyCheckEpochMillis, upcoming)
    }

    override suspend fun post(due: List<PlannedNotification>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return // Not allowed to notify; the celebrations still wait in the app.
        }
        // One stack per type in the notification shade: each group gets a summary, which Android
        // needs to stack them.
        due.groupBy { it.group }.forEach { (group, planned) ->
            planned.forEach { notification ->
                notifications.notify(notification.id.hashCode(), build(notification, group))
            }
            notifications.notify(group.summaryId, summary(group))
        }
    }

    private fun build(planned: PlannedNotification, group: NotificationGroup): Notification =
        Notification.Builder(context, group.channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(planned.iconColour)
            .setContentTitle(planned.title)
            .setContentText(planned.body)
            .setStyle(Notification.BigTextStyle().bigText(planned.body))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setGroup(group.key)
            .setAutoCancel(true)
            .setContentIntent(tapIntent(planned))
            .build()

    /** The stack's header. Silent: only the notifications in it alert. */
    private fun summary(group: NotificationGroup): Notification =
        Notification.Builder(context, group.channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(group.label))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setGroup(group.key)
            .setGroupSummary(true)
            .setGroupAlertBehavior(Notification.GROUP_ALERT_CHILDREN)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()

    /** Each group has its own channel, so the remembrance stack stays quiet. */
    private val NotificationGroup.channel: String
        get() = when (this) {
            NotificationGroup.CELEBRATIONS -> CHANNEL_MILESTONES
            NotificationGroup.HEADS_UPS -> CHANNEL_HEADS_UP
            NotificationGroup.REMEMBRANCE -> CHANNEL_REMEMBRANCE
        }

    private val NotificationGroup.label: Int
        get() = when (this) {
            NotificationGroup.CELEBRATIONS -> R.string.channel_milestones
            NotificationGroup.HEADS_UPS -> R.string.channel_heads_up
            NotificationGroup.REMEMBRANCE -> R.string.channel_remembrance
        }

    private val NotificationGroup.summaryId: Int get() = "summary|$key".hashCode()

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override suspend fun requestPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return notifications.areNotificationsEnabled()
        return permissionRequester?.invoke() ?: false
    }

    override suspend fun enabled(): Boolean = notifications.areNotificationsEnabled()

    override fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Some phones lack the page; the app's own details page has the same switch.
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun dailyCheckIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, DailyCheckReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun tapIntent(planned: PlannedNotification): PendingIntent = PendingIntent.getActivity(
        context,
        planned.id.hashCode(),
        Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_NOTIFICATION
            putExtra(EXTRA_MOMENT_ID, planned.momentId.value)
            putExtra(EXTRA_KIND, planned.kind.name)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val ACTION_OPEN_NOTIFICATION = "io.github.davinkaru.anyversary.OPEN_NOTIFICATION"
        const val EXTRA_MOMENT_ID = "momentId"
        const val EXTRA_KIND = "kind"
        private const val DAILY_ALARM_FILE_NAME = "daily-alarm.txt"
        private const val CHANNEL_MILESTONES = "milestones"
        private const val CHANNEL_HEADS_UP = "heads_up"
        private const val CHANNEL_REMEMBRANCE = "remembrance"
    }
}
