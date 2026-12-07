package io.github.davinkaru.anyversary.data

import androidx.compose.runtime.Composable
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.storage.MomentsFileException

/** What happened when moments were exported or imported, for telling the person. */
sealed interface TransferResult {
    data class Exported(val count: Int) : TransferResult
    data class Imported(val count: Int) : TransferResult
    data class Unreadable(val problem: MomentsFileException.Problem) : TransferResult
    data object Failed : TransferResult
}

/** Starts the system file picker to export or import the moments file. */
class MomentsFilePicker(
    val export: () -> Unit,
    val import: () -> Unit,
)

/**
 * Platform seam: export and import through the system file picker, reporting each outcome to
 * [onResult]. Android: the Storage Access Framework. iOS: not built yet (returns `null`, and the
 * Settings screen hides the buttons); it will use `UIDocumentPickerViewController`, alongside the
 * share sheet in Phase 6d.
 */
@Composable
internal expect fun rememberMomentsFilePicker(
    repository: MomentRepository,
    onResult: (TransferResult) -> Unit,
): MomentsFilePicker?
