/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.davinkaru.anyversary.resources.no_mail_copied
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_close
import io.github.davinkaru.anyversary.resources.no_mail_body
import io.github.davinkaru.anyversary.resources.no_mail_copy
import io.github.davinkaru.anyversary.resources.no_mail_title
import io.github.davinkaru.anyversary.ui.Feedback
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.rememberAnnouncer
import io.github.davinkaru.anyversary.ui.rememberTextCopier
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * When a feedback email has nowhere to open: the address to write to from any email account, a
 * button that copies it (and says "Copied" for a moment), and Close.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoMailAppSheet(onClose: () -> Unit) {
    val copy = rememberTextCopier()
    val announce = rememberAnnouncer()
    val copied = stringResource(Res.string.no_mail_copied)
    val edge = palette.controlEdge
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Close slides the sheet away first, as a swipe down does.
    val close: () -> Unit = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } }
    // "Copied" stands in for the button's words for 2 s after each tap; nothing moves.
    var copiedAt by remember { mutableIntStateOf(0) }
    LaunchedEffect(copiedAt) {
        val tap = copiedAt
        if (tap > 0) {
            delay(COPIED_FOR_MS)
            // A new tap restarts this effect anyway; checked as well, to be safe.
            if (copiedAt == tap) copiedAt = 0
        }
    }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.raised,
        contentColor = palette.text,
        scrimColor = palette.background.copy(alpha = 0.72f),
        dragHandle = { BottomSheetDefaults.DragHandle(width = 40.dp, height = 4.dp, color = edge) },
        modifier = Modifier.topEdge(edge, 28.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(Res.string.no_mail_title),
                style = TextStyle(fontFamily = frauncesText(), fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 29.sp),
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            AddressSentence()
            PrimaryButton(
                stringResource(if (copiedAt > 0) Res.string.no_mail_copied else Res.string.no_mail_copy),
                onClick = {
                    copy(Feedback.ADDRESS)
                    copiedAt++
                    // Said once per tap; going back to the button's words isn't announced.
                    announce(copied)
                },
            )
            QuietButton(stringResource(Res.string.action_close), onClick = close, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** How long "Copied" shows on the button. */
private const val COPIED_FOR_MS = 2_000L

/**
 * "Write to us from any email account at <address>." with the address in bold. The address may
 * break only after its "@", never inside either half; at the largest text sizes, where a half is
 * wider than the sheet, the address alone gets just small enough for its wider half to fit a line.
 */
@Composable
private fun AddressSentence() {
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp)
    val strong = SpanStyle(color = palette.text, fontWeight = FontWeight.SemiBold)
    val sentence = stringResource(Res.string.no_mail_body, Feedback.ADDRESS)
    val at = sentence.indexOf(Feedback.ADDRESS)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = constraints.maxWidth.toFloat()
        // The wider half, as one unbroken line, with the punctuation that follows it (".").
        val tail = if (at < 0) "" else sentence.substring(at + Feedback.ADDRESS.length).takeWhile { !it.isWhitespace() && !it.isLetterOrDigit() }
        val widest = remember(measurer, available, style, tail) {
            addressHalves(Feedback.ADDRESS, tail).maxOf { half ->
                measurer.measure(half, style.merge(strong), maxLines = 1, softWrap = false).size.width.toFloat()
            }
        }
        val scale = fitScale(widest, available)
        Text(
            buildAnnotatedString {
                if (at < 0) {
                    append(sentence)
                } else {
                    append(sentence.substring(0, at))
                    withStyle(strong.copy(fontSize = style.fontSize * scale)) { append(breakableAfterAt(Feedback.ADDRESS)) }
                    append(sentence.substring(at + Feedback.ADDRESS.length))
                }
            },
            style = style,
            color = palette.textOnTint,
            // Read as written: the break mark after the "@" is silent anyway.
            modifier = Modifier.semantics { contentDescription = sentence },
        )
    }
}

/** A zero-width space after the "@": the one place the address may break. */
internal fun breakableAfterAt(address: String): String = address.replaceFirst("@", "@\u200B")

/** The address's two halves as they may sit on separate lines: "name@" and "domain" plus [tail]. */
internal fun addressHalves(address: String, tail: String = ""): List<String> {
    val at = address.indexOf('@')
    return if (at < 0) listOf(address + tail) else listOf(address.substring(0, at + 1), address.substring(at + 1) + tail)
}

/** How much to shrink text [widest] px wide to fit [available] px: 1 when it already fits. */
internal fun fitScale(widest: Float, available: Float): Float =
    if (widest <= 0f || available <= 0f || widest <= available) 1f else available / widest * FIT_MARGIN

/** A little under the exact fit, so rounding and the plain punctuation after it never tip it over. */
private const val FIT_MARGIN = 0.97f
