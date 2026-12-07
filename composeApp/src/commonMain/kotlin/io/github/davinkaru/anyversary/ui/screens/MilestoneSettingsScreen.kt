/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_back
import io.github.davinkaru.anyversary.resources.milestones_title
import io.github.davinkaru.anyversary.ui.components.BackGlyph
import io.github.davinkaru.anyversary.ui.components.IconButton
import io.github.davinkaru.anyversary.ui.components.MilestoneChoices
import io.github.davinkaru.anyversary.ui.components.MilestonePreview
import io.github.davinkaru.anyversary.ui.theme.palette
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Milestones: the defaults every moment follows unless it has its own choices, with a
 * live preview of 5,000 to 10,000 days. Changes apply at once, and reminders are planned again.
 */
@Composable
fun MilestoneSettingsScreen(onBack: () -> Unit) {
    val services = LocalAppServices.current
    val scope = rememberCoroutineScope()
    val settings by services.preferences.settings.collectAsState()
    // Opening Extras retires the reveal's tip about them for good.
    LaunchedEffect(Unit) {
        if (!services.preferences.settings.value.extrasTipDone) services.preferences.update { it.copy(extrasTipDone = true) }
    }

    Column(Modifier.fillMaxSize().background(palette.background).safeDrawingPadding()) {
        Row(Modifier.padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(stringResource(Res.string.action_back), onBack) { BackGlyph(palette.text) }
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(Res.string.milestones_title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp)) {
            MilestoneChoices(
                rules = settings.milestones,
                onChange = { rules ->
                    scope.launch {
                        services.preferences.update { it.copy(milestones = rules) }
                        services.reminders.refresh()
                    }
                },
            )
            MilestonePreview(settings.milestones, colour = palette.text)
            Spacer(Modifier.height(32.dp))
        }
    }
}
