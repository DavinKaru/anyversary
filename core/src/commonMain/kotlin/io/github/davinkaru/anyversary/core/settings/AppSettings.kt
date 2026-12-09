/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.settings

import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import kotlinx.datetime.LocalDate
import io.github.davinkaru.anyversary.core.perspective.MeasurementSystem
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** How much the illustrations move, chosen in Settings › Motion and display. */
enum class MotionPreference {
    /** Loops as designed, unless the phone asks for reduced motion; then nothing moves. */
    FOLLOW_PHONE,

    /** The default: each illustration plays its motion twice when it appears, then rests. Tap to replay. */
    GENTLE,

    /** Nothing moves, anywhere in the app. */
    STILL,
}

/** The home screen's two tabs. */
enum class HomeTab { TIMELINE, TILES }

/**
 * The person's app-wide preferences, kept on the device next to the moments file. Phase 6e adds
 * the rest of the settings screen's choices here.
 *
 * @property motion how much the illustrations move. Remembrance never moves, whatever this says.
 * @property onboardingSeen whether the welcome screens have been shown (first launch only).
 * @property milestones the default milestone choices for every moment that hasn't made its own.
 * @property extrasTipDone whether the reveal's tip about Extras is done with: dismissed, or Extras
 *   opened. It never shows again after that.
 * @property homeTab the home tab last shown, opened again at the next launch. Timeline by default.
 * @property higherContrast the Higher contrast switch: stronger text, edges and backgrounds. It
 *   also turns on by itself when the phone asks for more contrast.
 * @property showFacts whether perspective facts show (on moment cards, celebrations, the reveal
 *   and share cards).
 * @property distances metric or imperial for the facts' distances, or null to follow the phone's
 *   region.
 * @property lastCopy the day a copy of the moments was last saved, or null if never.
 * @property haptics the Haptics switch: gentle taps when things happen. Even when on, the app plays
 *   none while the phone's own touch feedback is off.
 */
data class AppSettings(
    val motion: MotionPreference = MotionPreference.GENTLE,
    val onboardingSeen: Boolean = false,
    val milestones: MilestoneRules = MilestoneRules.DEFAULTS,
    val extrasTipDone: Boolean = false,
    val homeTab: HomeTab = HomeTab.TIMELINE,
    val higherContrast: Boolean = false,
    val showFacts: Boolean = true,
    val distances: MeasurementSystem? = null,
    val lastCopy: LocalDate? = null,
    val haptics: Boolean = true,
)

/** Reads and writes [AppSettings] as a small JSON file. A missing, damaged or unknown value reads as the default. */
object AppSettingsFile {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(settings: AppSettings): String =
        json.encodeToString(
            AppSettingsV1.serializer(),
            AppSettingsV1(
                motion = motionName(settings.motion),
                onboardingSeen = settings.onboardingSeen,
                milestoneUnits = UNIT_NAMES.filterKeys { it in settings.milestones.units }.values.toList(),
                milestoneExtras = EXTRA_NAMES.filterKeys { it in settings.milestones.extras }.values.toList(),
                extrasTipDone = settings.extrasTipDone,
                homeTab = if (settings.homeTab == HomeTab.TILES) "tiles" else "timeline",
                higherContrast = settings.higherContrast,
                showFacts = settings.showFacts,
                distances = settings.distances?.let { if (it == MeasurementSystem.IMPERIAL) "miles" else "kilometres" },
                lastCopy = settings.lastCopy?.toString(),
                haptics = settings.haptics,
            ),
        ) + "\n"

    fun decode(text: String?): AppSettings {
        if (text.isNullOrBlank()) return AppSettings()
        val file = try {
            json.decodeFromString(AppSettingsV1.serializer(), text)
        } catch (e: SerializationException) {
            return AppSettings()
        } catch (e: IllegalArgumentException) {
            return AppSettings()
        }
        return AppSettings(
            motion = MotionPreference.entries.firstOrNull { motionName(it) == file.motion } ?: AppSettings().motion,
            onboardingSeen = file.onboardingSeen,
            milestones = MilestoneRules(
                units = file.milestoneUnits?.let { names -> MilestoneRules.cleanUnits(UNIT_NAMES.filterValues { it in names }.keys) }
                    ?: MilestoneRules.DEFAULT_UNITS,
                extras = file.milestoneExtras?.let { names -> EXTRA_NAMES.filterValues { it in names }.keys } ?: emptySet(),
            ),
            extrasTipDone = file.extrasTipDone,
            homeTab = if (file.homeTab == "tiles") HomeTab.TILES else HomeTab.TIMELINE,
            higherContrast = file.higherContrast,
            showFacts = file.showFacts,
            distances = when (file.distances) {
                "miles" -> MeasurementSystem.IMPERIAL
                "kilometres" -> MeasurementSystem.METRIC
                else -> null
            },
            lastCopy = file.lastCopy?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            haptics = file.haptics,
        )
    }

    // Stable names, the same as the moments file's. Years are always counted, so never listed.
    private val UNIT_NAMES = linkedMapOf(
        CountingUnit.DAYS to "days",
        CountingUnit.WEEKS to "weeks",
        CountingUnit.MONTHS to "months",
        CountingUnit.FULL_MOONS to "full_moons",
    )
    private val EXTRA_NAMES = linkedMapOf(MilestoneExtra.REPEATING to "repeating", MilestoneExtra.SEQUENCES to "sequences")

    /** Stable names in the file, never Kotlin names, so renaming code can't change anyone's settings. */
    private fun motionName(value: MotionPreference) = when (value) {
        MotionPreference.FOLLOW_PHONE -> "follow_phone"
        MotionPreference.GENTLE -> "gentle"
        MotionPreference.STILL -> "still"
    }
}

@Serializable
private data class AppSettingsV1(
    val format: String = "anyversary-settings",
    val version: Int = 1,
    val motion: String = "gentle",
    val onboardingSeen: Boolean = false,
    // null: the defaults (a file from before milestone settings existed).
    val milestoneUnits: List<String>? = null,
    val milestoneExtras: List<String>? = null,
    val extrasTipDone: Boolean = false,
    val homeTab: String = "timeline",
    val higherContrast: Boolean = false,
    val showFacts: Boolean = true,
    // null: from the phone's region.
    val distances: String? = null,
    val lastCopy: String? = null,
    val haptics: Boolean = true,
)
