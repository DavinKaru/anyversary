/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate

/** Android: export and import through the Storage Access Framework's file picker. */
@Composable
internal actual fun rememberMomentsFilePicker(
    repository: MomentRepository,
    onResult: (TransferResult) -> Unit,
): MomentsFilePicker? {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MOMENTS_FILE_TYPE),
    ) { uri ->
        if (uri != null) scope.launch { onResult(exportMoments(resolver, uri, repository)) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { onResult(importMoments(resolver, uri, repository)) }
    }
    return remember(exportLauncher, importLauncher) {
        MomentsFilePicker(
            export = { exportLauncher.launchOrFail(exportFileName(), onResult) },
            import = { importLauncher.launchOrFail(IMPORT_FILE_TYPES, onResult) },
        )
    }
}

/** Opens the system's file picker. If the phone has none, or it won't open, the person is told it didn't work. */
private fun <I> ActivityResultLauncher<I>.launchOrFail(input: I, onResult: (TransferResult) -> Unit) = try {
    launch(input)
} catch (_: Exception) {
    onResult(TransferResult.Failed)
}

/**
 * Runs an export or import and turns what goes wrong into its result. The file belongs to another
 * app (a cloud drive, say), which can throw anything at all, and none of it may close this one.
 */
internal suspend fun transferResult(transfer: suspend () -> TransferResult): TransferResult = try {
    transfer()
} catch (e: CancellationException) {
    throw e
} catch (e: MomentsFileException) {
    TransferResult.Unreadable(e.problem)
} catch (_: Exception) {
    TransferResult.Failed
}

private const val MOMENTS_FILE_TYPE = "application/json"

// Some file managers label .json files as plain text or as generic data, so accept those too.
// The file's contents are checked when it's read.
private val IMPORT_FILE_TYPES = arrayOf("application/json", "text/plain", "application/octet-stream")

/** Suggested name for an export, for example `anyversary-moments-2026-12-07.json`. */
private fun exportFileName(today: LocalDate = LocalDate.now()): String = "anyversary-moments-$today.json"

/** Writes every moment to [uri], a file the person picked, as a version-stamped moments file. */
private suspend fun exportMoments(resolver: ContentResolver, uri: Uri, repository: MomentRepository): TransferResult =
    transferResult {
        val moments = repository.list()
        withContext(Dispatchers.IO) {
            val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("Couldn't open $uri")
            out.use { it.write(MomentsFile.encode(moments).encodeToByteArray()) }
        }
        TransferResult.Exported(moments.size)
    }

/**
 * Reads a moments file from [uri] and saves its moments: new ones are added, and ones with the
 * same id as a moment already here replace it. Nothing is deleted, and nothing changes unless
 * the whole file reads cleanly.
 */
private suspend fun importMoments(resolver: ContentResolver, uri: Uri, repository: MomentRepository): TransferResult =
    transferResult {
        val text = withContext(Dispatchers.IO) {
            val input = resolver.openInputStream(uri) ?: throw IOException("Couldn't open $uri")
            input.use { it.readAtMost(MAX_IMPORT_BYTES) }
        }
        val moments = MomentsFile.decode(text)
        repository.saveAll(moments)
        TransferResult.Imported(moments.size)
    }

/** Moments files are small; refuse anything big enough to be something else entirely. */
private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

// InputStream.readNBytes needs Android 13, so read in chunks.
private fun InputStream.readAtMost(limit: Int): String {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        out.write(buffer, 0, read)
        if (out.size() > limit) {
            throw MomentsFileException(MomentsFileException.Problem.DAMAGED, "The file is larger than $limit bytes.")
        }
    }
    return out.toByteArray().decodeToString()
}
