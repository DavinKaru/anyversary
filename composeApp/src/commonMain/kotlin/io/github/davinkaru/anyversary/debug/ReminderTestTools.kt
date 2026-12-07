/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.debug

import io.github.davinkaru.anyversary.AppServices
import io.github.davinkaru.anyversary.settings.AppPreferences
import io.github.davinkaru.anyversary.core.moment.AnniversaryOccasion
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Tools for watching reminders work on a device or simulator. Debug builds only: the one way in on
 * Android is `ReminderTestActivity` in androidApp's debug source set, and on iOS a shake that only
 * `#if DEBUG` Swift code listens for. Nothing in a release build opens it.
 *
 * @param deliverInOneMinute shows the notification about a minute from now, through the platform.
 * @param requestPermission asks the system for permission to notify.
 * @param pendingNotifications what the system has scheduled, one line each (iOS only).
 */
class ReminderTestTools(
    private val services: AppServices,
    private val deliverInOneMinute: suspend (PlannedNotification) -> Unit,
    private val requestPermission: suspend () -> Boolean,
    private val pendingNotifications: (suspend () -> List<String>)? = null,
) {
    /** The app's settings, so the debug screens can try the motion choices. */
    val preferences: AppPreferences get() = services.preferences

    /** The reminders, for following notification taps. */
    val reminders get() = services.reminders

    /** Whether this platform can list its scheduled notifications. */
    val canListPending: Boolean get() = pendingNotifications != null

    suspend fun askForPermission(): Boolean = requestPermission()

    /**
     * Adds five test moments whose notifications are all due today, so the daily check has one
     * of each kind to show: a celebration, a remembrance day, two heads-ups and a remembrance heads-up.
     */
    suspend fun addTestMoments(): List<Moment> {
        val today = services.reminders.today()
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        val inAWeek = today.plus(7, DateTimeUnit.DAY)
        val moments = listOf(
            testMoment("running", "Running", MomentKind.STARTED, Owner.Mine, today.minus(1_000, DateTimeUnit.DAY), CountingUnit.DAYS, phrase = "running"),
            testMoment("nana", "Nana", MomentKind.REMEMBRANCE, Owner.Someone("Nana"), today.minus(11, DateTimeUnit.YEAR), CountingUnit.YEARS),
            testMoment(
                "wedding", "Our wedding", MomentKind.ANNIVERSARY, Owner.Ours("Alex"), tomorrow.minus(6, DateTimeUnit.YEAR), CountingUnit.YEARS,
                headsUp = HeadsUp.DAY_BEFORE, occasion = AnniversaryOccasion.WEDDING,
            ),
            testMoment(
                "sam", "Sam’s birthday", MomentKind.BIRTHDAY, Owner.Someone("Sam"), inAWeek.minus(27, DateTimeUnit.YEAR), CountingUnit.YEARS,
                headsUp = HeadsUp.WEEK_BEFORE,
            ),
            testMoment(
                "grandad", "Grandad", MomentKind.REMEMBRANCE, Owner.Someone("Grandad"), tomorrow.minus(10, DateTimeUnit.YEAR), CountingUnit.YEARS,
                headsUp = HeadsUp.DAY_BEFORE,
            ),
        )
        removeTestMoments()
        moments.forEach { services.moments.add(it) }
        return moments
    }

    /** Removes the test moments. Returns how many there were. */
    suspend fun removeTestMoments(): Int =
        services.moments.list().filter { it.id.value.startsWith(ID_PREFIX) }.count { services.moments.delete(it.id) }

    /**
     * Sends the first of today's or the coming notifications of [kind], with its real wording, in
     * about a minute. Returns it, or null when no moment has one coming up.
     */
    suspend fun sendInOneMinute(kind: NotificationKind): PlannedNotification? =
        services.reminders.planFromStartOfToday().firstOrNull { it.kind == kind }?.also { deliverInOneMinute(it) }

    /** Runs the daily check now, even if it already ran today. Returns what it showed. */
    suspend fun runDailyCheckNow(): List<PlannedNotification> = services.reminders.runDailyCheck(force = true)

    /** What the system has scheduled, or null on Android, which schedules only its daily check. */
    suspend fun pending(): List<String>? = pendingNotifications?.invoke()

    private fun testMoment(
        id: String,
        title: String,
        kind: MomentKind,
        owner: Owner,
        date: LocalDate,
        unit: CountingUnit,
        phrase: String? = null,
        headsUp: HeadsUp = HeadsUp.NONE,
        occasion: AnniversaryOccasion? = null,
    ) = Moment(
        id = MomentId(ID_PREFIX + id),
        title = title,
        phrase = phrase,
        date = date,
        kind = kind,
        owner = owner,
        countingIn = setOf(unit),
        headsUp = headsUp,
        anniversaryOf = occasion,
    )

    private companion object {
        const val ID_PREFIX = "test-"
    }
}
