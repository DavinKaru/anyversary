/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.ui.Feedback
import kotlin.test.Test
import kotlin.test.assertEquals

class NoMailAppSheetTest {
    @Test
    fun theAddressMayBreakOnlyAfterItsAt() {
        val shown = breakableAfterAt(Feedback.ADDRESS)
        assertEquals("davinkaru.postage556@\u200Bsimplelogin.com", shown)
        // One break mark, right after the "@", and nothing else added.
        assertEquals(1, shown.count { it == '\u200B' })
        assertEquals(Feedback.ADDRESS, shown.replace("\u200B", ""))
    }

    @Test
    fun theHalvesAreMeasuredWithWhatFollowsTheAddress() {
        assertEquals(listOf("davinkaru.postage556@", "simplelogin.com."), addressHalves(Feedback.ADDRESS, "."))
        assertEquals(listOf("nobody"), addressHalves("nobody"))
    }

    @Test
    fun theAddressShrinksOnlyWhenAHalfWouldNotFit() {
        assertEquals(1f, fitScale(widest = 300f, available = 320f))
        assertEquals(1f, fitScale(widest = 320f, available = 320f))
        assertEquals(0.8f * 0.97f, fitScale(widest = 400f, available = 320f))
        assertEquals(1f, fitScale(widest = 0f, available = 320f))
        assertEquals(1f, fitScale(widest = 400f, available = 0f))
    }
}
