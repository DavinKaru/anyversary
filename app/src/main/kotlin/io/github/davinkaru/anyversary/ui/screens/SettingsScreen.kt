package io.github.davinkaru.anyversary.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.davinkaru.anyversary.R
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import io.github.davinkaru.anyversary.data.TransferResult
import io.github.davinkaru.anyversary.data.exportFileName
import io.github.davinkaru.anyversary.data.exportMoments
import io.github.davinkaru.anyversary.data.importMoments
import io.github.davinkaru.anyversary.momentRepository
import io.github.davinkaru.anyversary.ui.MomentsState
import io.github.davinkaru.anyversary.ui.rememberMoments
import io.github.davinkaru.anyversary.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

/**
 * Settings. The app-wide settings screen isn't designed yet (docs/DECISIONS.md § 16); for now it
 * holds export and import of moments, and shows the motion setting.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { context.momentRepository }
    val moments by rememberMoments(repository)
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<TransferResult?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MOMENTS_FILE_TYPE),
    ) { uri ->
        if (uri != null) scope.launch { result = exportMoments(context.contentResolver, uri, repository) }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch { result = importMoments(context.contentResolver, uri, repository) }
    }

    PlaceholderScreen(
        title = stringResource(R.string.settings),
        description = stringResource(R.string.settings_placeholder),
        onBack = onBack,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = when (val state = moments) {
                    MomentsState.Loading -> ""
                    is MomentsState.Loaded -> pluralStringResource(R.plurals.moments_saved, state.moments.size, state.moments.size)
                    is MomentsState.Unreadable -> stringResource(R.string.moments_unreadable)
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.export_explainer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { exportLauncher.launch(exportFileName()) },
                    enabled = moments is MomentsState.Loaded,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.export_moments), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(IMPORT_FILE_TYPES) },
                    enabled = moments is MomentsState.Loaded,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.import_moments), style = MaterialTheme.typography.labelLarge)
                }
            }
            result?.let { TransferMessage(it) }
            Text(
                text = stringResource(
                    if (LocalReducedMotion.current) R.string.settings_motion_reduced else R.string.settings_motion_full,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransferMessage(result: TransferResult) {
    val text = when (result) {
        is TransferResult.Exported -> pluralStringResource(R.plurals.moments_exported, result.count, result.count)
        is TransferResult.Imported -> pluralStringResource(R.plurals.moments_imported, result.count, result.count)
        is TransferResult.Unreadable -> stringResource(
            when (result.problem) {
                MomentsFileException.Problem.NOT_A_MOMENTS_FILE -> R.string.import_not_moments
                MomentsFileException.Problem.NEWER_VERSION -> R.string.import_newer_version
                MomentsFileException.Problem.DAMAGED -> R.string.import_damaged
            },
        )
        TransferResult.Failed -> stringResource(R.string.transfer_failed)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private const val MOMENTS_FILE_TYPE = "application/json"

// Some file managers label .json files as plain text or as generic data, so accept those too.
// The file's contents are checked when it's read.
private val IMPORT_FILE_TYPES = arrayOf("application/json", "text/plain", "application/octet-stream")
