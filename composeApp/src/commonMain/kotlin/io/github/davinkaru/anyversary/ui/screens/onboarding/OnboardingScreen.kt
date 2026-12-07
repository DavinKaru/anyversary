/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import io.github.davinkaru.anyversary.ui.components.StepGlyphKind
import io.github.davinkaru.anyversary.ui.components.StepGlyph
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.app_name
import io.github.davinkaru.anyversary.resources.onboarding_add_first
import io.github.davinkaru.anyversary.resources.onboarding_begin
import io.github.davinkaru.anyversary.resources.onboarding_does_body
import io.github.davinkaru.anyversary.resources.onboarding_does_headline
import io.github.davinkaru.anyversary.resources.onboarding_does_step1_body
import io.github.davinkaru.anyversary.resources.onboarding_does_step1_title
import io.github.davinkaru.anyversary.resources.onboarding_does_step2_body
import io.github.davinkaru.anyversary.resources.onboarding_does_step2_title
import io.github.davinkaru.anyversary.resources.onboarding_does_step3_body
import io.github.davinkaru.anyversary.resources.onboarding_does_step3_title
import io.github.davinkaru.anyversary.resources.onboarding_look_around
import io.github.davinkaru.anyversary.resources.onboarding_meaning_body
import io.github.davinkaru.anyversary.resources.onboarding_meaning_headline
import io.github.davinkaru.anyversary.resources.onboarding_meaning_row1_detail
import io.github.davinkaru.anyversary.resources.onboarding_meaning_row1_title
import io.github.davinkaru.anyversary.resources.onboarding_meaning_row2_detail
import io.github.davinkaru.anyversary.resources.onboarding_meaning_row2_title
import io.github.davinkaru.anyversary.resources.onboarding_meaning_row3_detail
import io.github.davinkaru.anyversary.resources.onboarding_meaning_row3_title
import io.github.davinkaru.anyversary.resources.onboarding_next
import io.github.davinkaru.anyversary.resources.onboarding_privacy_accounts_body
import io.github.davinkaru.anyversary.resources.onboarding_privacy_accounts_title
import io.github.davinkaru.anyversary.resources.onboarding_privacy_ads_body
import io.github.davinkaru.anyversary.resources.onboarding_privacy_ads_title
import io.github.davinkaru.anyversary.resources.onboarding_privacy_body
import io.github.davinkaru.anyversary.resources.onboarding_privacy_headline
import io.github.davinkaru.anyversary.resources.onboarding_privacy_internet_body
import io.github.davinkaru.anyversary.resources.onboarding_privacy_internet_title
import io.github.davinkaru.anyversary.resources.onboarding_skip
import io.github.davinkaru.anyversary.resources.onboarding_tagline
import io.github.davinkaru.anyversary.resources.page_of
import io.github.davinkaru.anyversary.ui.PlatformBackHandler
import io.github.davinkaru.anyversary.ui.components.PageDots
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.PrivacyGlyph
import io.github.davinkaru.anyversary.ui.components.PrivacyGlyphKind
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.ThreadDot
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import io.github.davinkaru.anyversary.ui.theme.frauncesDisplay
import io.github.davinkaru.anyversary.ui.theme.frauncesItalic
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PAGES = 4

/**
 * The four welcome screens, shown on first launch only: welcome, meaning, what it does, privacy.
 * Swipe between them, or use the buttons. "Skip" and "Look around first" go to the empty timeline
 * ([onDone] with `false`); "Add your first moment" goes to setup ([onDone] with `true`).
 */
@Composable
fun OnboardingScreen(onDone: (addFirstMoment: Boolean) -> Unit) {
    val pager = rememberPagerState { PAGES }
    val page = pager.currentPage
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    // The buttons slide to the next page, or jump there when nothing should move.
    fun goTo(target: Int) {
        scope.launch { if (reduced) pager.scrollToPage(target) else pager.animateScrollToPage(target) }
    }
    PlatformBackHandler(enabled = page > 0) { goTo(page - 1) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(vertical = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            PageDots(
                current = page,
                total = PAGES,
                colour = palette.text,
                label = stringResource(Res.string.page_of, page + 1, PAGES),
            )
            Spacer(Modifier.weight(1f))
            QuietButton(stringResource(Res.string.onboarding_skip), onClick = { onDone(false) }, colour = palette.textSecondary)
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { shown ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = if (shown == 0) Arrangement.Center else Arrangement.Top,
            ) {
                when (shown) {
                    0 -> Welcome()
                    1 -> Meaning()
                    2 -> WhatItDoes()
                    else -> Privacy()
                }
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        ) {
            when (page) {
                0 -> PrimaryButton(stringResource(Res.string.onboarding_begin), onClick = { goTo(1) })
                PAGES - 1 -> {
                    PrimaryButton(stringResource(Res.string.onboarding_add_first), onClick = { onDone(true) })
                    QuietButton(
                        stringResource(Res.string.onboarding_look_around),
                        onClick = { onDone(false) },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
                else -> PrimaryButton(stringResource(Res.string.onboarding_next), onClick = { goTo(page + 1) })
            }
        }
    }
}

@Composable
private fun Welcome() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The thread: three moments on one line, today glowing. Decorative.
        Box(Modifier.size(width = 92.dp, height = 220.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            val line = palette.controlEdge
            Canvas(Modifier.fillMaxSize()) {
                drawLine(line, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 1.5.dp.toPx())
            }
            Column(verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ThreadDot(MomentColour.ROSE.toColor(), glow = false)
                ThreadDot(MomentColour.AMBER.toColor(), glow = true, modifier = Modifier.size(92.dp))
                ThreadDot(MomentColour.LILAC.toColor(), glow = false)
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(Res.string.app_name),
            style = TextStyle(fontFamily = frauncesItalic(), fontStyle = FontStyle.Italic, fontSize = 52.sp, lineHeight = 60.sp),
            color = palette.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.onboarding_tagline),
            style = TextStyle(fontFamily = frauncesText(), fontSize = 22.sp, lineHeight = 30.sp),
            color = palette.textOnTint,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Headline(text: StringResource, body: StringResource) {
    val type = OnboardingType.current()
    Text(
        stringResource(text),
        style = type.headline,
        color = palette.text,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(14.dp))
    Text(stringResource(body), style = type.body, color = palette.textSecondary)
    Spacer(Modifier.height(32.dp))
}

@Composable
private fun Meaning() {
    Headline(Res.string.onboarding_meaning_headline, Res.string.onboarding_meaning_body)
    val rows = listOf(
        Triple(MomentColour.LILAC, Res.string.onboarding_meaning_row1_title, Res.string.onboarding_meaning_row1_detail),
        Triple(MomentColour.AMBER, Res.string.onboarding_meaning_row2_title, Res.string.onboarding_meaning_row2_detail),
        Triple(MomentColour.SKY, Res.string.onboarding_meaning_row3_title, Res.string.onboarding_meaning_row3_detail),
    )
    rows.forEachIndexed { index, (colour, title, detail) ->
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.semantics(mergeDescendants = true) { }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
                Box(Modifier.padding(top = 11.dp).size(10.dp).clip(CircleShape).background(colour.toColor()))
                if (index < rows.lastIndex) Box(Modifier.width(1.5.dp).height(58.dp).background(palette.hairline))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.padding(bottom = 16.dp)) {
                Text(stringResource(title), style = OnboardingType.current().listTitle, color = palette.text)
                Text(stringResource(detail), style = OnboardingType.current().listDetail, color = palette.textSecondary)
            }
        }
    }
}

@Composable
private fun WhatItDoes() {
    Headline(Res.string.onboarding_does_headline, Res.string.onboarding_does_body)
    val steps = listOf(
        Step(StepGlyphKind.BOOKMARK, MomentColour.ROSE, Res.string.onboarding_does_step1_title, Res.string.onboarding_does_step1_body),
        Step(StepGlyphKind.SPARKLE, MomentColour.SAGE, Res.string.onboarding_does_step2_title, Res.string.onboarding_does_step2_body),
        Step(StepGlyphKind.BELL, MomentColour.LILAC, Res.string.onboarding_does_step3_title, Res.string.onboarding_does_step3_body),
    )
    steps.forEachIndexed { index, step ->
        // The row is as tall as its words, so the line runs all the way to the next circle.
        Row(modifier = Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) { }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(44.dp)) {
                StepIcon(step.glyph, step.colour.toColor())
                if (index < steps.lastIndex) Box(Modifier.width(1.5.dp).weight(1f).background(palette.hairline).clearAndSetSemantics { })
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.padding(top = 4.dp, bottom = 20.dp)) {
                Text(stringResource(step.title), style = OnboardingType.current().stepTitle, color = palette.text)
                Text(stringResource(step.body), style = OnboardingType.current().stepBody, color = palette.textSecondary)
            }
        }
    }
}

private class Step(val glyph: StepGlyphKind, val colour: MomentColour, val title: StringResource, val body: StringResource)

@Composable
private fun Privacy() {
    Headline(Res.string.onboarding_privacy_headline, Res.string.onboarding_privacy_body)
    val rows = listOf(
        Triple(PrivacyGlyphKind.NO_INTERNET, Res.string.onboarding_privacy_internet_title, Res.string.onboarding_privacy_internet_body),
        Triple(PrivacyGlyphKind.NO_ACCOUNT, Res.string.onboarding_privacy_accounts_title, Res.string.onboarding_privacy_accounts_body),
        Triple(PrivacyGlyphKind.NO_ADS, Res.string.onboarding_privacy_ads_title, Res.string.onboarding_privacy_ads_body),
    )
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        rows.forEach { (glyph, title, body) ->
            Row(modifier = Modifier.semantics(mergeDescendants = true) { }) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(palette.raised), contentAlignment = Alignment.Center) {
                    PrivacyGlyph(glyph, palette.text)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringResource(title), style = OnboardingType.current().privacyTitle, color = palette.text)
                    Text(stringResource(body), style = OnboardingType.current().privacyBody, color = palette.textSecondary)
                }
            }
        }
    }
}

/**
 * A step's outline icon: 20 dp with a 1.9 dp stroke, centred in a 44 dp circle filled with its
 * colour at 15% and edged at 40%. Decorative: the step's words say it all.
 */
@Composable
private fun StepIcon(glyph: StepGlyphKind, colour: Color) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colour.copy(alpha = 0.15f))
            .border(1.dp, colour.copy(alpha = 0.4f), CircleShape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        StepGlyph(glyph, colour)
    }
}

/**
 * Onboarding's own display scale, larger than the rest of the app: headlines 40, the body paragraph
 * 18, list and step titles 24 in Fraunces, privacy titles 19. All in sp, so they grow with the
 * system text size; the pages scroll rather than clip.
 */
private class OnboardingType(
    val headline: TextStyle,
    val body: TextStyle,
    val listTitle: TextStyle,
    val listDetail: TextStyle,
    val stepTitle: TextStyle,
    val stepBody: TextStyle,
    val privacyTitle: TextStyle,
    val privacyBody: TextStyle,
) {
    companion object {
        @Composable
        fun current(): OnboardingType {
            val display = frauncesText()
            val body = MaterialTheme.typography.bodyLarge
            return OnboardingType(
                headline = TextStyle(fontFamily = frauncesDisplay(), fontSize = 40.sp, lineHeight = 46.sp),
                body = body.copy(fontSize = 18.sp, lineHeight = 27.sp),
                listTitle = TextStyle(fontFamily = display, fontSize = 24.sp, lineHeight = 30.sp),
                listDetail = body.copy(fontSize = 15.sp, lineHeight = 21.sp),
                stepTitle = TextStyle(fontFamily = display, fontSize = 24.sp, lineHeight = 30.sp),
                stepBody = body.copy(fontSize = 16.sp, lineHeight = 23.sp),
                privacyTitle = TextStyle(fontFamily = display, fontSize = 19.sp, lineHeight = 25.sp),
                privacyBody = body.copy(fontSize = 16.sp, lineHeight = 23.sp),
            )
        }
    }
}
