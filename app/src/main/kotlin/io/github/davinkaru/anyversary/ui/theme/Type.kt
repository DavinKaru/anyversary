package io.github.davinkaru.anyversary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.R

// Both fonts are bundled variable fonts (SIL OFL, from github.com/google/fonts).
// Each weight below is a named instance of the same file, picked with variation settings.

private fun fraunces(weight: FontWeight, opticalSize: Float) = Font(
    resId = R.font.fraunces,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("SOFT", 50f),
        FontVariation.Setting("WONK", 0f),
    ),
)

private fun inter(weight: FontWeight) = Font(
    resId = R.font.inter,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", 14f),
    ),
)

/** Fraunces cut for large sizes: display text and milestone numbers. */
val FrauncesDisplay = FontFamily(
    fraunces(FontWeight.Normal, opticalSize = 96f),
    fraunces(FontWeight.SemiBold, opticalSize = 96f),
)

/** Fraunces cut for title sizes. */
val FrauncesText = FontFamily(
    fraunces(FontWeight.Normal, opticalSize = 24f),
    fraunces(FontWeight.SemiBold, opticalSize = 24f),
)

/** Inter for body copy and labels. */
val Inter = FontFamily(
    inter(FontWeight.Normal),
    inter(FontWeight.Medium),
    inter(FontWeight.SemiBold),
)

/** Big milestone numbers ("1,000"), with lining, tabular figures so counts don't jitter. */
val NumberStyle = TextStyle(
    fontFamily = FrauncesDisplay,
    fontWeight = FontWeight.SemiBold,
    fontSize = 96.sp,
    lineHeight = 100.sp,
    letterSpacing = (-1).sp,
    fontFeatureSettings = "lnum, tnum",
)

private fun display(size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = FrauncesDisplay,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

/** Fraunces for display, headline and large titles; Inter for everything else. */
internal val AnyversaryTypography = Typography(
    displayLarge = display(57, 64, tracking = -0.5),
    displayMedium = display(45, 52, tracking = -0.25),
    displaySmall = display(36, 44),
    headlineLarge = display(32, 40),
    headlineMedium = display(28, 36),
    headlineSmall = display(24, 32),
    titleLarge = TextStyle(
        fontFamily = FrauncesText,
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
