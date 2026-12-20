/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.core.storage.InMemoryMomentStore
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertFailsWith

/** #39: settings home's values are kept once read, so it can show them at once. */
class RemindersSettingsValuesTest {
    private class Platform(var allowed: Boolean) : NotificationPlatform {
        var grants = true
        var failing = false
        var cancelling = false
        override suspend fun schedule(upcoming: List<PlannedNotification>, nextDailyCheckEpochMillis: Long) = Unit
        override suspend fun post(due: List<PlannedNotification>) = Unit
        override suspend fun requestPermission(): Boolean = grants.also { allowed = it }
        override suspend fun enabled(): Boolean {
            if (cancelling) throw CancellationException("The read was cancelled.")
            if (failing) error("The system wouldn't say.")
            return allowed
        }
        override fun openSystemSettings() = Unit
    }

    private val platform = Platform(allowed = true)
    private val repository = StoredMomentRepository(InMemoryMomentStore())
    private val reminders = Reminders(repository, InMemoryMomentStore(), platform)

    @Test
    fun nothingIsKnownUntilRead() {
        assertNull(reminders.notificationsAllowed.value)
        assertNull(reminders.knownSettings.value)
    }

    @Test
    fun onceReadTheValuesAreKept() = runBlocking {
        reminders.readSettingsValues()
        assertEquals(true, reminders.notificationsAllowed.value)
        assertEquals(LocalTime(9, 0), reminders.knownSettings.value?.deliveryTime)

        // Read again (settings home opening): a change shows.
        platform.allowed = false
        reminders.readSettingsValues()
        assertEquals(false, reminders.notificationsAllowed.value)
    }

    @Test
    fun aValueThatCantBeReadKeepsTheLastOne() = runBlocking {
        reminders.readSettingsValues()
        platform.failing = true
        reminders.readSettingsValues()
        assertEquals(true, reminders.notificationsAllowed.value)
    }

    @Test
    fun cancellingTheReadIsNotSwallowed() = runBlocking {
        platform.cancelling = true
        assertFailsWith<CancellationException> { reminders.readSettingsValues() }
        assertNull(reminders.notificationsAllowed.value)
    }

    @Test
    fun grantingPermissionOnTheFirstMomentIsKnownAtOnce() = runBlocking {
        // First launch: not asked yet, so not allowed.
        platform.allowed = false
        reminders.readSettingsValues()
        assertEquals(false, reminders.notificationsAllowed.value)

        repository.add(Moment(MomentId("first"), "First", phrase = null, date = LocalDate(2024, 3, 11), kind = MomentKind.STARTED, owner = Owner.Mine, headsUp = HeadsUp.NONE))
        reminders.afterAddingMoment()
        assertEquals(true, reminders.notificationsAllowed.value)
    }

    @Test
    fun aChangedTimeIsKnownAtOnce() = runBlocking {
        reminders.setDeliveryTime(LocalTime(18, 30))
        assertEquals(LocalTime(18, 30), reminders.knownSettings.value?.deliveryTime)
    }
}
