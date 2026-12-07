/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

import kotlin.test.assertEquals
import kotlin.test.Test

class MomentColourTest {

    @Test
    fun `colours match the design palette`() {
        val expected = mapOf(
            MomentColour.AMBER to "#F2B35C",
            MomentColour.ROSE to "#E98A9A",
            MomentColour.SKY to "#8DB8E8",
            MomentColour.LILAC to "#B8A4E8",
            MomentColour.SAGE to "#9CC5A1",
            MomentColour.SAND to "#D9C3A0",
        )
        assertEquals(expected.keys, MomentColour.entries.toSet())
        expected.forEach { (colour, hex) -> assertEquals(hex, colour.hex) }
    }

    @Test
    fun `each kind has its default colour`() {
        val expected = mapOf(
            MomentKind.BIRTHDAY to MomentColour.ROSE,
            MomentKind.ANNIVERSARY to MomentColour.LILAC,
            MomentKind.STARTED to MomentColour.AMBER,
            MomentKind.ACHIEVED to MomentColour.SAGE,
            MomentKind.REMEMBRANCE to MomentColour.SAND,
            MomentKind.OTHER to MomentColour.SKY,
        )
        assertEquals(expected.keys, MomentKind.entries.toSet())
        expected.forEach { (kind, colour) -> assertEquals(colour, kind.defaultColour) }
    }
}
