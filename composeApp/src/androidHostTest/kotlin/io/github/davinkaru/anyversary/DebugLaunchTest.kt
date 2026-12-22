/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.ui.DebugLaunch
import io.github.davinkaru.anyversary.ui.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The debug builds' launch extras, `StartTab` and `OpenMoment`, reach the shared launch code. */
class DebugLaunchTest {
    @AfterTest
    fun clear() = debugLaunch(startTab = null, openMoment = null)

    @Test
    fun `a named tab and moment are where the app opens`() {
        debugLaunch(startTab = "tiles", openMoment = "sam")
        assertEquals(Screen.Tiles, DebugLaunch.startTab)
        assertEquals(MomentId("sam"), DebugLaunch.takeMoment())
        assertNull(DebugLaunch.takeMoment(), "The moment opens once.")
    }

    @Test
    fun `a launch without extras clears the last one`() {
        debugLaunch(startTab = "timeline", openMoment = "sam")
        debugLaunch(startTab = null, openMoment = null)
        assertNull(DebugLaunch.startTab)
        assertNull(DebugLaunch.takeMoment())
    }
}
