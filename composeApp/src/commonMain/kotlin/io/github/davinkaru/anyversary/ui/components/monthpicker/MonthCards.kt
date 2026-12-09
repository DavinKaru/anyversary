/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.components.monthpicker

import androidx.compose.ui.graphics.Color
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.gem_01_garnet
import io.github.davinkaru.anyversary.resources.gem_02_amethyst
import io.github.davinkaru.anyversary.resources.gem_03_aquamarine
import io.github.davinkaru.anyversary.resources.gem_04_diamond
import io.github.davinkaru.anyversary.resources.gem_05_emerald
import io.github.davinkaru.anyversary.resources.gem_06_pearl
import io.github.davinkaru.anyversary.resources.gem_07_ruby
import io.github.davinkaru.anyversary.resources.gem_08_peridot
import io.github.davinkaru.anyversary.resources.gem_09_sapphire
import io.github.davinkaru.anyversary.resources.gem_10_opal
import io.github.davinkaru.anyversary.resources.gem_11_topaz
import io.github.davinkaru.anyversary.resources.gem_12_turquoise
import org.jetbrains.compose.resources.DrawableResource

/**
 * One birthstone card's fixed colours, from the design's T array: the [resting] shade, the
 * [selected] shade and the month name's colour when selected (cream otherwise). Tuned so the month
 * name keeps at least 4.5:1 in both states; keep them as they are.
 */
internal class Birthstone(val resting: Color, val selected: Color, val selectedText: Color, val gem: DrawableResource)

private val Cream = MonthPickerColours.Cream
private val Ink = MonthPickerColours.Ink

/** The twelve birthstones, January first. */
internal val Birthstones = listOf(
    Birthstone(Color(0xFF34171C), Color(0xFF771F2E), Cream, Res.drawable.gem_01_garnet),
    Birthstone(Color(0xFF2F253B), Color(0xFF684A8C), Cream, Res.drawable.gem_02_amethyst),
    Birthstone(Color(0xFF263937), Color(0xFF4F8E87), Ink, Res.drawable.gem_03_aquamarine),
    Birthstone(Color(0xFF3C3D40), Color(0xFF90969B), Ink, Res.drawable.gem_04_diamond),
    Birthstone(Color(0xFF193025), Color(0xFF256C4A), Cream, Res.drawable.gem_05_emerald),
    Birthstone(Color(0xFF403D3B), Color(0xFF9C968C), Ink, Res.drawable.gem_06_pearl),
    Birthstone(Color(0xFF3B1620), Color(0xFF8C1B39), Cream, Res.drawable.gem_07_ruby),
    Birthstone(Color(0xFF32371C), Color(0xFF768B2D), Ink, Res.drawable.gem_08_peridot),
    Birthstone(Color(0xFF1B233B), Color(0xFF28458E), Cream, Res.drawable.gem_09_sapphire),
    Birthstone(Color(0xFF3B383F), Color(0xFF8E8598), Ink, Res.drawable.gem_10_opal),
    Birthstone(Color(0xFF3F301C), Color(0xFF896229), Cream, Res.drawable.gem_11_topaz),
    Birthstone(Color(0xFF1B3536), Color(0xFF277474), Cream, Res.drawable.gem_12_turquoise),
)

/** The month picker's fixed colours, as designed. Illustration colours, not theme tokens. */
internal object MonthPickerColours {
    val Cream = Color(0xFFF3F0EC)
    val Ink = Color(0xFF141314)

    /** A resting birthstone card's edge: cream at 12%. */
    val RestingEdge = Color(0x1FF3F0EC)

    val Handle = Color(0xFF6B6769)
    val Scrim = Color(0xA8080809)

    val RemembranceCard = Color(0xFF1A191B)
    val RemembranceEdge = Color(0xFF7A7571)
    val Sand = Color(0xFFD9C3A0)
}
