/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.ui.navigation.NavigationMove
import io.github.davinkaru.anyversary.ui.navigation.Navigator
import io.github.davinkaru.anyversary.ui.navigation.Screen
import io.github.davinkaru.anyversary.ui.navigation.screenFromRoute
import io.github.davinkaru.anyversary.ui.navigation.toRoute
import io.github.davinkaru.anyversary.ui.screens.moment.suggestIllustrationLink
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MomentUiTest {
    private val sam = MomentId("sam")

    @Test
    fun aMomentAndItsSettingsSurviveBeingSaved() {
        for (screen in listOf(Screen.Moment(sam), Screen.MomentSettings(sam), Screen.MomentSettings(sam, addYear = true), Screen.Share(sam), Screen.Share(sam, LocalDate(2026, 12, 6)))) {
            assertEquals(screen, screenFromRoute(screen.toRoute()))
        }
    }

    @Test
    fun everySettingsPageSurvivesBeingSaved() {
        val pages = listOf(
            Screen.Settings, Screen.MilestoneSettings, Screen.CustomMilestones, Screen.NotificationSettings,
            Screen.MotionSettings, Screen.Backup, Screen.About,
        )
        pages.forEach { assertEquals(it, screenFromRoute(it.toRoute())) }
        assertEquals(pages.size, pages.map { it.toRoute() }.toSet().size)
    }

    @Test
    fun turningThePageDoesNotGrowTheBackStack() {
        val navigator = Navigator(listOf(Screen.Tiles, Screen.Moment(sam)))
        navigator.replaceCurrent(Screen.Moment(MomentId("nana")))
        assertEquals(Screen.Moment(MomentId("nana")), navigator.current)
        assertTrue(navigator.back())
        assertEquals(Screen.Tiles, navigator.current)
    }

    @Test
    fun afterDeletingAMomentHomeIsUnderneath() {
        val navigator = Navigator(listOf(Screen.Timeline, Screen.Moment(sam), Screen.MomentSettings(sam)))
        navigator.backToHome()
        assertEquals(Screen.Timeline, navigator.current)
        assertFalse(navigator.canGoBack)

        // Opened from a notification with nothing underneath: home all the same.
        val alone = Navigator(listOf(Screen.MomentSettings(sam)))
        alone.backToHome()
        assertEquals(Screen.Timeline, alone.current)
    }

    @Test
    fun theNavigatorKnowsWhichWayToSlide() {
        val navigator = Navigator(listOf(Screen.Timeline))
        navigator.navigate(Screen.Settings)
        assertEquals(NavigationMove.FORWARD, navigator.lastMove)
        navigator.back()
        assertEquals(NavigationMove.BACK, navigator.lastMove)
        navigator.showTab(Screen.Tiles)
        assertEquals(NavigationMove.REPLACE, navigator.lastMove)
        navigator.navigate(Screen.Moment(sam))
        navigator.navigate(Screen.MomentSettings(sam))
        navigator.backToHome()
        assertEquals(NavigationMove.BACK, navigator.lastMove)
        navigator.resetTo(Screen.Timeline)
        assertEquals(NavigationMove.REPLACE, navigator.lastMove)
    }

    @Test
    fun suggestingAnIllustrationOpensAFilledInIssue() {
        val link = suggestIllustrationLink("jog")
        assertTrue(link.startsWith("https://github.com/DavinKaru/anyversary/issues/new?"))
        assertTrue("jog" in link)
        assertFalse(" " in link)
        assertFalse("\n" in link)
    }
}
