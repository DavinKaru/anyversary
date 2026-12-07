/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.HeadsUpDefaults
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * What the app remembers about reminders between runs, kept on the device next to the moments file.
 *
 * @property settings the person's reminder settings.
 * @property celebrationsSeenThrough the last day whose celebrations the person has seen in the app;
 *   later ones wait for the next app open. `null` before the first open.
 * @property lastDailyCheck the last day Android's daily check ran, so it never runs twice a day.
 * @property permissionRequested whether the app has already asked for permission to notify. It asks
 *   once, right after the first moment is added.
 */
data class ReminderState(
    val settings: ReminderSettings = ReminderSettings(),
    val celebrationsSeenThrough: LocalDate? = null,
    val lastDailyCheck: LocalDate? = null,
    val permissionRequested: Boolean = false,
)

/** Reads and writes [ReminderState] as a small JSON file. A missing or damaged file reads as defaults. */
object ReminderStateFile {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(state: ReminderState): String = json.encodeToString(
        ReminderStateV1.serializer(),
        ReminderStateV1(
            deliveryTime = state.settings.deliveryTime.toString(),
            notifyLevel = levelName(state.settings.notifyLevel),
            headsUpMine = headsUpName(state.settings.headsUpDefaults.mine),
            headsUpSomeone = headsUpName(state.settings.headsUpDefaults.someone),
            headsUpOurs = headsUpName(state.settings.headsUpDefaults.ours),
            celebrationsSeenThrough = state.celebrationsSeenThrough?.toString(),
            lastDailyCheck = state.lastDailyCheck?.toString(),
            permissionRequested = state.permissionRequested,
        ),
    ) + "\n"

    fun decode(text: String?): ReminderState {
        if (text.isNullOrBlank()) return ReminderState()
        return try {
            val file = json.decodeFromString(ReminderStateV1.serializer(), text)
            ReminderState(
                settings = ReminderSettings(
                    deliveryTime = LocalTime.parse(file.deliveryTime),
                    notifyLevel = NotifyLevel.entries.firstOrNull { levelName(it) == file.notifyLevel } ?: NotifyLevel.BIG,
                    headsUpDefaults = HeadsUpDefaults(
                        mine = headsUpFrom(file.headsUpMine) ?: HeadsUpDefaults().mine,
                        someone = headsUpFrom(file.headsUpSomeone) ?: HeadsUpDefaults().someone,
                        ours = headsUpFrom(file.headsUpOurs) ?: HeadsUpDefaults().ours,
                    ),
                ),
                celebrationsSeenThrough = file.celebrationsSeenThrough?.let { LocalDate.parse(it) },
                lastDailyCheck = file.lastDailyCheck?.let { LocalDate.parse(it) },
                permissionRequested = file.permissionRequested,
            )
        } catch (e: SerializationException) {
            ReminderState()
        } catch (e: IllegalArgumentException) {
            ReminderState()
        }
    }
}

/** Stable names in the file, never Kotlin names (the same as the moments file's). */
private fun headsUpName(value: HeadsUp) = when (value) {
    HeadsUp.NONE -> "none"
    HeadsUp.DAY_BEFORE -> "day_before"
    HeadsUp.WEEK_BEFORE -> "week_before"
}

private fun headsUpFrom(name: String?): HeadsUp? = HeadsUp.entries.firstOrNull { headsUpName(it) == name }

/** Stable names in the file, never Kotlin names. */
private fun levelName(level: NotifyLevel) = when (level) {
    NotifyLevel.BIG -> "big"
    NotifyLevel.EVERY -> "every"
    NotifyLevel.ANNIVERSARIES -> "anniversaries"
}

@Serializable
private data class ReminderStateV1(
    val format: String = "anyversary-reminders",
    val version: Int = 1,
    val deliveryTime: String = "09:00",
    val notifyLevel: String = "big",
    // null: the default for that owner.
    val headsUpMine: String? = null,
    val headsUpSomeone: String? = null,
    val headsUpOurs: String? = null,
    val celebrationsSeenThrough: String? = null,
    val lastDailyCheck: String? = null,
    val permissionRequested: Boolean = false,
)
