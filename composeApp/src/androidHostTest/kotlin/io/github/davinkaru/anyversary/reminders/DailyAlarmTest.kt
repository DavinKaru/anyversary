/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.core.storage.InMemoryMomentStore
import io.github.davinkaru.anyversary.core.storage.MomentStore
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.io.IOException
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The system may hold the daily alarm back. Whatever the person does in the app meanwhile, that
 * day's notifications arrive, and arrive once. The real [Reminders] and [DailyAlarm] run against a
 * pretend phone, which holds one alarm and delivers it only when a test says so.
 */
class DailyAlarmTest {
    private val phone = Phone()

    /** Sam's birthday is a week away on 22 December 2026, and Mia's is that day. */
    private val sam = birthday("sam", LocalDate(1999, 12, 29), HeadsUp.WEEK_BEFORE)
    private val mia = birthday("mia", LocalDate(1999, 12, 22), HeadsUp.NONE)

    @Test
    fun `opening the app while the alarm is held back keeps today's notifications`() = runBlocking {
        phone.usedSinceYesterday(sam, mia)
        phone.at(9, 3).openApp()
        phone.deliverAlarm()
        assertEquals(setOf("sam", "mia"), phone.posted.toSet())
    }

    @Test
    fun `changing a moment while the alarm is held back keeps today's notifications`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.at(9, 3).add(mia)
        phone.deliverAlarm()
        assertEquals(setOf("sam", "mia"), phone.posted.toSet())
    }

    @Test
    fun `an alarm that was lost is made up for when the app opens`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.alarm = null // Force-stopping an app clears its alarms.
        phone.at(10, 0).openApp()
        phone.deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
    }

    @Test
    fun `nothing arrives twice`() = runBlocking {
        phone.usedSinceYesterday(sam, mia)
        phone.at(9, 3).openApp()
        phone.openApp()
        phone.deliverAlarm()
        phone.openApp()
        phone.deliverAlarm()
        phone.at(9, 30).openApp()
        phone.deliverAlarm()
        assertEquals(2, phone.posted.size)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    @Test
    fun `an alarm that starts the app posts once and leaves tomorrow's set`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.at(9, 0).deliverAlarm { phone.openApp() }
        phone.deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    @Test
    fun `installing after the delivery time brings nothing until tomorrow`() = runBlocking {
        phone.at(10, 0).openApp()
        phone.add(mia)
        phone.add(sam)
        phone.at(10, 5).openApp()
        phone.deliverAlarm()
        assertEquals(emptyList(), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    @Test
    fun `a delivery time moved later today brings nothing twice`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.at(9, 0).deliverAlarm()
        phone.at(10, 0).setDeliveryTime(18, 0)
        phone.at(18, 0).deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
        assertEquals(phone.millis(23, 18, 0), phone.alarm)
    }

    @Test
    fun `a delivery time moved later while the alarm is held back waits for the new time`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.at(9, 3).setDeliveryTime(9, 30)
        phone.deliverAlarm()
        assertEquals(emptyList(), phone.posted)
        phone.at(9, 30).deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
    }

    @Test
    fun `a delivery time moved earlier while the alarm is held back keeps today's notifications`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.at(9, 3).setDeliveryTime(8, 30)
        phone.deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
        assertEquals(phone.millis(23, 8, 30), phone.alarm)
    }

    @Test
    fun `a delivery time moved later and back while the alarm is held back keeps today's notifications`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.at(9, 3).setDeliveryTime(9, 30)
        phone.setDeliveryTime(9, 0)
        phone.deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    @Test
    fun `a first moment added while the alarm is held back brings nothing until tomorrow`() = runBlocking {
        phone.usedSinceYesterday()
        phone.at(9, 3).add(mia)
        phone.deliverAlarm()
        assertEquals(emptyList(), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    @Test
    fun `a phone with no storage left never sets a past alarm again`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.full = true
        phone.at(9, 3).deliverAlarm()
        assertEquals(listOf("sam"), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
        phone.openApp()
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    @Test
    fun `restarting the phone makes up for a lost alarm once`() = runBlocking {
        phone.usedSinceYesterday(sam)
        phone.alarm = null
        phone.at(9, 10).restart()
        repeat(3) { phone.deliverAlarm() }
        assertEquals(listOf("sam"), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    /** As on iPhone: nothing arrives the moment a new time is chosen; the new time starts tomorrow. */
    @Test
    fun `a delivery time moved to one already past starts tomorrow`() = runBlocking {
        phone.setDeliveryTime(18, 0)
        phone.usedSinceYesterday(sam)
        phone.at(18, 0, day = 21).deliverAlarm()
        phone.at(10, 0).setDeliveryTime(9, 0)
        phone.deliverAlarm()
        assertEquals(emptyList(), phone.posted)
        assertEquals(phone.millis(23, 9, 0), phone.alarm)
    }

    private fun birthday(id: String, date: LocalDate, headsUp: HeadsUp) = Moment(
        id = MomentId(id),
        title = "$id’s birthday",
        phrase = null,
        date = date,
        kind = MomentKind.BIRTHDAY,
        owner = Owner.Someone(id),
        headsUp = headsUp,
    )

    /** A phone in December 2026, starting at 10 am on the 21st. */
    private class Phone : NotificationPlatform {
        private var time = millis(21, 10, 0)
        private val moments = StoredMomentRepository(InMemoryMomentStore())
        private val memory = InMemoryMomentStore()

        /** Whether the phone has run out of storage, so the alarm's time can't be saved. */
        var full = false

        /** Made afresh each time, as after the app was closed: only what was saved is remembered. */
        private fun alarmNow() = DailyAlarm(
            object : MomentStore {
                override suspend fun read() = memory.read()
                override suspend fun write(text: String) = if (full) throw IOException("No space left.") else memory.write(text)
            },
            { time },
            { ZoneId.of("UTC") },
        ) { alarm = it }

        private val reminders = Reminders(moments, InMemoryMomentStore(), this, { TimeZone.UTC }, object : Clock {
            override fun now() = Instant.fromEpochMilliseconds(time)
        })

        /** The one alarm the system holds, or null. */
        var alarm: Long? = null
        val posted = mutableListOf<String>()

        fun millis(day: Int, hour: Int, minute: Int) =
            LocalDateTime(2026, 12, day, hour, minute).toInstant(TimeZone.UTC).toEpochMilliseconds()

        /** At this time, on the 22nd unless another [day] is given. */
        fun at(hour: Int, minute: Int, day: Int = 22) = apply { time = millis(day, hour, minute) }

        /** The app was used on the 21st, so the 22nd's alarm is set. */
        suspend fun usedSinceYesterday(vararg saved: Moment) {
            saved.forEach { moments.add(it) }
            openApp()
        }

        /** What [Reminders.start] does as the process starts. */
        suspend fun openApp() = reminders.refresh()

        /** After a restart of the phone, an app update or a clock change. */
        suspend fun restart() = reminders.catchUp()

        suspend fun add(moment: Moment) {
            moments.add(moment)
            reminders.afterAddingMoment()
        }

        suspend fun setDeliveryTime(hour: Int, minute: Int) = reminders.setDeliveryTime(LocalTime(hour, minute))

        /** The system delivers the alarm if its time has come, first starting the process with [starting]. */
        suspend fun deliverAlarm(starting: suspend () -> Unit = {}) {
            if ((alarm ?: return) > time) return
            alarm = null
            starting()
            alarmNow().arrived { reminders.runDailyCheck() }
        }

        override suspend fun schedule(upcoming: List<PlannedNotification>, nextDailyCheckEpochMillis: Long) = alarmNow().arm(nextDailyCheckEpochMillis, upcoming)
        override suspend fun post(due: List<PlannedNotification>) { posted += due.map { it.momentId.value } }
        override suspend fun requestPermission() = true
        override suspend fun enabled() = true
        override fun openSystemSettings() = Unit
    }
}
