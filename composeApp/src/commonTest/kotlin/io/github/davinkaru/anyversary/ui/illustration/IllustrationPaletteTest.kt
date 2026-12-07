/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IllustrationPaletteTest {

    /** WCAG contrast ratio between two colours. */
    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
    }

    @Test
    fun `poster mode keeps the main shapes at 3 to 1 against the filled card in every colour`() {
        MomentColour.entries.forEach { moment ->
            val card = moment.toColor()
            val palette = IllustrationPalette.of(card, IllustrationMode.POSTER)
            for ((slot, colour) in listOf("key" to palette.key, "deeper" to palette.deeper, "dark" to palette.dark)) {
                val ratio = contrast(colour, card)
                assertTrue(ratio >= 3f, "${moment.name} poster $slot is only $ratio:1 against the card")
            }
        }
    }

    @Test
    fun `normal mode uses the moment colour itself as the key`() {
        val amber = MomentColour.AMBER.toColor()
        val palette = IllustrationPalette.of(amber)
        assertEquals(amber, palette.key)
        assertEquals(IllustrationPalette.Cream, palette.cream)
        assertEquals(IllustrationPalette.Dark, palette.dark)
    }

    @Test
    fun `mix is a straight per-channel blend`() {
        // Compose keeps sRGB colours as 8-bit channels, so allow one step (1/255).
        val mid = IllustrationPalette.mix(Color.Black, Color.White, 0.5f)
        assertEquals(0.5f, mid.red, 1f / 255)
        assertEquals(0.5f, mid.green, 1f / 255)
        assertEquals(0.5f, mid.blue, 1f / 255)
    }

    @Test
    fun `text on the bold share card keeps 4_5 to 1 over the light watermark in every colour`() {
        // The Bold card's words are the app's dark ink; the watermark sits behind them.
        val ink = IllustrationPalette.Dark
        MomentColour.entries.forEach { moment ->
            val card = moment.toColor()
            val palette = IllustrationPalette.of(card, IllustrationMode.WATERMARK)
            assertTrue(contrast(ink, card) >= 4.5f, "${moment.name} card itself")
            for ((slot, colour) in listOf("key" to palette.key, "deeper" to palette.deeper, "lighter" to palette.lighter, "cream" to palette.cream, "dark" to palette.dark)) {
                val ratio = contrast(ink, colour)
                assertTrue(ratio >= 4.5f, "${moment.name} watermark $slot is only $ratio:1 under the text")
            }
        }
    }
}
