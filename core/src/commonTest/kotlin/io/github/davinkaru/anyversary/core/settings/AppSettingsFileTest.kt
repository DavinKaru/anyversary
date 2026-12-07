/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppSettingsFileTest {

    @Test
    fun gentleIsTheDefault() {
        assertEquals(MotionPreference.GENTLE, AppSettings().motion)
        assertEquals(MotionPreference.GENTLE, AppSettingsFile.decode(null).motion)
    }

    @Test
    fun everyChoiceSurvivesTheFile() {
        for (motion in MotionPreference.entries) {
            assertEquals(AppSettings(motion), AppSettingsFile.decode(AppSettingsFile.encode(AppSettings(motion))))
        }
    }

    @Test
    fun onboardingIsRemembered() {
        assertEquals(false, AppSettings().onboardingSeen)
        assertEquals(true, AppSettingsFile.decode(AppSettingsFile.encode(AppSettings(onboardingSeen = true))).onboardingSeen)
    }

    @Test
    fun theFileUsesStableNames() {
        val text = AppSettingsFile.encode(AppSettings(MotionPreference.FOLLOW_PHONE))
        assertTrue("\"motion\": \"follow_phone\"" in text, text)
        assertTrue("\"format\": \"anyversary-settings\"" in text, text)
    }

    @Test
    fun damagedOrUnknownReadsAsDefaults() {
        assertEquals(AppSettings(), AppSettingsFile.decode("not json"))
        assertEquals(AppSettings(), AppSettingsFile.decode("""{"motion": "wiggly"}"""))
        assertEquals(MotionPreference.STILL, AppSettingsFile.decode("""{"motion": "still", "added": "later"}""").motion)
    }
}
