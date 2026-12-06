package io.github.davinkaru.anyversary.data

import android.content.ContentResolver
import android.net.Uri
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.storage.MomentsFile
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate

/** What happened when moments were exported or imported, for telling the person. */
sealed interface TransferResult {
    data class Exported(val count: Int) : TransferResult
    data class Imported(val count: Int) : TransferResult
    data class Unreadable(val problem: MomentsFileException.Problem) : TransferResult
    data object Failed : TransferResult
}

/** Suggested name for an export, for example `anyversary-moments-2026-12-07.json`. */
fun exportFileName(today: LocalDate = LocalDate.now()): String = "anyversary-moments-$today.json"

/** Writes every moment to [uri], a file the person picked, as a version-stamped moments file. */
suspend fun exportMoments(resolver: ContentResolver, uri: Uri, repository: MomentRepository): TransferResult =
    try {
        val moments = repository.list()
        withContext(Dispatchers.IO) {
            val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("Couldn't open $uri")
            out.use { it.write(MomentsFile.encode(moments).encodeToByteArray()) }
        }
        TransferResult.Exported(moments.size)
    } catch (e: MomentsFileException) {
        TransferResult.Unreadable(e.problem) // The moments on the phone couldn't be read.
    } catch (e: IOException) {
        TransferResult.Failed
    } catch (e: SecurityException) {
        TransferResult.Failed
    }

/**
 * Reads a moments file from [uri] and saves its moments: new ones are added, and ones with the
 * same id as a moment already here replace it. Nothing is deleted, and nothing changes unless
 * the whole file reads cleanly.
 */
suspend fun importMoments(resolver: ContentResolver, uri: Uri, repository: MomentRepository): TransferResult =
    try {
        val text = withContext(Dispatchers.IO) {
            val input = resolver.openInputStream(uri) ?: throw IOException("Couldn't open $uri")
            input.use { it.readAtMost(MAX_IMPORT_BYTES) }
        }
        val moments = MomentsFile.decode(text)
        repository.saveAll(moments)
        TransferResult.Imported(moments.size)
    } catch (e: MomentsFileException) {
        TransferResult.Unreadable(e.problem)
    } catch (e: IOException) {
        TransferResult.Failed
    } catch (e: SecurityException) {
        TransferResult.Failed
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
