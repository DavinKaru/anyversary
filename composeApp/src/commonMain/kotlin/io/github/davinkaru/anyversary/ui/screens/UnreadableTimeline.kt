/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.moments_newer_version
import io.github.davinkaru.anyversary.resources.moments_unreadable
import io.github.davinkaru.anyversary.resources.settings_backup
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.components.UnreadableFileGlyph
import io.github.davinkaru.anyversary.ui.theme.frauncesText
import io.github.davinkaru.anyversary.ui.theme.palette
import org.jetbrains.compose.resources.stringResource

/**
 * Home when the saved moments file can't be read, in the middle of the page: a file with a cross,
 * what happened (nothing has been changed or deleted), and Back up and restore. A file saved by a
 * newer version of the app asks for an update instead. The file itself is left as it is.
 */
@Composable
internal fun UnreadableTimeline(padding: PaddingValues, newerVersion: Boolean, onOpenBackup: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // At least the page's height, so it sits in the middle; it scrolls at large text.
                .heightIn(min = maxHeight)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            UnreadableFileGlyph(palette.textSecondary, Modifier.size(40.dp).clearAndSetSemantics { })
            Text(
                stringResource(if (newerVersion) Res.string.moments_newer_version else Res.string.moments_unreadable),
                style = TextStyle(fontFamily = frauncesText(), fontSize = 21.sp, lineHeight = 29.sp),
                color = palette.text,
                textAlign = TextAlign.Center,
                // Announced when it appears; the button isn't read with it.
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            // As wide as its words, as drawn.
            SecondaryButton(stringResource(Res.string.settings_backup), onClick = onOpenBackup, modifier = Modifier.width(IntrinsicSize.Max))
        }
    }
}
