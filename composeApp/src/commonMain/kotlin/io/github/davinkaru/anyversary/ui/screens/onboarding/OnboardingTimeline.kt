/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.reminder.MomentWording
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.onboarding_snippet_1
import io.github.davinkaru.anyversary.resources.onboarding_snippet_10
import io.github.davinkaru.anyversary.resources.onboarding_snippet_11
import io.github.davinkaru.anyversary.resources.onboarding_snippet_12
import io.github.davinkaru.anyversary.resources.onboarding_snippet_13
import io.github.davinkaru.anyversary.resources.onboarding_snippet_14
import io.github.davinkaru.anyversary.resources.onboarding_snippet_15
import io.github.davinkaru.anyversary.resources.onboarding_snippet_2
import io.github.davinkaru.anyversary.resources.onboarding_snippet_3
import io.github.davinkaru.anyversary.resources.onboarding_snippet_4
import io.github.davinkaru.anyversary.resources.onboarding_snippet_5
import io.github.davinkaru.anyversary.resources.onboarding_snippet_6
import io.github.davinkaru.anyversary.resources.onboarding_snippet_7
import io.github.davinkaru.anyversary.resources.onboarding_snippet_8
import io.github.davinkaru.anyversary.resources.onboarding_snippet_9
import io.github.davinkaru.anyversary.resources.onboarding_snippet_description
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One row of the snippet: its sentence, colour, illustration and date. */
private class SnippetRow(val text: StringResource, val colour: MomentColour, val illustration: String, val date: LocalDate)

/** Fifteen moments, ending on the three the snippet comes to rest on. */
private val ROWS = listOf(
    SnippetRow(Res.string.onboarding_snippet_1, MomentColour.ROSE, "cake", LocalDate(2026, 3, 4)),
    SnippetRow(Res.string.onboarding_snippet_2, MomentColour.SAND, "pot", LocalDate(2026, 3, 29)),
    SnippetRow(Res.string.onboarding_snippet_3, MomentColour.SKY, "box", LocalDate(2026, 4, 17)),
    SnippetRow(Res.string.onboarding_snippet_4, MomentColour.ROSE, "balloons", LocalDate(2026, 5, 9)),
    SnippetRow(Res.string.onboarding_snippet_5, MomentColour.AMBER, "keys", LocalDate(2026, 6, 2)),
    SnippetRow(Res.string.onboarding_snippet_6, MomentColour.SAGE, "gradcap", LocalDate(2026, 6, 28)),
    SnippetRow(Res.string.onboarding_snippet_7, MomentColour.LILAC, "footprints", LocalDate(2026, 7, 21)),
    SnippetRow(Res.string.onboarding_snippet_8, MomentColour.LILAC, "hearts", LocalDate(2026, 8, 14)),
    SnippetRow(Res.string.onboarding_snippet_9, MomentColour.SAGE, "lotus", LocalDate(2026, 9, 3)),
    SnippetRow(Res.string.onboarding_snippet_10, MomentColour.SKY, "guitar", LocalDate(2026, 9, 26)),
    SnippetRow(Res.string.onboarding_snippet_11, MomentColour.AMBER, "briefcase", LocalDate(2026, 10, 12)),
    SnippetRow(Res.string.onboarding_snippet_12, MomentColour.SKY, "book", LocalDate(2026, 11, 1)),
    SnippetRow(Res.string.onboarding_snippet_13, MomentColour.LILAC, "rings", LocalDate(2026, 11, 19)),
    SnippetRow(Res.string.onboarding_snippet_14, MomentColour.AMBER, "shoe", LocalDate(2026, 12, 6)),
    SnippetRow(Res.string.onboarding_snippet_15, MomentColour.SKY, "house", LocalDate(2026, 12, 18)),
)

/** How many rows the window shows. */
private const val WINDOW_ROWS = 3

/** The first run of digits (with their commas): the number to colour. */
private val NUMBER = Regex("[0-9][0-9,]*")

/**
 * Onboarding's timeline snippet: fifteen moments in the Timeline's own style (the thread, a still
 * illustration on each row, the number in the moment's colour, the date on the right) in a window
 * three rows tall with faded edges. It holds for 1.6 s, then glides down the thread over about
 * 3.4 s (quick at first, then a long settle) to rest on the last three. It plays once. With
 * reduced motion it shows the last three straight away. Screen readers hear one description of
 * those three.
 */
@Composable
internal fun OnboardingTimeline(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    // Rows keep one height (one line each) so the window is exactly three rows, at any text size.
    val rowHeight = 56.dp * density.fontScale.coerceAtLeast(1f)
    val travel = with(density) { (rowHeight * (ROWS.size - WINDOW_ROWS)).toPx() }
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played || reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (played || reduced) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay(1_600)
        progress.animateTo(1f, tween(3_400, easing = CubicBezierEasing(0.35f, 0f, 0.05f, 1f)))
        played = true
    }
    val description = stringResource(Res.string.onboarding_snippet_description)
    val thread = palette.hairline

    Box(
        modifier
            .fillMaxWidth()
            .height(rowHeight * WINDOW_ROWS)
            .clipToBounds()
            .clearAndSetSemantics { contentDescription = description }
            // Faded top and bottom edges, as on the timeline.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(0f to Color.Transparent, 0.22f to Color.Black, 0.78f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .graphicsLayer { translationY = -travel * progress.value }
                // The thread runs behind every row's illustration.
                .drawBehind {
                    val x = 20.dp.toPx() + 17.dp.toPx()
                    drawLine(thread, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
                },
        ) {
            ROWS.forEach { row -> SnippetLine(row, rowHeight) }
        }
    }
}

@Composable
private fun SnippetLine(row: SnippetRow, height: androidx.compose.ui.unit.Dp) {
    val colour = row.colour.toColor()
    val text = stringResource(row.text)
    val number = NUMBER.find(text)
    Row(
        Modifier.fillMaxWidth().height(height).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).background(palette.background, CircleShape), contentAlignment = Alignment.Center) {
            Illustration(row.illustration, colour, Modifier.size(30.dp), still = true)
        }
        Spacer(Modifier.width(14.dp))
        Text(
            buildAnnotatedString {
                if (number == null) {
                    append(text)
                } else {
                    append(text.substring(0, number.range.first))
                    withStyle(SpanStyle(color = colour, fontWeight = FontWeight.SemiBold)) { append(number.value) }
                    append(text.substring(number.range.last + 1))
                }
            },
            style = TextStyle(fontFamily = frauncesText(), fontSize = 17.sp, lineHeight = 24.sp),
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(MomentWording.shortDate(row.date), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1)
    }
}
