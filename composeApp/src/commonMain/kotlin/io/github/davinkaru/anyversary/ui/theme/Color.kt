/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import io.github.davinkaru.anyversary.core.moment.MomentColour

/** Anyversary's neutral palette. Moment colours come from [MomentColour] in `core`. */
object AnyversaryColours {
    /** App background. */
    val Background = Color(0xFF141210)

    /** Raised surfaces: cards, sheets, the time-machine button. */
    val Raised = Color(0xFF1E1B18)

    /** Hairline borders and dividers. */
    val Hairline = Color(0xFF2A2621)

    /** Primary text. */
    val TextPrimary = Color(0xFFF4EEE6)

    /** Secondary text. */
    val TextSecondary = Color(0xFFADA295)
}

/** This moment colour as a Compose [Color]. */
fun MomentColour.toColor(): Color = Color(
    red = (rgb shr 16) and 0xFF,
    green = (rgb shr 8) and 0xFF,
    blue = rgb and 0xFF,
)

internal val AnyversaryColorScheme = darkColorScheme(
    primary = MomentColour.AMBER.toColor(),
    onPrimary = AnyversaryColours.Background,
    primaryContainer = AnyversaryColours.Raised,
    onPrimaryContainer = AnyversaryColours.TextPrimary,
    secondary = MomentColour.LILAC.toColor(),
    onSecondary = AnyversaryColours.Background,
    secondaryContainer = AnyversaryColours.Raised,
    onSecondaryContainer = AnyversaryColours.TextPrimary,
    tertiary = MomentColour.SAGE.toColor(),
    onTertiary = AnyversaryColours.Background,
    background = AnyversaryColours.Background,
    onBackground = AnyversaryColours.TextPrimary,
    surface = AnyversaryColours.Background,
    onSurface = AnyversaryColours.TextPrimary,
    surfaceVariant = AnyversaryColours.Raised,
    onSurfaceVariant = AnyversaryColours.TextSecondary,
    surfaceContainerLowest = AnyversaryColours.Background,
    surfaceContainerLow = AnyversaryColours.Raised,
    surfaceContainer = AnyversaryColours.Raised,
    surfaceContainerHigh = AnyversaryColours.Raised,
    surfaceContainerHighest = AnyversaryColours.Hairline,
    inverseSurface = AnyversaryColours.TextPrimary,
    inverseOnSurface = AnyversaryColours.Background,
    outline = AnyversaryColours.Hairline,
    outlineVariant = AnyversaryColours.Hairline,
)
