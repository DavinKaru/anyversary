/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.navigation.screenFromRoute
import io.github.davinkaru.anyversary.ui.navigation.toRoute
import io.github.davinkaru.anyversary.ui.screens.setup.clockTime
import io.github.davinkaru.anyversary.ui.screens.setup.shifted
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class SetupUiTest {

    @Test
    fun onboardingAndAddingSurviveBeingSaved() {
        for (screen in listOf(Screen.Onboarding, Screen.AddMoment(), Screen.AddMoment(MomentKind.REMEMBRANCE))) {
            assertEquals(screen, screenFromRoute(screen.toRoute()))
        }
    }

    @Test
    fun reminderTimes() {
        assertEquals("9:00 am", clockTime(LocalTime(9, 0)))
        assertEquals("12:30 pm", clockTime(LocalTime(12, 30)))
        assertEquals("12:00 am", clockTime(LocalTime(0, 0)))
        assertEquals("6:30 pm", clockTime(LocalTime(18, 30)))
    }

    @Test
    fun earlierAndLaterInHalfHours() {
        assertEquals(LocalTime(8, 30), shifted(LocalTime(9, 0), -30))
        assertEquals(LocalTime(0, 0), shifted(LocalTime(23, 30), 30))
        assertEquals(LocalTime(23, 30), shifted(LocalTime(0, 0), -30))
    }

    @Test
    fun theTodayMarker() {
        assertEquals("6 Dec 2026", shortDate(LocalDate(2026, 12, 6)))
    }
}
