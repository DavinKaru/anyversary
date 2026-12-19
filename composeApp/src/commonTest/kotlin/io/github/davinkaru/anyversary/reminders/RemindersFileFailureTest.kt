/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

@file:OptIn(ExperimentalTime::class)

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.NotifyLevel
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.core.reminder.ReminderSettings
import io.github.davinkaru.anyversary.core.storage.InMemoryMomentStore
import io.github.davinkaru.anyversary.core.storage.MomentStore
import io.github.davinkaru.anyversary.core.storage.MomentStoreException
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** A full disk, or a file the system won't let the app open: the reminders must carry on. */
class RemindersFileFailureTest {
    /** A file whose reads and writes fail. */
    private class BrokenStore : MomentStore {
        override suspend fun read(): String? = throw MomentStoreException("Couldn't read the file.")
        override suspend fun write(text: String) = throw MomentStoreException("Couldn't save the file: the disk is full.")
    }

    /** A file that reads but can't be saved. */
    private class FullDiskStore(var text: String? = null) : MomentStore {
        override suspend fun read(): String? = text
        override suspend fun write(text: String) = throw MomentStoreException("Couldn't save the file: the disk is full.")
    }

    private class RecordingPlatform : NotificationPlatform {
        var scheduled: List<PlannedNotification>? = null
        override suspend fun schedule(upcoming: List<PlannedNotification>, nextDailyCheckEpochMillis: Long) {
            scheduled = upcoming
        }
        override suspend fun post(due: List<PlannedNotification>) = Unit
        override suspend fun requestPermission(): Boolean = true
        override suspend fun enabled(): Boolean = true
        override fun openSystemSettings() = Unit
    }

    private val noon = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-20T12:00:00Z")
    }

    private val moment = Moment(
        id = MomentId("m"),
        title = "My first marathon",
        phrase = null,
        date = LocalDate(2016, 12, 20),
        kind = MomentKind.ACHIEVED,
        owner = Owner.Mine,
        headsUp = HeadsUp.NONE,
    )

    private fun reminders(moments: MomentStore, state: MomentStore, platform: NotificationPlatform = RecordingPlatform()) = Reminders(
        moments = StoredMomentRepository(moments),
        state = state,
        platform = platform,
        currentZone = { TimeZone.UTC },
        clock = noon,
        io = EmptyCoroutineContext,
    )

    /** Runs a block that never suspends: the files are in memory and the context is the caller's. */
    private fun runInMemory(block: suspend () -> Unit) {
        var result: Result<Unit>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        assertNotNull(result, "The block suspended.").getOrThrow()
    }

    @Test
    fun aRemindersFileThatCantBeReadGivesTheDefaults() = runInMemory {
        val reminders = reminders(InMemoryMomentStore(MomentsFile.encode(listOf(moment))), BrokenStore())
        assertEquals(ReminderSettings(), reminders.settings())
        reminders.refresh()
        reminders.checkWaitingCelebrations()
    }

    @Test
    fun aRemindersFileThatCantBeSavedChangesNothingAndCarriesOn() = runInMemory {
        val reminders = reminders(InMemoryMomentStore(MomentsFile.encode(listOf(moment))), FullDiskStore())
        reminders.checkWaitingCelebrations() // The first run saves where celebrations start from.
        reminders.markCelebrationsSeen()
        reminders.updateSettings { it.copy(notifyLevel = NotifyLevel.EVERY) }
        reminders.runDailyCheck()
        reminders.afterAddingMoment()
    }

    @Test
    fun aMomentsFileThatCantBeReadMeansNoReminders() = runInMemory {
        val platform = RecordingPlatform()
        val reminders = reminders(BrokenStore(), InMemoryMomentStore(), platform)
        reminders.refresh()
        assertEquals(emptyList(), platform.scheduled)
        reminders.checkWaitingCelebrations()
        assertEquals(emptyList(), reminders.waitingCelebrations.value)
    }
}
