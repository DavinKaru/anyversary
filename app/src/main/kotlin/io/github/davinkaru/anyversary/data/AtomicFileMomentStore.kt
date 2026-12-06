package io.github.davinkaru.anyversary.data

import android.util.AtomicFile
import io.github.davinkaru.anyversary.core.storage.MomentStore
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Keeps the moments file on the phone with Android's [AtomicFile]: a write either completes or
 * leaves the previous file untouched, even if the app is killed halfway.
 *
 * Blocking; call from a background thread (see [LockedMomentRepository]).
 */
class AtomicFileMomentStore(file: File) : MomentStore {
    private val atomicFile = AtomicFile(file)

    override suspend fun read(): String? = try {
        atomicFile.readFully().decodeToString()
    } catch (e: FileNotFoundException) {
        null // Nothing saved yet.
    }

    override suspend fun write(text: String) {
        val out = atomicFile.startWrite()
        try {
            out.write(text.encodeToByteArray())
            atomicFile.finishWrite(out)
        } catch (e: IOException) {
            atomicFile.failWrite(out)
            throw e
        }
    }
}
