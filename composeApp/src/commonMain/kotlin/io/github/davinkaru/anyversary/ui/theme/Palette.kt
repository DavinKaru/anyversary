/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.davinkaru.anyversary.ui.illustration.IllustrationPalette

/**
 * The neutral colours a screen draws with. Screens read them from [LocalAppPalette] (through
 * [palette]) and never from [AnyversaryColours] directly, so the Higher contrast set can replace
 * the standard one everywhere at once.
 */
@Immutable
data class AppPalette(
    val background: Color,
    val raised: Color,
    val hairline: Color,
    val text: Color,
    val textSecondary: Color,
    val textOnTint: Color,
    val textMuted: Color,
    val controlEdge: Color,
    val remembranceBackground: Color,
    val headerGlass: Color,
    val warning: Color,
    val candleLight: Color,
    /** The perspective deck's cards on a neutral page, front to back, and their hairline edge. */
    val deckFront: Color = AnyversaryColours.DeckFront,
    val deckMiddle: Color = AnyversaryColours.DeckMiddle,
    val deckBack: Color = AnyversaryColours.DeckBack,
    val deckEdge: Color = AnyversaryColours.DeckEdge,
    /** A bottom sheet's drag handle and the dimmed screen behind it. */
    val sheetHandle: Color = AnyversaryColours.SheetHandle,
    val scrim: Color = AnyversaryColours.Scrim,
    /** The month picker's remembrance cards, and sand, their chosen colour. */
    val remembranceCard: Color = AnyversaryColours.RemembranceCard,
    val sand: Color = AnyversaryColours.Sand,
) {
    /** The page background for a screen about one moment: about 7% of its [colour] over the background. */
    fun tinted(colour: Color, amount: Float = 0.07f): Color = IllustrationPalette.mix(background, colour, amount)

    /** A surface for a card tinted with [colour]. */
    fun tintedSurface(colour: Color, amount: Float = 0.14f): Color = IllustrationPalette.mix(raised, colour, amount)
}

/** Warm ink, the standard set. */
val StandardPalette = AppPalette(
    background = AnyversaryColours.Background,
    raised = AnyversaryColours.Raised,
    hairline = AnyversaryColours.Hairline,
    text = AnyversaryColours.TextPrimary,
    textSecondary = AnyversaryColours.TextSecondary,
    textOnTint = AnyversaryColours.TextOnTint,
    textMuted = AnyversaryColours.TextMuted,
    controlEdge = AnyversaryColours.ControlEdge,
    remembranceBackground = AnyversaryColours.RemembranceBackground,
    headerGlass = AnyversaryColours.HeaderGlass,
    warning = AnyversaryColours.Warning,
    candleLight = AnyversaryColours.CandleLight,
)

/** Higher contrast: stronger text, edges and backgrounds. Switched on in Phase 6e. */
val HigherContrastPalette = AppPalette(
    background = AnyversaryColours.HigherContrast.Background,
    raised = AnyversaryColours.HigherContrast.Raised,
    hairline = AnyversaryColours.HigherContrast.Hairline,
    text = AnyversaryColours.HigherContrast.TextPrimary,
    textSecondary = AnyversaryColours.HigherContrast.TextSecondary,
    textOnTint = AnyversaryColours.HigherContrast.TextSecondary,
    textMuted = AnyversaryColours.HigherContrast.TextSecondary,
    controlEdge = AnyversaryColours.HigherContrast.ControlEdge,
    remembranceBackground = AnyversaryColours.HigherContrast.Background,
    headerGlass = AnyversaryColours.HigherContrast.Background,
    warning = AnyversaryColours.Warning,
    candleLight = AnyversaryColours.CandleLight,
)

/** The palette in use. Provided by [AnyversaryTheme]. */
val LocalAppPalette = staticCompositionLocalOf { StandardPalette }

/** The palette in use, for screens. */
val palette: AppPalette
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current
