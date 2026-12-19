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

/**
 * Where the moments file lives. On Android this is a file written atomically; in tests it is
 * memory. Implementations replace the whole text on every write, all or nothing.
 */
interface MomentStore {
    /** The stored text, or `null` if nothing has been saved yet. */
    suspend fun read(): String?

    /** Replaces the stored text. */
    suspend fun write(text: String)
}

/** A [MomentStore] couldn't read or write its file. */
class MomentStoreException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A [MomentStore] in memory, for tests and previews. */
class InMemoryMomentStore(var text: String? = null) : MomentStore {
    override suspend fun read(): String? = text

    override suspend fun write(text: String) {
        this.text = text
    }
}

/**
 * A [MomentRepository] kept in a [MomentStore] as a [MomentsFile].
 *
 * Moments are read once and cached; every change rewrites the whole file. If the stored file
 * can't be read, every call fails with [MomentsFileException] and the file is never overwritten,
 * so a damaged file can still be recovered.
 *
 * Not thread-safe: callers must make one call at a time (the Android app wraps it in a lock).
 */
class StoredMomentRepository(private val store: MomentStore) : MomentRepository {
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
        val existing = load()
        val replaced = existing.map { incoming[it.id] ?: it }
        val added = moments.filter { new -> existing.none { it.id == new.id } }
        save(replaced + added)
    }

    override suspend fun clear() {
        // Read first, so a file that can't be read is never overwritten (see above).
        load()
        save(emptyList())
    }

    override suspend fun observe(listener: MomentsListener): Subscription {
        val moments = load()
        listeners += listener
        listener.onChanged(moments)
        return Subscription { listeners -= listener }
    }

    private suspend fun load(): List<Moment> =
        cache ?: (store.read()?.let(MomentsFile::decode) ?: emptyList()).also { cache = it }

    private suspend fun save(moments: List<Moment>) {
        store.write(MomentsFile.encode(moments))
        cache = moments
        listeners.toList().forEach { it.onChanged(moments) }
    }
}
