/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

@file:OptIn(ExperimentalTime::class)

package io.github.davinkaru.anyversary.reminders

import io.github.davinkaru.anyversary.core.milestone.Milestone
import io.github.davinkaru.anyversary.core.milestone.DefaultMilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneEngine
import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.milestone.ZoneTrackingMilestoneEngine
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.reminder.NotificationKind
import io.github.davinkaru.anyversary.core.reminder.PlannedNotification
import io.github.davinkaru.anyversary.core.reminder.ReminderPlanner
import io.github.davinkaru.anyversary.core.reminder.ReminderState
import io.github.davinkaru.anyversary.core.reminder.ReminderSettings
import io.github.davinkaru.anyversary.core.reminder.ReminderStateFile
import io.github.davinkaru.anyversary.core.storage.MomentStore
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Platform seam for notifications. Android checks once a day and posts what is due; iOS schedules
 * the next notifications ahead of time, because it has no reliable daily background check.
 */
interface NotificationPlatform {
    /**
     * Called whenever the plan may have changed. iOS replaces its pending notifications with
     * [upcoming] (at most [ReminderPlanner.WINDOW]); Android sets its daily alarm for
     * [nextDailyCheckEpochMillis] and ignores [upcoming].
     */
    suspend fun schedule(upcoming: List<PlannedNotification>, nextDailyCheckEpochMillis: Long)

    /** Shows [due] now (Android's daily check). */
    suspend fun post(due: List<PlannedNotification>)

    /** Asks the system for permission to notify. Returns whether it was granted. */
    suspend fun requestPermission(): Boolean

    /** Whether the system lets the app notify right now. */
    suspend fun enabled(): Boolean

    /** Opens the app's notification settings in the system's settings, to turn them back on. */
    fun openSystemSettings()
}

/** The person tapped a notification about [momentId]. */
data class NotificationTap(val momentId: MomentId, val kind: NotificationKind)

/**
 * Reminders for both platforms: keeps the platform's schedule in step with the moments, runs
 * Android's daily check, remembers celebrations the person hasn't seen yet, and asks for permission
 * at the right moment.
 *
 * The milestone engine follows the device's time zone and is rebuilt when it changes, because
 * full-moon dates depend on it.
 *
 * @param state where [ReminderState] is kept (`reminders.json`, next to the moments file).
 */
class Reminders(
    private val moments: MomentRepository,
    private val state: MomentStore,
    private val platform: NotificationPlatform,
    private val currentZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val clock: Clock = Clock.System,
    /** The app-wide milestone settings, read each time so a change applies at once. */
    private val milestoneDefaults: () -> MilestoneRules = { MilestoneRules.DEFAULTS },
) {
    private val engine = ZoneTrackingMilestoneEngine(currentZone) { zone -> DefaultMilestoneEngine(zone, milestoneDefaults) }
    private val mutex = Mutex()
    private val io = Dispatchers.IO

    private val _taps = MutableStateFlow<NotificationTap?>(null)

    /** The last notification the person tapped, until the app has opened the right screen. */
    val taps: StateFlow<NotificationTap?> = _taps.asStateFlow()

    private val _waiting = MutableStateFlow<List<Milestone>>(emptyList())

    /** Celebrations that arrived while the person was away, oldest first. */
    val waitingCelebrations: StateFlow<List<Milestone>> = _waiting.asStateFlow()

    private val _allowed = MutableStateFlow<Boolean?>(null)

    /**
     * Whether the system lets the app notify, as last read ([notificationsEnabled]); null until the
     * first read. Settings home shows it at once rather than a blank while it's read again.
     */
    val notificationsAllowed: StateFlow<Boolean?> = _allowed.asStateFlow()

    private val _knownSettings = MutableStateFlow<ReminderSettings?>(null)

    /** The reminder settings as last read or changed; null until the first read. For showing at once. */
    val knownSettings: StateFlow<ReminderSettings?> = _knownSettings.asStateFlow()

    /** Keeps the schedule up to date whenever the moments change, and refreshes it now. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            try {
                moments.observe { scope.launch { refresh() } }
            } catch (e: MomentsFileException) {
                // The moments file couldn't be read: schedule nothing rather than guess.
            }
        }
    }

    /** Rebuilds the schedule: iOS's pending notifications, Android's next daily check. */
    suspend fun refresh() = withContext(io) {
        mutex.withLock {
            val now = now()
            val all = momentsOrEmpty()
            val settings = loadState().settings
            val upcoming = ReminderPlanner.upcoming(all, engine, settings, now)
            val next = ReminderPlanner.nextDailyCheck(now, settings).toInstant(currentZone()).toEpochMilliseconds()
            platform.schedule(upcoming, next)
        }
    }

    /**
     * Android's daily check: shows today's notifications once, then sets the next check. With
     * [force] (the debug builds' test screen), shows them again even if today's check already ran.
     * Returns what it showed.
     */
    suspend fun runDailyCheck(force: Boolean = false): List<PlannedNotification> {
        val shown = withContext(io) {
            mutex.withLock {
                val now = now()
                val current = loadState()
                if (force || current.lastDailyCheck != now.date) {
                    ReminderPlanner.dueOn(now.date, momentsOrEmpty(), engine, current.settings).also { due ->
                        platform.post(due)
                        saveState(current.copy(lastDailyCheck = now.date))
                    }
                } else {
                    emptyList()
                }
            }
        }
        refresh()
        return shown
    }

    /** Today's and the coming notifications, earliest first (for the debug builds' test screen). */
    internal suspend fun planFromStartOfToday(): List<PlannedNotification> = withContext(io) {
        mutex.withLock {
            val today = now().date
            ReminderPlanner.upcoming(momentsOrEmpty(), engine, loadState().settings, LocalDateTime(today, LocalTime(0, 0)), limit = Int.MAX_VALUE)
        }
    }

    /** Today's date in the device's time zone. */
    internal fun today(): LocalDate = now().date

    /** The milestone engine for the device's time zone, shared with the screens. */
    val milestones: MilestoneEngine get() = engine.current()

    /** Whether the system lets the app notify. Also kept as [notificationsAllowed]. */
    suspend fun notificationsEnabled(): Boolean = platform.enabled().also { _allowed.value = it }

    /**
     * Reads what settings home shows (the reminder time and whether notifications are allowed) into
     * [knownSettings] and [notificationsAllowed]. A value that can't be read keeps its last one.
     */
    suspend fun readSettingsValues() {
        try {
            settings()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Kept as it was; the screen shows what it last knew.
        }
        try {
            notificationsEnabled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // As above.
        }
    }

    /** Opens the system's notification settings for the app. */
    fun openNotificationSettings() = platform.openSystemSettings()

    /** The reminder settings (when reminders arrive). */
    suspend fun settings(): ReminderSettings =
        withContext(io) { mutex.withLock { loadState().settings.also { _knownSettings.value = it } } }

    /** Changes when reminders arrive, and plans them again. */
    suspend fun setDeliveryTime(time: LocalTime) = updateSettings { it.copy(deliveryTime = time) }

    /** Changes the reminder settings (what notifies, the default heads-ups), and plans them again. */
    suspend fun updateSettings(change: (ReminderSettings) -> ReminderSettings) {
        withContext(io) {
            mutex.withLock {
                val current = loadState()
                val changed = change(current.settings)
                saveState(current.copy(settings = changed))
                _knownSettings.value = changed
            }
        }
        refresh()
    }

    /**
     * Whether adding a moment now will be followed by the system asking for permission to notify
     * (the first moment only), so the add flow can say so beforehand.
     */
    suspend fun willAskPermission(): Boolean = withContext(io) {
        mutex.withLock { !loadState().permissionRequested && momentsOrEmpty().isEmpty() }
    }

    /** After a reboot or a clock change: run today's check if its time has passed, then re-arm. */
    suspend fun catchUp() {
        val now = now()
        val current = withContext(io) { mutex.withLock { loadState() } }
        val due = ReminderPlanner.nextDailyCheck(now, current.settings).date != now.date
        if (due && current.lastDailyCheck != now.date) runDailyCheck() else refresh()
    }

    /** On opening the app: looks for celebrations that arrived since the person last looked. */
    suspend fun checkWaitingCelebrations() = withContext(io) {
        mutex.withLock {
            val now = now()
            val current = loadState()
            val waiting = ReminderPlanner.unseenCelebrations(momentsOrEmpty(), engine, current.celebrationsSeenThrough, now.date, current.settings.notifyLevel)
            if (current.celebrationsSeenThrough == null) saveState(current.copy(celebrationsSeenThrough = now.date.minusOneDay()))
            _waiting.value = waiting
        }
    }

    /** The person has seen today's and any waiting celebrations. */
    suspend fun markCelebrationsSeen() = withContext(io) {
        mutex.withLock {
            saveState(loadState().copy(celebrationsSeenThrough = now().date))
            _waiting.value = emptyList()
        }
    }

    /**
     * Call right after "Add to my timeline". Asks for permission to notify only once, on the first
     * moment.
     */
    suspend fun afterAddingMoment() {
        val ask = withContext(io) {
            mutex.withLock {
                val current = loadState()
                val first = momentsOrEmpty().size == 1
                (first && !current.permissionRequested).also { if (it) saveState(current.copy(permissionRequested = true)) }
            }
        }
        // The answer is the new status, so settings home shows it at once.
        if (ask) _allowed.value = platform.requestPermission()
        refresh()
    }

    /** A notification was tapped (from the platform's notification handler). */
    fun onNotificationTapped(tap: NotificationTap) {
        _taps.value = tap
    }

    /** The app has opened the screen for the last tap. */
    fun tapHandled() {
        _taps.value = null
    }

    private fun now(): LocalDateTime = clock.now().toLocalDateTime(currentZone())

    private suspend fun momentsOrEmpty() = try {
        moments.list()
    } catch (e: MomentsFileException) {
        emptyList()
    }

    private suspend fun loadState(): ReminderState = ReminderStateFile.decode(state.read())

    private suspend fun saveState(new: ReminderState) = state.write(ReminderStateFile.encode(new))

    private fun LocalDate.minusOneDay() = minus(1, DateTimeUnit.DAY)

    companion object {
        /** Kept next to the moments file; holds [ReminderState]. */
        const val STATE_FILE_NAME = "reminders.json"
    }
}
