/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.moment.MomentsListener
import io.github.davinkaru.anyversary.core.moment.Subscription
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Where the moments file lives. On Android this is a file written atomically; in tests it is
 * memory. Implementations replace the whole text on every write, all or nothing.
 */
interface MomentStore {
    /** The stored text, or `null` if nothing has been saved yet. */
    suspend fun read(): String?

    /** Replaces the stored text. */
    suspend fun write(text: String)

    /**
     * Moves what's stored aside, into the same folder, as [baseName] plus ".json" (or "-2.json",
     * "-3.json" if that's taken), leaving nothing stored. A rename on the same volume, so it either
     * happens whole or not at all, and nothing is ever overwritten. Returns the name it was given.
     * Throws [MomentStoreException] if it couldn't; then nothing has changed.
     */
    suspend fun setAside(baseName: String): String

    /**
     * Undoes [setAside]: moves the file set aside as [name] back to where it was. Only called when
     * nothing has been stored since, so nothing is overwritten. Throws [MomentStoreException] if
     * it couldn't.
     */
    suspend fun putBack(name: String)
}

/** The first free name for a file set aside as [baseName]: "x.json", then "x-2.json", "x-3.json"… */
internal fun setAsideName(baseName: String, taken: (String) -> Boolean): String =
    generateSequence(1) { it + 1 }.map { if (it == 1) "$baseName.json" else "$baseName-$it.json" }.first { !taken(it) }

/** A [MomentStore] couldn't read or write its file. */
class MomentStoreException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A [MomentStore] in memory, for tests and previews. */
class InMemoryMomentStore(var text: String? = null) : MomentStore {
    /** What was set aside, by name. */
    val asideFiles = linkedMapOf<String, String>()

    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }

    override suspend fun setAside(baseName: String): String {
        val current = text ?: throw MomentStoreException("There's nothing to set aside.")
        val name = setAsideName(baseName) { it in asideFiles }
        asideFiles[name] = current
        text = null
        return name
    }

    override suspend fun putBack(name: String) {
        if (text != null) throw MomentStoreException("Something is stored; putting back would overwrite it.")
        text = asideFiles.remove(name) ?: throw MomentStoreException("Nothing was set aside as $name.")
    }
}

/**
 * A [MomentRepository] kept in a [MomentStore] as a [MomentsFile].
 *
 * Moments are read once and cached; every change rewrites the whole file. If the stored file
 * can't be read, every call fails with [MomentsFileException] and the file is never overwritten,
 * so it can still be recovered. The one way past it is restoring a copy ([saveAll]): a damaged
 * file is first set aside next to it, kept as it was; a file from a newer version is left alone.
 *
 * Not thread-safe: callers must make one call at a time (the Android app wraps it in a lock).
 */
class StoredMomentRepository(
    private val store: MomentStore,
    /** Today, for naming a file that's set aside. */
    private val today: () -> LocalDate = { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date },
) : MomentRepository {
    private var cache: List<Moment>? = null
    private val listeners = mutableListOf<MomentsListener>()

    override suspend fun list(): List<Moment> = load()

    override suspend fun get(id: MomentId): Moment? = load().firstOrNull { it.id == id }

    override suspend fun add(moment: Moment) {
        val moments = load()
        require(moments.none { it.id == moment.id }) { "A moment with id ${moment.id} already exists." }
        save(moments + moment)
    }

    override suspend fun update(moment: Moment) {
        val moments = load()
        val index = moments.indexOfFirst { it.id == moment.id }
        require(index >= 0) { "There is no moment with id ${moment.id}." }
        save(moments.toMutableList().apply { set(index, moment) })
    }

    override suspend fun delete(id: MomentId): Boolean {
        val moments = load()
        if (moments.none { it.id == id }) return false
        save(moments.filterNot { it.id == id })
        return true
    }

    override suspend fun saveAll(moments: List<Moment>) {
        if (moments.isEmpty()) return
        val incoming = moments.associateBy { it.id }
        require(incoming.size == moments.size) { "The moments to save share an id." }
        val existing = try {
            load()
        } catch (e: MomentsFileException) {
            // Saved by a newer version of the app: that version can still read it, so it's left
            // exactly where it is, and the person is told to update.
            if (e.problem == MomentsFileException.Problem.NEWER_VERSION) throw e
            // Damaged: it's set aside next to it, never overwritten, and the copy becomes the
            // moments. If it can't be set aside, this throws and nothing changes.
            val aside = store.setAside("$UNREADABLE_PREFIX${today()}")
            try {
                save(moments)
            } catch (failure: Exception) {
                // Couldn't write the copy (a full phone, say): put the old file back, so what
                // the person is told, that nothing changed, is true.
                try {
                    store.putBack(aside)
                } catch (alsoFailed: Exception) {
                    failure.addSuppressed(alsoFailed)
                }
                throw failure
            }
            return
        }
        val replaced = existing.map { incoming[it.id] ?: it }
        val added = moments.filter { new -> existing.none { it.id == new.id } }
        save(replaced + added)
    }

    override suspend fun observe(listener: MomentsListener): Subscription {
        val moments = load()
        listeners += listener
        listener.onChanged(moments)
        return Subscription { listeners -= listener }
    }

    override suspend fun follow(listener: MomentsListener, onUnreadable: (MomentsFileException) -> Unit): Subscription {
        listeners += listener
        try {
            listener.onChanged(load())
        } catch (e: MomentsFileException) {
            // Still listening: once moments are saved again (a restore), they're heard.
            onUnreadable(e)
        } catch (e: Throwable) {
            listeners -= listener
            throw e
        }
        return Subscription { listeners -= listener }
    }

    companion object {
        /** How a moments file that couldn't be read is named when it's set aside: "moments.unreadable-2026-12-20". */
        const val UNREADABLE_PREFIX = "moments.unreadable-"
    }

    private suspend fun load(): List<Moment> =
        cache ?: (store.read()?.let(MomentsFile::decode) ?: emptyList()).also { cache = it }

    private suspend fun save(moments: List<Moment>) {
        store.write(MomentsFile.encode(moments))
        cache = moments
        listeners.toList().forEach { it.onChanged(moments) }
    }
}
