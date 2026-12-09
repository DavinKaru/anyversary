/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.settings

import io.github.davinkaru.anyversary.core.milestone.MilestoneRules
import io.github.davinkaru.anyversary.core.moment.CountingUnit
import io.github.davinkaru.anyversary.core.moment.MilestoneExtra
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
    fun milestoneDefaultsSurviveTheFile() {
        assertEquals(MilestoneRules.DEFAULTS, AppSettings().milestones)
        val chosen = AppSettings(
            milestones = MilestoneRules(
                units = setOf(CountingUnit.DAYS, CountingUnit.FULL_MOONS),
                extras = setOf(MilestoneExtra.REPEATING),
            ),
            extrasTipDone = true,
        )
        val text = AppSettingsFile.encode(chosen)
        assertEquals(chosen, AppSettingsFile.decode(text))
        assertTrue("\"full_moons\"" in text && "\"repeating\"" in text, text)
        // Months by the calendar and by full moons from an older file: full moons win.
        assertEquals(
            setOf(CountingUnit.DAYS, CountingUnit.FULL_MOONS),
            AppSettingsFile.decode("""{"milestoneUnits": ["days", "months", "full_moons"], "milestoneKinds": ["round"]}""").milestones.units,
        )
        // A file from before milestone settings: the defaults.
        assertEquals(MilestoneRules.DEFAULTS, AppSettingsFile.decode("""{"motion": "still"}""").milestones)
    }

    @Test
    fun theHomeTabIsRemembered() {
        assertEquals(HomeTab.TIMELINE, AppSettings().homeTab)
        val text = AppSettingsFile.encode(AppSettings(homeTab = HomeTab.TILES))
        assertTrue("\"tiles\"" in text, text)
        assertEquals(HomeTab.TILES, AppSettingsFile.decode(text).homeTab)
        assertEquals(HomeTab.TIMELINE, AppSettingsFile.decode("""{"homeTab": "somewhere"}""").homeTab)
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

    @Test
    fun displayFactsAndCopiesSurviveTheFile() {
        val chosen = AppSettings(
            higherContrast = true,
            showFacts = false,
            distances = io.github.davinkaru.anyversary.core.perspective.MeasurementSystem.IMPERIAL,
            lastCopy = kotlinx.datetime.LocalDate(2026, 12, 7),
            haptics = false,
        )
        assertEquals(chosen, AppSettingsFile.decode(AppSettingsFile.encode(chosen)))
        // An older file: facts on, distances from the region, no copy yet.
        val older = AppSettingsFile.decode("""{"motion": "gentle"}""")
        assertEquals(true, older.showFacts)
        assertEquals(null, older.distances)
        assertEquals(null, older.lastCopy)
        assertEquals(true, older.haptics)
    }
}
