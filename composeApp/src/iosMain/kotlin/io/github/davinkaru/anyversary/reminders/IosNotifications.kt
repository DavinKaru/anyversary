/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import platform.Foundation.NSDateComponents
import platform.Foundation.timeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNNotificationTrigger
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * iOS's side of [NotificationPlatform]. iOS has no reliable daily background check, so the next
 * notifications are scheduled ahead of time as a rolling window (at most
 * [io.github.davinkaru.anyversary.core.reminder.ReminderPlanner.WINDOW], under the system's limit of
 * 64), refreshed whenever the app opens, comes back to the foreground, the moments change or the
 * time zone changes.
 */
class IosNotifications : NotificationPlatform {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun schedule(upcoming: List<PlannedNotification>, nextDailyCheckEpochMillis: Long) {
        // Replace the whole window, but leave a test notification from the debug screen to arrive.
        val replaced = pendingRequests().map { it.identifier }.filterNot { it.startsWith(TEST_PREFIX) }
        center.removePendingNotificationRequestsWithIdentifiers(replaced)
        upcoming.forEach { center.addNotificationRequest(request(it, trigger = calendarTrigger(it.deliverAt)), withCompletionHandler = null) }
    }

    override suspend fun post(due: List<PlannedNotification>) {
        due.forEach { center.addNotificationRequest(request(it, trigger = null), withCompletionHandler = null) }
    }

    /**
     * Debug builds' test screen: shows [planned] in [seconds], however the app is doing by then. Its
     * identifier is marked so [schedule] leaves it alone.
     */
    fun scheduleTest(planned: PlannedNotification, seconds: Double) {
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        center.addNotificationRequest(request(planned, trigger, id = TEST_PREFIX + planned.id), withCompletionHandler = null)
    }

    /** Debug builds' test screen: what is scheduled, soonest first, one line each. */
    @OptIn(ExperimentalTime::class)
    suspend fun pendingSummaries(): List<String> =
        pendingRequests()
            .map { request ->
                val next = (request.trigger as? UNCalendarNotificationTrigger)?.nextTriggerDate()
                    ?: (request.trigger as? UNTimeIntervalNotificationTrigger)?.nextTriggerDate()
                val at = next?.let {
                    Instant.fromEpochMilliseconds((it.timeIntervalSince1970 * 1000).toLong()).toLocalDateTime(TimeZone.currentSystemDefault())
                }
                at to request
            }
            .sortedBy { it.first }
            .map { (at, request) ->
                val time = at?.let { "${it.date} ${it.time.toString().take(5)}" } ?: "now"
                "$time · ${request.content.title} (${request.identifier})"
            }

    private suspend fun pendingRequests(): List<UNNotificationRequest> = suspendCancellableCoroutine { continuation ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            continuation.resume(requests.orEmpty().filterIsInstance<UNNotificationRequest>())
        }
    }

    override suspend fun requestPermission(): Boolean = suspendCancellableCoroutine { continuation ->
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
        ) { granted, _ -> continuation.resume(granted) }
    }

    override suspend fun enabled(): Boolean = suspendCancellableCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            continuation.resume(status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional)
        }
    }

    override fun openSystemSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }

    private fun request(planned: PlannedNotification, trigger: UNNotificationTrigger?, id: String = planned.id): UNNotificationRequest {
        val content = UNMutableNotificationContent()
        // UNNotificationContent declares these read-only, so Kotlin sees them as vals; the mutable
        // subclass's setters are the way in.
        content.setTitle(planned.title)
        content.setBody(planned.body)
        content.setUserInfo(mapOf<Any?, Any?>(KEY_MOMENT_ID to planned.momentId.value, KEY_KIND to planned.kind.name))
        // One stack per type in the notification list: celebrations, heads-ups, remembrance.
        content.setThreadIdentifier(planned.group.key)
        if (planned.quiet) {
            // Quiet: no sound, delivered without lighting up the screen.
            content.setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
        } else {
            content.setSound(UNNotificationSound.defaultSound)
        }
        return UNNotificationRequest.requestWithIdentifier(id, content, trigger)
    }

    // A local date and time with no time zone: it fires at the delivery time wherever the phone is.
    private fun calendarTrigger(at: LocalDateTime) =
        UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components(at), repeats = false)

    private fun components(at: LocalDateTime) = NSDateComponents().apply {
        year = at.year.toLong()
        month = at.month.ordinal.toLong() + 1
        day = at.day.toLong()
        hour = at.hour.toLong()
        minute = at.minute.toLong()
    }

    companion object {
        internal const val KEY_MOMENT_ID = "momentId"
        internal const val KEY_KIND = "kind"
        private const val TEST_PREFIX = "test|"
    }
}

/**
 * Receives notification taps (and shows notifications that arrive while the app is open). Must be
 * set as the notification centre's delegate before the app finishes launching, so a tap that
 * launched the app is not missed: `iosApp/iosApp/iOSApp.swift` calls `startAnyversary()` early.
 */
class NotificationTapDelegate(
    private val onTap: (NotificationTap) -> Unit,
) : NSObject(), UNUserNotificationCenterDelegateProtocol {

    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        val info = didReceiveNotificationResponse.notification.request.content.userInfo
        val momentId = info[IosNotifications.KEY_MOMENT_ID] as? String
        val kind = (info[IosNotifications.KEY_KIND] as? String)?.let { name -> NotificationKind.entries.firstOrNull { it.name == name } }
        if (momentId != null && kind != null) onTap(NotificationTap(MomentId(momentId), kind))
        withCompletionHandler()
    }

    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) {
        withCompletionHandler(
            UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound,
        )
    }
}
