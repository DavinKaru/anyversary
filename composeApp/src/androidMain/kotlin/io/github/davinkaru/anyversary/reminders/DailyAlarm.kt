/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.core.storage.MomentStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.toJavaLocalDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The alarm for the daily check. The system may hold it back for a while, and setting it again
 * replaces it, so moving it to tomorrow (as the app opens, say) could lose today's notifications.
 * This remembers when an alarm with something to show was due. Until its check has run, the alarm
 * keeps that time, and the system delivers an alarm whose time has passed almost at once. The check
 * itself posts once a day at most.
 *
 * @param memory where that time is kept, since the app may be closed in between. It belongs to this
 *   phone, so it's never copied to another. Blank when nothing is owed.
 * @param setAlarm sets the system's one alarm, replacing the last.
 */
class DailyAlarm(
    private val memory: MomentStore,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val setAlarm: (Long) -> Unit,
) {
    private val lock = Mutex()

    /** Sets the alarm for [next], or keeps the time it was already due when moving it would lose today's check. */
    suspend fun arm(next: Long, upcoming: List<PlannedNotification>) = lock.withLock {
        val today = dayOf(now())
        val owed = recall()?.takeIf { it <= now() }
        when {
            // Saved again first: a phone that can't save couldn't tell when the check has run, and
            // would set the same past alarm over and over.
            owed != null && dayOf(next) > today -> setAlarm(if (remember(owed.toString())) owed else next)
            // The delivery time moved to later today. Today's check is still owed if it moves back.
            owed != null && dayOf(owed) == today -> setAlarm(next)
            else -> {
                val something = upcoming.any { it.deliverAt.date.toJavaLocalDate() == dayOf(next) }
                remember(if (something) next.toString() else "")
                setAlarm(next)
            }
        }
    }

    /** The alarm arrived: runs its [check], which is then no longer owed. */
    suspend fun arrived(check: suspend () -> Unit) {
        lock.withLock { remember("") }
        check()
    }

    private fun dayOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone()).toLocalDate()

    private suspend fun recall(): Long? = try {
        memory.read()?.trim()?.toLongOrNull()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** Whether it could be saved. */
    private suspend fun remember(text: String): Boolean = try {
        memory.write(text)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
}
