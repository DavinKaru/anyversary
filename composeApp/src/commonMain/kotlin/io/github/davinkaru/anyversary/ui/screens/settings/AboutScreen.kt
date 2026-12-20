/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.ui.rememberAnnouncer
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.about_code
import io.github.davinkaru.anyversary.resources.about_credits
import io.github.davinkaru.anyversary.resources.about_facts
import io.github.davinkaru.anyversary.resources.about_facts_value
import io.github.davinkaru.anyversary.resources.about_fonts
import io.github.davinkaru.anyversary.resources.about_fonts_value
import io.github.davinkaru.anyversary.resources.about_icon
import io.github.davinkaru.anyversary.resources.about_ideas
import io.github.davinkaru.anyversary.resources.about_illustrations
import io.github.davinkaru.anyversary.resources.about_illustrations_sub
import io.github.davinkaru.anyversary.resources.about_illustrations_value
import io.github.davinkaru.anyversary.resources.about_licence
import io.github.davinkaru.anyversary.resources.about_licence_sub
import io.github.davinkaru.anyversary.resources.about_licence_value
import io.github.davinkaru.anyversary.resources.about_quotes
import io.github.davinkaru.anyversary.resources.about_quotes_value
import io.github.davinkaru.anyversary.resources.about_report
import io.github.davinkaru.anyversary.resources.about_source
import io.github.davinkaru.anyversary.resources.about_source_value
import io.github.davinkaru.anyversary.resources.about_tagline
import io.github.davinkaru.anyversary.resources.about_title
import io.github.davinkaru.anyversary.resources.app_icon
import io.github.davinkaru.anyversary.resources.app_name
import io.github.davinkaru.anyversary.resources.deck_link_failed
import io.github.davinkaru.anyversary.resources.about_feedback_note
import io.github.davinkaru.anyversary.resources.about_idea
import io.github.davinkaru.anyversary.resources.about_idea_label
import io.github.davinkaru.anyversary.resources.about_idea_sub
import io.github.davinkaru.anyversary.resources.about_rate
import io.github.davinkaru.anyversary.resources.about_rate_label
import io.github.davinkaru.anyversary.resources.about_rate_sub
import io.github.davinkaru.anyversary.resources.about_report_label
import io.github.davinkaru.anyversary.resources.about_report_sub
import io.github.davinkaru.anyversary.resources.settings_version
import io.github.davinkaru.anyversary.ui.components.ChoicesCard
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.Feedback
import io.github.davinkaru.anyversary.ui.deviceDetails
import io.github.davinkaru.anyversary.ui.rememberLinkOpener
import io.github.davinkaru.anyversary.ui.rememberMailOpener
import io.github.davinkaru.anyversary.ui.storeReviewLink
import io.github.davinkaru.anyversary.ui.theme.frauncesItalic
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * About: the app icon (the real asset, never a redrawn copy), the wordmark and line, the version;
 * then Ideas and feedback, Credits, and Code and licences. Feedback goes by email, opened in the
 * person's own mail app, or as an App Store rating (iOS only for now). Every link opens in the
 * browser or the store, and only when tapped.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val services = LocalAppServices.current
    val opener = rememberLinkOpener()
    var linkFailed by remember { mutableStateOf(false) }
    val announce = rememberAnnouncer()
    val linkFailedText = stringResource(Res.string.deck_link_failed)
    fun open(url: String) {
        linkFailed = !opener.open(url)
        // Said on every failed tap: the note is far from the rows, and a repeat changes nothing.
        if (linkFailed) announce(linkFailedText)
    }
    val mail = rememberMailOpener()
    var noMailApp by remember { mutableStateOf(false) }

    if (noMailApp) NoMailAppSheet(onClose = { noMailApp = false })

    SettingsPage(stringResource(Res.string.about_title), onBack) {
        Column(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val shape = RoundedCornerShape(20.dp)
            Image(
                painterResource(Res.drawable.app_icon),
                contentDescription = stringResource(Res.string.about_icon),
                modifier = Modifier.size(88.dp).clip(shape).border(1.dp, palette.text.copy(alpha = 0.12f), shape),
            )
            Text(
                stringResource(Res.string.app_name),
                style = TextStyle(fontFamily = frauncesItalic(), fontStyle = FontStyle.Italic, fontSize = 34.sp, lineHeight = 40.sp),
                color = palette.text,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(Res.string.about_tagline),
                style = TextStyle(fontFamily = frauncesText(), fontSize = 17.sp, lineHeight = 23.sp),
                color = palette.textOnTint,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(Res.string.settings_version, services.version),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.textSecondary,
            )
            if (linkFailed) {
                Text(linkFailedText, style = MaterialTheme.typography.bodyMedium, color = palette.warning)
            }
        }

        GroupLabel(stringResource(Res.string.about_ideas))
        ChoicesCard {
            NavRow(
                stringResource(Res.string.about_report),
                subtitle = stringResource(Res.string.about_report_sub),
                end = RowEnd.MAIL,
                description = stringResource(Res.string.about_report_label),
                onClick = { mail.compose(Feedback.problem(services.version, deviceDetails())) { noMailApp = true } },
            )
            RowDivider()
            NavRow(
                stringResource(Res.string.about_idea),
                subtitle = stringResource(Res.string.about_idea_sub),
                end = RowEnd.MAIL,
                description = stringResource(Res.string.about_idea_label),
                onClick = { mail.compose(Feedback.idea()) { noMailApp = true } },
            )
            val review = storeReviewLink
            if (review != null) {
                RowDivider()
                NavRow(
                    stringResource(Res.string.about_rate),
                    subtitle = stringResource(Res.string.about_rate_sub),
                    end = RowEnd.EXTERNAL,
                    description = stringResource(Res.string.about_rate_label),
                    onClick = { open(review) },
                )
            }
        }
        Text(
            stringResource(Res.string.about_feedback_note),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
            color = palette.textSecondary,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
        )

        GroupLabel(stringResource(Res.string.about_credits))
        ChoicesCard {
            NavRow(stringResource(Res.string.about_facts), value = stringResource(Res.string.about_facts_value), onClick = { open("https://www.wikipedia.org/") })
            RowDivider()
            ValueRow(stringResource(Res.string.about_quotes), stringResource(Res.string.about_quotes_value))
            RowDivider()
            ValueRow(stringResource(Res.string.about_fonts), stringResource(Res.string.about_fonts_value))
        }

        GroupLabel(stringResource(Res.string.about_code))
        ChoicesCard {
            NavRow(stringResource(Res.string.about_source), value = stringResource(Res.string.about_source_value), onClick = { open(SOURCE_CODE) })
            RowDivider()
            NavRow(
                stringResource(Res.string.about_licence),
                value = stringResource(Res.string.about_licence_value),
                subtitle = stringResource(Res.string.about_licence_sub),
                onClick = { open("https://mozilla.org/MPL/2.0/") },
            )
            RowDivider()
            NavRow(
                stringResource(Res.string.about_illustrations),
                value = stringResource(Res.string.about_illustrations_value),
                subtitle = stringResource(Res.string.about_illustrations_sub),
                onClick = { open("https://creativecommons.org/publicdomain/zero/1.0/") },
            )
        }
    }
}

/** The source code's home. */
private const val SOURCE_CODE = "https://github.com/DavinKaru/anyversary"
