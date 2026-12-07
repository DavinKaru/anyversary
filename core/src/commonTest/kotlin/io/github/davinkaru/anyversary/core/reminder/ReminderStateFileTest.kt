/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.reminder

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderStateFileTest {

    @Test
    fun `state survives a round trip`() {
        val state = ReminderState(
            settings = ReminderSettings(deliveryTime = LocalTime(19, 30)),
            celebrationsSeenThrough = LocalDate(2026, 12, 6),
            lastDailyCheck = LocalDate(2026, 12, 7),
            permissionRequested = true,
        )
        assertEquals(state, ReminderStateFile.decode(ReminderStateFile.encode(state)))
    }

    @Test
    fun `nothing saved yet means the defaults - 9 am and nothing seen`() {
        val state = ReminderStateFile.decode(null)
        assertEquals(LocalTime(9, 0), state.settings.deliveryTime)
        assertEquals(ReminderState(), state)
        assertEquals(ReminderState(), ReminderStateFile.decode(""))
    }

    @Test
    fun `a damaged file falls back to the defaults rather than failing`() {
        assertEquals(ReminderState(), ReminderStateFile.decode("{ not json"))
        assertEquals(ReminderState(), ReminderStateFile.decode("""{"deliveryTime": "25:99"}"""))
    }
}
