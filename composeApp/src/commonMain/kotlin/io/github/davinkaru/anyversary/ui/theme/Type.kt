/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.fraunces
import io.github.davinkaru.anyversary.resources.fraunces_italic
import io.github.davinkaru.anyversary.resources.inter
import org.jetbrains.compose.resources.Font

// Both fonts are bundled variable fonts (SIL OFL, from github.com/google/fonts; licences in fonts/).
// Each weight below is a named instance of the same file, picked with variation settings.
// Compose resources load fonts inside composition, so the families are composable.

@Composable
private fun fraunces(weight: FontWeight, opticalSize: Float) = Font(
    resource = Res.font.fraunces,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("SOFT", 50f),
        FontVariation.Setting("WONK", 0f),
    ),
)

@Composable
private fun inter(weight: FontWeight) = Font(
    resource = Res.font.inter,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", 14f),
    ),
)

/** Fraunces cut for large sizes: display text and milestone numbers. */
@Composable
fun frauncesDisplay(): FontFamily = FontFamily(
    fraunces(FontWeight.Normal, opticalSize = 96f),
    fraunces(FontWeight.SemiBold, opticalSize = 96f),
)

/** Fraunces Italic, for the "Anyversary" wordmark only (italic at title size reads busy). */
@Composable
fun frauncesItalic(): FontFamily = FontFamily(
    Font(
        resource = Res.font.fraunces_italic,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
            FontVariation.Setting("opsz", 72f),
            FontVariation.Setting("SOFT", 50f),
            FontVariation.Setting("WONK", 0f),
        ),
    ),
)

/** Fraunces cut for title sizes. */
@Composable
fun frauncesText(): FontFamily = FontFamily(
    fraunces(FontWeight.Normal, opticalSize = 24f),
    fraunces(FontWeight.Medium, opticalSize = 24f),
    fraunces(FontWeight.SemiBold, opticalSize = 24f),
)

/** Inter for body copy and labels. */
@Composable
fun inter(): FontFamily = FontFamily(
    inter(FontWeight.Normal),
    inter(FontWeight.Medium),
    inter(FontWeight.SemiBold),
)

/**
 * Big milestone numbers ("1,000"): Fraunces at its regular weight, drawn a little tight, with
 * lining, tabular figures so counts don't jitter.
 */
@Composable
fun numberStyle(): TextStyle = TextStyle(
    fontFamily = frauncesDisplay(),
    fontWeight = FontWeight.Normal,
    fontSize = 96.sp,
    lineHeight = 100.sp,
    letterSpacing = (-2).sp,
    fontFeatureSettings = "lnum, tnum",
)

/** Fraunces for display, headline and large titles; Inter for everything else. */
@Composable
internal fun anyversaryTypography(): Typography {
    val displayFamily = frauncesDisplay()
    val textFamily = frauncesText()
    val bodyFamily = inter()

    fun display(size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
        fontFamily = displayFamily,
        fontWeight = FontWeight.Normal,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tracking.sp,
    )

    fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
        fontFamily = bodyFamily,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tracking.sp,
    )

    return Typography(
        displayLarge = display(57, 64, tracking = -0.5),
        displayMedium = display(45, 52, tracking = -0.25),
        displaySmall = display(36, 44),
        headlineLarge = display(32, 40),
        headlineMedium = display(28, 36),
        headlineSmall = display(24, 32),
        titleLarge = TextStyle(
            fontFamily = textFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
        ),
        titleMedium = body(16, 24, FontWeight.SemiBold),
        titleSmall = body(14, 20, FontWeight.SemiBold),
        bodyLarge = body(16, 24),
        bodyMedium = body(14, 20),
        bodySmall = body(12, 16),
        labelLarge = body(14, 20, FontWeight.Medium, tracking = 0.1),
        labelMedium = body(12, 16, FontWeight.Medium, tracking = 0.4),
        labelSmall = body(11, 16, FontWeight.Medium, tracking = 0.4),
    )
}
