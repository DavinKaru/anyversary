/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.ui.screens.settings

import io.github.davinkaru.anyversary.ui.components.WarningGlyph
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.LocalAppServices
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentColour
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import io.github.davinkaru.anyversary.data.TransferResult
import io.github.davinkaru.anyversary.data.rememberMomentsFilePicker
import io.github.davinkaru.anyversary.resources.Res
import io.github.davinkaru.anyversary.resources.action_cancel
import io.github.davinkaru.anyversary.resources.backup_body
import io.github.davinkaru.anyversary.resources.backup_delete_all
import io.github.davinkaru.anyversary.resources.backup_delete_note
import io.github.davinkaru.anyversary.resources.backup_no_copy
import io.github.davinkaru.anyversary.resources.backup_no_copy_count
import io.github.davinkaru.anyversary.resources.backup_restore
import io.github.davinkaru.anyversary.resources.backup_restore_note
import io.github.davinkaru.anyversary.resources.backup_save
import io.github.davinkaru.anyversary.resources.delete_all_body
import io.github.davinkaru.anyversary.resources.delete_all_body_plain
import io.github.davinkaru.anyversary.resources.delete_all_confirm
import io.github.davinkaru.anyversary.resources.delete_all_no_copy
import io.github.davinkaru.anyversary.resources.delete_all_save_first
import io.github.davinkaru.anyversary.resources.delete_all_title
import io.github.davinkaru.anyversary.resources.import_damaged
import io.github.davinkaru.anyversary.resources.import_newer_version
import io.github.davinkaru.anyversary.resources.import_not_moments
import io.github.davinkaru.anyversary.resources.list_and
import io.github.davinkaru.anyversary.resources.moments_exported
import io.github.davinkaru.anyversary.resources.moments_imported
import io.github.davinkaru.anyversary.resources.settings_backup
import io.github.davinkaru.anyversary.resources.transfer_failed
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.components.PrimaryButton
import io.github.davinkaru.anyversary.ui.components.QuietButton
import io.github.davinkaru.anyversary.ui.components.RowDivider
import io.github.davinkaru.anyversary.ui.components.SecondaryButton
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.screens.rememberToday
import io.github.davinkaru.anyversary.ui.theme.palette
import io.github.davinkaru.anyversary.ui.theme.toColor
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Back up and restore: why a copy matters, a notice while no copy has been saved, "Save a copy"
 * (export) and "Restore from a copy" (import, which adds and updates but never deletes), then
 * "Delete all moments", which asks first. Works on both platforms: iOS has no system backup at all.
 */
@Composable
fun BackupScreen(onBack: () -> Unit, onDeletedAll: () -> Unit) {
    val services = LocalAppServices.current
    val preferences = services.preferences
    val settings by preferences.settings.collectAsState()
    val state by rememberMoments(services.moments)
    val moments = (state as? MomentsState.Loaded)?.moments.orEmpty()
    val today = rememberToday { services.reminders.today() }
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<TransferResult?>(null) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val picker = rememberMomentsFilePicker(services.moments) { outcome ->
        result = outcome
        if (outcome is TransferResult.Exported) scope.launch { preferences.update { it.copy(lastCopy = today) } }
    }
    val noCopy = settings.lastCopy == null

    SettingsPage(stringResource(Res.string.settings_backup), onBack, fillHeight = true) {
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(Res.string.backup_body),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
            color = palette.textOnTint,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(18.dp))
        if (noCopy && moments.isNotEmpty()) {
            Notice(
                stringResource(Res.string.backup_no_copy),
                pluralStringResource(Res.plurals.backup_no_copy_count, moments.size, moments.size),
            )
            Spacer(Modifier.height(18.dp))
        }
        if (picker != null) {
            PrimaryButton(stringResource(Res.string.backup_save), onClick = picker.export)
            Spacer(Modifier.height(18.dp))
            SecondaryButton(stringResource(Res.string.backup_restore), onClick = picker.import)
            Text(
                stringResource(Res.string.backup_restore_note),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
                color = palette.textSecondary,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
            )
        }
        result?.let {
            Spacer(Modifier.height(12.dp))
            TransferMessage(it)
        }
        Spacer(Modifier.height(18.dp))
        Spacer(Modifier.weight(1f))
        RowDivider()
        Spacer(Modifier.height(10.dp))
        // Flush with the note below: the button's own padding sits outside the text's edge.
        QuietButton(
            stringResource(Res.string.backup_delete_all),
            onClick = { if (moments.isNotEmpty()) confirming = true },
            colour = palette.warning,
            modifier = Modifier.offset(x = (-8).dp),
        )
        Text(
            stringResource(Res.string.backup_delete_note),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
            color = palette.textSecondary,
        )
    }

    if (confirming) {
        DeleteAllSheet(
            moments = moments,
            noCopy = noCopy,
            onSaveFirst = { picker?.export?.invoke() },
            onDelete = {
                confirming = false
                scope.launch {
                    services.deletion.deleteAll()
                    onDeletedAll()
                }
            },
            onCancel = { confirming = false },
        )
    }
}

/**
 * A notice in the warm amber of the moments themselves: something worth doing soon. A warning
 * triangle, the title in cream and the detail below it.
 */
@Composable
private fun Notice(title: String, detail: String) {
    val amber = MomentColour.AMBER.toColor()
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.tintedSurface(amber, 0.08f))
            .border(1.dp, amber.copy(alpha = 0.33f), shape)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WarningGlyph(amber)
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium), color = palette.text)
            Text(detail, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = palette.textOnTint)
        }
    }
}

/** The no-copy warning inside the delete sheet. */
@Composable
private fun SheetNotice(text: String) {
    val amber = MomentColour.AMBER.toColor()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.tintedSurface(amber, 0.18f))
            .border(1.dp, amber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(amber))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.text)
    }
}

/**
 * "Delete all 6 moments?": names up to three real moments, warns when no copy exists, then the
 * buttons safest first: Save a copy first, Delete all (outlined warm red), Cancel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteAllSheet(moments: List<Moment>, noCopy: Boolean, onSaveFirst: () -> Unit, onDelete: () -> Unit, onCancel: () -> Unit) {
    val count = moments.size
    val names = moments.take(3).map { it.title }
    val named = when (names.size) {
        0 -> null
        1 -> names[0]
        else -> stringResource(Res.string.list_and, names.dropLast(1).joinToString(", "), names.last())
    }
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.raised,
        contentColor = palette.text,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                pluralStringResource(Res.plurals.delete_all_title, count, count),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                if (named != null) stringResource(Res.string.delete_all_body, named) else stringResource(Res.string.delete_all_body_plain),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textOnTint,
            )
            if (noCopy) SheetNotice(stringResource(Res.string.delete_all_no_copy))
            Spacer(Modifier.height(4.dp))
            if (noCopy) {
                PrimaryButton(stringResource(Res.string.delete_all_save_first), onClick = onSaveFirst)
            } else {
                SecondaryButton(stringResource(Res.string.delete_all_save_first), onClick = onSaveFirst)
            }
            SecondaryButton(
                pluralStringResource(Res.plurals.delete_all_confirm, count, count),
                onClick = onDelete,
                edge = palette.warning,
                contentColour = palette.warning,
            )
            QuietButton(stringResource(Res.string.action_cancel), onClick = onCancel, modifier = Modifier.align(Alignment.CenterHorizontally))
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
        color = palette.text,
        modifier = Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
}
