/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.illustration

import androidx.compose.ui.graphics.Color
import io.github.davinkaru.anyversary.ui.theme.AnyversaryColours

/** How an illustration is coloured from its moment's colour (art/README.md, "Palette slots"). */
enum class IllustrationMode {
    /** On the app's dark background. */
    NORMAL,

    /** On a card filled with the moment's colour: "ink on colour", deeper tones of that colour. */
    POSTER,

    /** On a quiet, dark share card. */
    DIM,

    /**
     * Behind the words of the Bold share card: a light watermark, every slot a lighter tone of the
     * card's colour, so dark text over it only gains contrast.
     */
    WATERMARK,
}

/**
 * The five palette slots, filled from a moment colour `c`:
 *
 * | Slot | Normal | Poster | Dim |
 * |---|---|---|---|
 * | C key | c | mix(c, dark, 0.6) | mix(c, dark, 0.45) |
 * | S deeper | mix(c, dark, 0.42) | mix(c, dark, 0.75) | mix(c, dark, 0.65) |
 * | L lighter | mix(c, cream, 0.45) | mix(c, dark, 0.4) | mix(c, dark, 0.25) |
 * | K cream | cream | #FFF8EC | mix(cream, dark, 0.35) |
 * | D dark | dark | dark | dark |
 *
 * Watermark lifts every slot toward #FFF8EC: key 0.35, deeper 0.2, lighter 0.55, cream 0.8 and
 * dark 0.12 of the way, so dark text keeps at least 4.5:1 over any of them.
 *
 * Poster is "ink on colour": the main shapes keep at least 3:1 contrast against the card in every
 * moment colour.
 */
class IllustrationPalette(
    val key: Color,
    val deeper: Color,
    val lighter: Color,
    val cream: Color,
    val dark: Color,
) {
    companion object {
        /** The app's text colour ([AnyversaryColours.TextPrimary]). */
        val Cream = AnyversaryColours.TextPrimary

        /** The app's background ([AnyversaryColours.Background]). */
        val Dark = AnyversaryColours.Background

        private val PosterCream = Color(0xFFFFF8EC)

        fun of(c: Color, mode: IllustrationMode = IllustrationMode.NORMAL): IllustrationPalette = when (mode) {
            IllustrationMode.NORMAL -> IllustrationPalette(
                key = c, deeper = mix(c, Dark, 0.42f), lighter = mix(c, Cream, 0.45f), cream = Cream, dark = Dark,
            )
            IllustrationMode.POSTER -> IllustrationPalette(
                key = mix(c, Dark, 0.6f), deeper = mix(c, Dark, 0.75f), lighter = mix(c, Dark, 0.4f), cream = PosterCream, dark = Dark,
            )
            IllustrationMode.DIM -> IllustrationPalette(
                key = mix(c, Dark, 0.45f), deeper = mix(c, Dark, 0.65f), lighter = mix(c, Dark, 0.25f), cream = mix(Cream, Dark, 0.35f), dark = Dark,
            )
            IllustrationMode.WATERMARK -> IllustrationPalette(
                key = mix(c, PosterCream, 0.35f),
                deeper = mix(c, PosterCream, 0.2f),
                lighter = mix(c, PosterCream, 0.55f),
                cream = mix(c, PosterCream, 0.8f),
                dark = mix(c, PosterCream, 0.12f),
            )
        }

        /** A straight per-channel RGB blend: [t] of the way from [a] to [b]. */
        fun mix(a: Color, b: Color, t: Float): Color = Color(
            red = a.red + (b.red - a.red) * t,
            green = a.green + (b.green - a.green) * t,
            blue = a.blue + (b.blue - a.blue) * t,
            alpha = 1f,
        )
    }
}
