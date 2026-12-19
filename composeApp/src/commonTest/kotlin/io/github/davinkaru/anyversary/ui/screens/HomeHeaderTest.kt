/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeHeaderTest {
    // Tabs "Timeline" and "Tiles" 4 apart, the date at least 8 after them.
    private fun fit(width: Int) = headerFit(listOf(120, 70), tabGap = 4, dateWidth = 100, dateGap = 8, width = width)

    @Test
    fun theDateGivesWayBeforeTheTabs() {
        assertEquals(HeaderFit.ONE_LINE, fit(400))
        assertEquals(HeaderFit.ONE_LINE, fit(302))
        assertEquals(HeaderFit.DATE_BELOW, fit(301))
        assertEquals(HeaderFit.DATE_BELOW, fit(194))
        assertEquals(HeaderFit.ALL_STACKED, fit(193))
    }

    @Test
    fun headerTitlesGrowWithTheTextSizeThenStop() {
        // Up to the cap they follow the person's text size.
        for (scale in listOf(0.85f, 1f, 1.3f, HeaderTitleMaxScale)) {
            assertEquals(28.sp, Density(1f, scale).headerSize(28.sp))
        }
        // Beyond it (iOS's largest accessibility size is about 3.1) they stay at the cap. Android
        // scales large text less than linearly, so there it may never reach the cap.
        for (scale in listOf(2f, 2.35f, 3.1f)) {
            val density = Density(1f, scale)
            val natural = with(density) { 28.sp.toDp().value }
            val shown = with(density) { density.headerSize(28.sp).toDp().value }
            val expected = minOf(natural, 28f * HeaderTitleMaxScale)
            assertTrue(abs(shown - expected) < 0.01f, "At $scale: $shown, expected $expected")
        }
    }
}
