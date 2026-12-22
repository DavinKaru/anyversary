/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import io.github.davinkaru.anyversary.core.moment.HeadsUp
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentKind
import io.github.davinkaru.anyversary.core.moment.Owner
import io.github.davinkaru.anyversary.ui.navigation.Screen
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeTabsTest {
    private val one = listOf(
        Moment(MomentId("a"), "Running", phrase = null, date = LocalDate(2024, 3, 11), kind = MomentKind.STARTED, owner = Owner.Mine, headsUp = HeadsUp.NONE),
    )

    @Test
    fun tilesCanBeChosenOnlyWithMoments() {
        assertFalse(tilesAvailable(emptyList()))
        assertFalse(tilesAvailable(null)) // Still loading.
        assertTrue(tilesAvailable(one))
    }

    @Test
    fun withNoMomentsLeftTilesGivesWayToTheTimeline() {
        assertEquals(Screen.Timeline, homeTabFor(Screen.Tiles, emptyList()))
        // Nothing to change: moments to show, already on the timeline, or still loading.
        assertNull(homeTabFor(Screen.Tiles, one))
        assertNull(homeTabFor(Screen.Timeline, emptyList()))
        assertNull(homeTabFor(Screen.Tiles, null))
    }
}
