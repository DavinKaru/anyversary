/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

import io.github.davinkaru.anyversary.core.storage.MomentsFileException

/**
 * Where moments are kept. On Android it is a file on the phone; nothing ever leaves the device
 * except through an export the person makes themselves.
 *
 * Functions suspend because storage may be slow. Moments come back in the order they were added.
 */
interface MomentRepository {
    /** Every moment. */
    suspend fun list(): List<Moment>

    /** The moment with [id], or `null` if there is none. */
    suspend fun get(id: MomentId): Moment?

    /** Adds a new moment. Fails if a moment with the same id already exists. */
    suspend fun add(moment: Moment)

    /** Replaces the moment with the same id. Fails if there is none. */
    suspend fun update(moment: Moment)

    /** Deletes the moment with [id]. Returns `false` if there was none. */
    suspend fun delete(id: MomentId): Boolean

    /**
     * Saves several moments at once, for an import: moments with a new id are added, and moments
     * with an existing id replace it. Nothing is deleted.
     */
    suspend fun saveAll(moments: List<Moment>)

    /**
     * Calls [listener] with every moment straight away, and again after every change, until the
     * returned [Subscription] is cancelled.
     */
    suspend fun observe(listener: MomentsListener): Subscription

    /**
     * Like [observe], but if the saved moments can't be read it calls [onUnreadable] instead of
     * failing, and keeps listening: once moments are saved again (a restore), [listener] hears them.
     */
    suspend fun follow(listener: MomentsListener, onUnreadable: (MomentsFileException) -> Unit): Subscription =
        try {
            observe(listener)
        } catch (e: MomentsFileException) {
            onUnreadable(e)
            Subscription { }
        }
}

/** Told about every moment whenever they change. */
fun interface MomentsListener {
    fun onChanged(moments: List<Moment>)
}

/** Stops a [MomentRepository.observe] listener. */
fun interface Subscription {
    fun cancel()
}
