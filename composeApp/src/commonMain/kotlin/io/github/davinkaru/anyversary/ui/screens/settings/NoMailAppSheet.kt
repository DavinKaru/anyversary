/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.davinkaru.anyversary.ui.rememberTextCopier
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * When a feedback email has nowhere to open: the address to write to from any email account, a
 * button that copies it, and Close.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoMailAppSheet(onClose: () -> Unit) {
    val copy = rememberTextCopier()
    val edge = palette.controlEdge
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Close slides the sheet away first, as a swipe down does.
    val close: () -> Unit = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } }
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
            // The address stands out in the sentence.
            val sentence = stringResource(Res.string.no_mail_body, Feedback.ADDRESS)
            val at = sentence.indexOf(Feedback.ADDRESS)
            Text(
                buildAnnotatedString {
                    if (at < 0) {
                        append(sentence)
                    } else {
                        append(sentence.substring(0, at))
                        withStyle(SpanStyle(color = palette.text, fontWeight = FontWeight.SemiBold)) { append(Feedback.ADDRESS) }
                        append(sentence.substring(at + Feedback.ADDRESS.length))
                    }
                },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                color = palette.textOnTint,
            )
            PrimaryButton(stringResource(Res.string.no_mail_copy), onClick = { copy(Feedback.ADDRESS) })
            QuietButton(stringResource(Res.string.action_close), onClick = close, modifier = Modifier.fillMaxWidth())
        }
    }
}
