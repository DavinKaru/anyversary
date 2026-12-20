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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.onboarding_snippet_description
import io.github.davinkaru.anyversary.resources.onboarding_snippet_1
import io.github.davinkaru.anyversary.resources.onboarding_snippet_2
import io.github.davinkaru.anyversary.resources.onboarding_snippet_3
import io.github.davinkaru.anyversary.resources.onboarding_snippet_4
import io.github.davinkaru.anyversary.resources.onboarding_snippet_5
import io.github.davinkaru.anyversary.resources.onboarding_snippet_6
import io.github.davinkaru.anyversary.resources.onboarding_snippet_7
import io.github.davinkaru.anyversary.resources.onboarding_snippet_8
import io.github.davinkaru.anyversary.resources.onboarding_snippet_9
import io.github.davinkaru.anyversary.resources.onboarding_snippet_10
import io.github.davinkaru.anyversary.resources.onboarding_snippet_11
import io.github.davinkaru.anyversary.resources.onboarding_snippet_12
import io.github.davinkaru.anyversary.resources.onboarding_snippet_13
import io.github.davinkaru.anyversary.resources.onboarding_snippet_14
import io.github.davinkaru.anyversary.resources.onboarding_snippet_15
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_1
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_2
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_3
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_4
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_5
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_6
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_7
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_8
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_9
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_10
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_11
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_12
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_13
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_14
import io.github.davinkaru.anyversary.resources.onboarding_snippet_when_15
import io.github.davinkaru.anyversary.ui.illustration.Illustration
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One row of the snippet: its sentence, when it falls, colour and illustration. */
internal class SnippetRow(val text: StringResource, val whenItFalls: StringResource, val colour: MomentColour, val illustration: String)

/**
 * Fifteen moments, newest first: a few still to come, then back into the past, ending on the three
 * the snippet comes to rest on.
 */
internal val SNIPPET_ROWS = listOf(
    SnippetRow(Res.string.onboarding_snippet_1, Res.string.onboarding_snippet_when_1, MomentColour.ROSE, "balloons"),
    SnippetRow(Res.string.onboarding_snippet_2, Res.string.onboarding_snippet_when_2, MomentColour.AMBER, "keys"),
    SnippetRow(Res.string.onboarding_snippet_3, Res.string.onboarding_snippet_when_3, MomentColour.SKY, "plane"),
    SnippetRow(Res.string.onboarding_snippet_4, Res.string.onboarding_snippet_when_4, MomentColour.ROSE, "cake"),
    SnippetRow(Res.string.onboarding_snippet_5, Res.string.onboarding_snippet_when_5, MomentColour.SAGE, "sprout"),
    SnippetRow(Res.string.onboarding_snippet_6, Res.string.onboarding_snippet_when_6, MomentColour.LILAC, "rings"),
    SnippetRow(Res.string.onboarding_snippet_7, Res.string.onboarding_snippet_when_7, MomentColour.LILAC, "book"),
    SnippetRow(Res.string.onboarding_snippet_8, Res.string.onboarding_snippet_when_8, MomentColour.SAGE, "medal"),
    SnippetRow(Res.string.onboarding_snippet_9, Res.string.onboarding_snippet_when_9, MomentColour.AMBER, "dog"),
    SnippetRow(Res.string.onboarding_snippet_10, Res.string.onboarding_snippet_when_10, MomentColour.SAGE, "gradcap"),
    SnippetRow(Res.string.onboarding_snippet_11, Res.string.onboarding_snippet_when_11, MomentColour.SAND, "sprig"),
    SnippetRow(Res.string.onboarding_snippet_12, Res.string.onboarding_snippet_when_12, MomentColour.ROSE, "guitar"),
    SnippetRow(Res.string.onboarding_snippet_13, Res.string.onboarding_snippet_when_13, MomentColour.LILAC, "hearts"),
    SnippetRow(Res.string.onboarding_snippet_14, Res.string.onboarding_snippet_when_14, MomentColour.AMBER, "shoe"),
    SnippetRow(Res.string.onboarding_snippet_15, Res.string.onboarding_snippet_when_15, MomentColour.SKY, "house"),
)

/** How many rows the window shows. */
private const val WINDOW_ROWS = 3

/** The number and its unit ("1,000 days", or just "5" in "Mia turns 5"): the part to colour. */
private val NUMBER = Regex("[0-9][0-9,]*(?: (?:days?|weeks?|months?|years?|full moons?)\\b)?")

/**
 * Onboarding's timeline snippet: fifteen moments in the Timeline's own style (the thread, a still
 * illustration on each row, the number and its unit in the moment's colour, when it falls on the
 * right) in a window three rows tall with faded edges. It holds for 1.6 s, then glides down the thread over about
 * 3.4 s (quick at first, then a long settle) to rest on the last three. It plays once. With
 * reduced motion it shows the last three straight away. Screen readers hear one description of
 * those three.
 */
@Composable
internal fun OnboardingTimeline(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current
    // Rows keep one height (room for two lines) so the window is exactly three rows, at any text size.
    val rowHeight = 72.dp * density.fontScale.coerceAtLeast(1f)
    val travel = with(density) { (rowHeight * (SNIPPET_ROWS.size - WINDOW_ROWS)).toPx() }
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
                    Brush.verticalGradient(0f to Color.Transparent, 0.22f to Color.Black, 0.82f to Color.Black, 1f to Color.Transparent),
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
                    val x = 20.dp.toPx()
                    drawLine(thread, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                },
        ) {
            SNIPPET_ROWS.forEach { row -> SnippetLine(row, rowHeight) }
        }
    }
}

@Composable
private fun SnippetLine(row: SnippetRow, height: androidx.compose.ui.unit.Dp) {
    val colour = row.colour.toColor()
    val text = stringResource(row.text)
    val number = NUMBER.find(text)
    Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically) {
        // A 40 dp column with the thread through its middle and a 36 dp disc over it.
        Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(36.dp).background(palette.background, CircleShape), contentAlignment = Alignment.Center) {
                Illustration(row.illustration, colour, Modifier.size(30.dp), still = true)
            }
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
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 23.sp),
            color = palette.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            stringResource(row.whenItFalls),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = palette.textSecondary,
            maxLines = 1,
        )
    }
}
