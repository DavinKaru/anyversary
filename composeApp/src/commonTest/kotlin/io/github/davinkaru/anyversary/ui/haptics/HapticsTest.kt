/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.haptics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class HapticsTest {
    private val played = mutableListOf<HapticEvent>()
    private val time = TestTimeSource()
    private val haptics = Haptics(HapticPlayer { played += it }, time)

    @Test
    fun ticksAreAtLeast80msApart() {
        haptics.play(HapticEvent.TICK)
        time += 40.milliseconds
        haptics.play(HapticEvent.TICK)
        haptics.play(HapticEvent.FAINT_TICK)
        time += 40.milliseconds
        haptics.play(HapticEvent.FAINT_TICK)
        assertEquals(listOf(HapticEvent.TICK, HapticEvent.FAINT_TICK), played)
    }

    @Test
    fun onlyTicksAreSpaced() {
        haptics.play(HapticEvent.TICK)
        haptics.play(HapticEvent.THUD)
        haptics.play(HapticEvent.SUCCESS)
        assertEquals(listOf(HapticEvent.TICK, HapticEvent.THUD, HapticEvent.SUCCESS), played)
    }

    @Test
    fun theSwitchOffPlaysNothing() {
        haptics.enabled = false
        HapticEvent.entries.forEach(haptics::play)
        assertEquals(emptyList(), played)
    }
}
