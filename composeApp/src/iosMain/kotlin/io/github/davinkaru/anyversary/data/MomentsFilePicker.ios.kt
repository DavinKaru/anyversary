/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import platform.Foundation.NSData
import platform.Foundation.NSNumber
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLFileSizeKey
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject
import kotlin.time.Clock

/**
 * iOS has no system backup of the app's files at all, so this is the person's only way to keep a
 * copy: export writes the moments file and offers it to Files (or any place the person picks);
 * import reads a file picked in Files. Both through `UIDocumentPickerViewController`.
 */
@Composable
internal actual fun rememberMomentsFilePicker(
    repository: MomentRepository,
    onResult: (TransferResult) -> Unit,
): MomentsFilePicker? {
    val scope = rememberCoroutineScope()
    // The picker holds its delegate weakly, so it's kept here.
    val delegate = remember { PickerDelegate() }
    return remember(repository, delegate) {
        MomentsFilePicker(
            export = { scope.launch { export(repository, delegate, onResult) } },
            import = { openImport(scope, repository, delegate, onResult) },
        )
    }
}

private class PickerDelegate : NSObject(), UIDocumentPickerDelegateProtocol {
    var onPicked: ((List<NSURL>) -> Unit)? = null

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        onPicked?.invoke(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
        onPicked = null
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onPicked = null
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private suspend fun export(repository: MomentRepository, delegate: PickerDelegate, onResult: (TransferResult) -> Unit) {
    val moments = try {
        repository.list()
    } catch (e: MomentsFileException) {
        onResult(TransferResult.Unreadable(e.problem))
        return
    }
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + "anyversary-moments-$today.json")
    @Suppress("CAST_NEVER_SUCCEEDS") // A Kotlin String is an NSString on iOS.
    val data = (MomentsFile.encode(moments) as NSString).dataUsingEncoding(NSUTF8StringEncoding)
    if (data == null || !data.writeToURL(url, atomically = true)) {
        onResult(TransferResult.Failed)
        return
    }
    val picker = UIDocumentPickerViewController(forExportingURLs = listOf(url), asCopy = true)
    delegate.onPicked = { onResult(TransferResult.Exported(moments.size)) }
    picker.delegate = delegate
    present(picker) ?: onResult(TransferResult.Failed)
}

private fun openImport(scope: CoroutineScope, repository: MomentRepository, delegate: PickerDelegate, onResult: (TransferResult) -> Unit) {
    // Some apps label .json files as plain text or generic data; the contents are checked when read.
    val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText, UTTypeData), asCopy = true)
    delegate.onPicked = { urls -> urls.firstOrNull()?.let { url -> scope.launch { onResult(importMoments(url, repository)) } } }
    picker.delegate = delegate
    present(picker) ?: onResult(TransferResult.Failed)
}

/**
 * Reads the moments file at [url] and saves its moments. The picker offers any file, so a large one
 * (a video picked by mistake) is refused from its size alone, before it's opened; reading and
 * decoding happen off the main thread, so the screen never waits on them.
 */
@OptIn(BetaInteropApi::class)
internal suspend fun importMoments(url: NSURL, repository: MomentRepository): TransferResult = try {
    val moments = withContext(Dispatchers.IO) {
        val size = fileSize(url)
        if (size == null || size > MAX_IMPORT_BYTES) {
            throw MomentsFileException(MomentsFileException.Problem.DAMAGED, "The file is larger than $MAX_IMPORT_BYTES bytes, or its size is unknown.")
        }
        val data: NSData = NSData.dataWithContentsOfURL(url) ?: throw IllegalStateException("Couldn't read the file.")
        // Checked again: the file could have grown since its size was read.
        if (data.length.toLong() > MAX_IMPORT_BYTES) {
            throw MomentsFileException(MomentsFileException.Problem.DAMAGED, "The file is larger than $MAX_IMPORT_BYTES bytes.")
        }
        val text = NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString() ?: throw IllegalStateException("Not text.")
        MomentsFile.decode(text)
    }
    repository.saveAll(moments)
    TransferResult.Imported(moments.size)
} catch (e: CancellationException) {
    throw e
} catch (e: MomentsFileException) {
    TransferResult.Unreadable(e.problem)
} catch (e: Exception) {
    TransferResult.Failed
}

private const val MAX_IMPORT_BYTES = 5L * 1024 * 1024

/** The size of the file at [url] in bytes, from the file system without opening it; null if unknown. */
@OptIn(ExperimentalForeignApi::class)
internal fun fileSize(url: NSURL): Long? =
    when (val size = url.resourceValuesForKeys(listOf(NSURLFileSizeKey), error = null)?.get(NSURLFileSizeKey)) {
        is NSNumber -> size.longLongValue
        is Number -> size.toLong()
        else -> null
    }

/** Shows [controller] over whatever is showing. Null if there's nothing to show it over. */
private fun present(controller: UIViewController): Unit? {
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
    while (top.presentedViewController != null) top = top.presentedViewController!!
    top.presentViewController(controller, animated = true, completion = null)
    return Unit
}
