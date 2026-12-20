/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.navigation

import io.github.davinkaru.anyversary.core.moment.MomentId
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Which back swipes keep their own pace once the finger lets go (issue #5): a moment's card
 * closing into its tile (or opening again when the swipe is cancelled) plays at the back button's
 * pace, so a quick flick never snaps it shut. Every other page glides the rest of the way.
 */
class SwipeBackPaceTest {
    private val moment = Screen.Moment(MomentId("sam"))

    @Test
    fun aMomentClosingIntoHomeKeepsItsOwnPace() {
        for (home in listOf(Screen.Timeline, Screen.Tiles)) {
            assertTrue(moment.opensOrClosesMoment(home), "closing a moment into $home was hurried")
            assertTrue(home.opensOrClosesMoment(moment), "a cancelled close back into the moment from $home was hurried")
        }
    }

    @Test
    fun otherPagesGlide() {
        assertFalse(Screen.Settings.opensOrClosesMoment(Screen.Timeline))
        assertFalse(Screen.NotificationSettings.opensOrClosesMoment(Screen.Settings))
        assertFalse(Screen.MomentSettings(MomentId("sam")).opensOrClosesMoment(moment))
        assertFalse(Screen.Share(MomentId("sam")).opensOrClosesMoment(moment))
        assertFalse(moment.opensOrClosesMoment(Screen.Moment(MomentId("nana"))))
    }
}
