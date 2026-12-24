/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.moment

import kotlin.test.Test
import kotlin.test.assertEquals

class HeroNumberTest {
    @Test
    fun aBirthdayWithoutAYearShowsItsDayOverItsMonth() {
        // Its date is "22 December": on one line beside the balloons, "December" was cut off.
        assertEquals("22\nDecember", heroNumber("22 December", everyYear = true))
    }

    @Test
    fun aCountStaysOnOneLine() {
        assertEquals("11 years", heroNumber("11 years", everyYear = false))
    }
}
