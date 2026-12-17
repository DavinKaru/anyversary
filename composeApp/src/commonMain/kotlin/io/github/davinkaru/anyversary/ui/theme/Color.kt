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

    /** Warnings and things to fix: warm red text (also "Delete all moments"). */
    val Warning = Color(0xFFF2A08F)

    /** Candlelight: the warm glow a birthday cake casts into its card. A light source, so it may be amber. */
    val CandleLight = Color(0xFFFFC46B)

    /**
     * The perspective deck's cards where they sit on a neutral page (the celebration and the reveal),
     * lit from the front: the front card is the lightest and each card behind it darker.
     */
    val DeckFront = Color(0xFF363437)
    val DeckMiddle = Color(0xFF2B292C)
    val DeckBack = Color(0xFF211F22)

    /** The deck cards' hairline edge, cream at 10%, so the darker cards at the back still show their edge. */
    val DeckEdge = TextPrimary.copy(alpha = 0.10f)

    /** A bottom sheet's drag handle. */
    val SheetHandle = Color(0xFF6B6769)

    /** The dimmed screen behind a bottom sheet: near-black at 66%. */
    val Scrim = Color(0xA8080809)

    /** The month picker's quiet remembrance cards, and sand, their colour when chosen (Done too). */
    val RemembranceCard = Color(0xFF1A191B)
    val Sand = Color(0xFFD9C3A0)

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
internal fun colorSchemeFor(palette: AppPalette) = darkColorScheme(
    primary = palette.text,
    onPrimary = palette.background,
    primaryContainer = palette.raised,
    onPrimaryContainer = palette.text,
    secondary = palette.textSecondary,
    onSecondary = palette.background,
    secondaryContainer = palette.raised,
    onSecondaryContainer = palette.text,
    tertiary = palette.textSecondary,
    onTertiary = palette.background,
    background = palette.background,
    onBackground = palette.text,
    surface = palette.background,
    onSurface = palette.text,
    surfaceVariant = palette.raised,
    onSurfaceVariant = palette.textSecondary,
    surfaceContainerLowest = palette.background,
    surfaceContainerLow = palette.raised,
    surfaceContainer = palette.raised,
    surfaceContainerHigh = palette.raised,
    surfaceContainerHighest = palette.hairline,
    inverseSurface = palette.text,
    inverseOnSurface = palette.background,
    outline = palette.controlEdge,
    outlineVariant = palette.hairline,
)
