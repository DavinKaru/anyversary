/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import io.github.davinkaru.anyversary.data.TransferResult
import io.github.davinkaru.anyversary.data.rememberMomentsFilePicker
import io.github.davinkaru.anyversary.resources.*
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Settings. The app-wide settings screen isn't designed yet; for now it
 * holds export and import of moments, and shows the motion setting.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenMilestones: () -> Unit) {
    val repository = LocalAppServices.current.moments
    val moments by rememberMoments(repository)
    var result by remember { mutableStateOf<TransferResult?>(null) }
    val picker = rememberMomentsFilePicker(repository) { result = it }

    PlaceholderScreen(
        title = stringResource(Res.string.settings),
        description = stringResource(Res.string.settings_placeholder),
        onBack = onBack,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = when (val state = moments) {
                    MomentsState.Loading -> ""
                    is MomentsState.Loaded -> pluralStringResource(Res.plurals.moments_saved, state.moments.size, state.moments.size)
                    is MomentsState.Unreadable -> stringResource(Res.string.moments_unreadable)
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            if (picker != null) {
                Text(
                    text = stringResource(Res.string.export_explainer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = picker.export,
                        enabled = moments is MomentsState.Loaded,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(Res.string.export_moments), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = picker.import,
                        enabled = moments is MomentsState.Loaded,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(Res.string.import_moments), style = MaterialTheme.typography.labelLarge)
                    }
                }
                result?.let { TransferMessage(it) }
            }
            Text(
                text = stringResource(
                    if (LocalReducedMotion.current) Res.string.settings_motion_reduced else Res.string.settings_motion_full,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenMilestones, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.settings_milestones_row), style = MaterialTheme.typography.labelLarge)
            }
            // Debug builds only: the reminder test screen (and the gallery, the perspective preview
            // and "Show onboarding again"). Release builds have no hook, so nothing shows.
            LocalAppServices.current.openDebugTools?.let { open ->
                OutlinedButton(onClick = open, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Developer tools (debug build)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TransferMessage(result: TransferResult) {
    val text = when (result) {
        is TransferResult.Exported -> pluralStringResource(Res.plurals.moments_exported, result.count, result.count)
        is TransferResult.Imported -> pluralStringResource(Res.plurals.moments_imported, result.count, result.count)
        is TransferResult.Unreadable -> stringResource(
            when (result.problem) {
                MomentsFileException.Problem.NOT_A_MOMENTS_FILE -> Res.string.import_not_moments
                MomentsFileException.Problem.NEWER_VERSION -> Res.string.import_newer_version
                MomentsFileException.Problem.DAMAGED -> Res.string.import_damaged
            },
        )
        TransferResult.Failed -> stringResource(Res.string.transfer_failed)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
