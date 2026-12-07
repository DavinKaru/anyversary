package io.github.davinkaru.anyversary.data

import androidx.compose.runtime.Composable
import io.github.davinkaru.anyversary.core.moment.MomentRepository

/**
 * iOS: export and import aren't built yet, so Settings hides the buttons. They will use
 * `UIDocumentPickerViewController` (export a file, open a file), alongside the share sheet in Phase 6d.
 */
@Composable
internal actual fun rememberMomentsFilePicker(
    repository: MomentRepository,
    onResult: (TransferResult) -> Unit,
): MomentsFilePicker? = null
