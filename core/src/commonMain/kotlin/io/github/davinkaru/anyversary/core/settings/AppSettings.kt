/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.settings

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

/**
 * The person's app-wide preferences, kept on the device next to the moments file. Phase 6e adds
 * the rest of the settings screen's choices here.
 *
 * @property motion how much the illustrations move. Remembrance never moves, whatever this says.
 * @property onboardingSeen whether the welcome screens have been shown (first launch only).
 */
data class AppSettings(
    val motion: MotionPreference = MotionPreference.GENTLE,
    val onboardingSeen: Boolean = false,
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
            AppSettingsV1(motion = motionName(settings.motion), onboardingSeen = settings.onboardingSeen),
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
        )
    }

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
)
