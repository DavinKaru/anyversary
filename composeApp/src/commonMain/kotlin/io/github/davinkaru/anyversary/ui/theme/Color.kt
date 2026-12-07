/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import io.github.davinkaru.anyversary.core.moment.MomentColour

/**
 * Anyversary's neutral palette, "Warm ink": near-black with the faintest warmth, never sepia. Moment
 * colours come from [MomentColour] in `core`. Every screen takes its colours from here; none
 * hard-codes one. Amber is never app chrome: it is only the Started moment colour and light
 * sources in the illustrations.
 */
object AnyversaryColours {
    /** App background. */
    val Background = Color(0xFF141314)

    /** Raised surfaces: cards and sheets. */
    val Raised = Color(0xFF1D1C1E)

    /** Hairline borders and dividers. */
    val Hairline = Color(0xFF2C2A2D)

    /** Primary text, and cream buttons. */
    val TextPrimary = Color(0xFFF3F0EC)

    /** Secondary text, and the unselected tab. */
    val TextSecondary = Color(0xFFA9A39C)

    /** Text on surfaces tinted with a moment colour. */
    val TextOnTint = Color(0xFFC8C3BC)

    /** Past and muted text. */
    val TextMuted = Color(0xFF8C8781)

    /** Control edges, switch tracks, input borders and page dots: at least 3:1 on the dark surfaces. */
    val ControlEdge = Color(0xFF7A7571)

    /** The remembrance day screen's background. */
    val RemembranceBackground = Color(0xFF121112)

    /** The frosted header's glass tint, before its opacity (about 50% at the top, 85% at the tabs). */
    val HeaderGlass = Color(red = 33, green = 32, blue = 34)

    /**
     * The Higher contrast set (Settings, or the phone's own contrast setting): stronger text, edges
     * and backgrounds. Wired up with the settings in Phase 6e.
     */
    object HigherContrast {
        val Background = Color(0xFF0B0B0C)
        val Raised = Color(0xFF232225)
        val TextPrimary = Color(0xFFFFFFFF)
        val TextSecondary = Color(0xFFD3CEC8)
        val Hairline = Color(0xFF5A5658)
        val ControlEdge = Color(0xFFA19C96)
    }
}

/** This moment colour as a Compose [Color]. */
fun MomentColour.toColor(): Color = Color(
    red = (rgb shr 16) and 0xFF,
    green = (rgb shr 8) and 0xFF,
    blue = rgb and 0xFF,
)

/**
 * Material's colour roles, from the neutral palette only: moment colours are never chrome, so
 * primary is the cream of the app's buttons, not amber. Screens about one moment tint with its colour
 * themselves.
 */
internal val AnyversaryColorScheme = darkColorScheme(
    primary = AnyversaryColours.TextPrimary,
    onPrimary = AnyversaryColours.Background,
    primaryContainer = AnyversaryColours.Raised,
    onPrimaryContainer = AnyversaryColours.TextPrimary,
    secondary = AnyversaryColours.TextSecondary,
    onSecondary = AnyversaryColours.Background,
    secondaryContainer = AnyversaryColours.Raised,
    onSecondaryContainer = AnyversaryColours.TextPrimary,
    tertiary = AnyversaryColours.TextSecondary,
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
    outline = AnyversaryColours.ControlEdge,
    outlineVariant = AnyversaryColours.Hairline,
)
