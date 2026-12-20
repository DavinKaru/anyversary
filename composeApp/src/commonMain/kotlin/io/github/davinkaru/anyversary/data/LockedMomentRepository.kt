/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.moment.MomentsListener
import io.github.davinkaru.anyversary.core.moment.Subscription
import kotlinx.coroutines.CoroutineDispatcher
import io.github.davinkaru.anyversary.core.storage.MomentsFileException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Makes a [MomentRepository] safe to use from anywhere in the app, on Android and iOS: one call at
 * a time, always off the main thread, with change notifications delivered on the main thread.
 */
class LockedMomentRepository(
    private val delegate: MomentRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val main: CoroutineDispatcher = Dispatchers.Main,
) : MomentRepository {
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + io)

    private suspend fun <T> locked(block: suspend () -> T): T =
        withContext(io) { mutex.withLock { block() } }

    override suspend fun list(): List<Moment> = locked { delegate.list() }

    override suspend fun get(id: MomentId): Moment? = locked { delegate.get(id) }

    override suspend fun add(moment: Moment) = locked { delegate.add(moment) }

    override suspend fun update(moment: Moment) = locked { delegate.update(moment) }

    override suspend fun delete(id: MomentId): Boolean = locked { delegate.delete(id) }

    override suspend fun saveAll(moments: List<Moment>) = locked { delegate.saveAll(moments) }

    override suspend fun observe(listener: MomentsListener): Subscription {
        // Only read and written on the main thread, so it needs no further synchronisation.
        var active = true
        val inner = locked {
            delegate.observe { moments ->
                scope.launch(main) { if (active) listener.onChanged(moments) }
            }
        }
        return Subscription {
            scope.launch(main) { active = false }
            scope.launch { locked { inner.cancel() } }
        }
    }

    override suspend fun follow(listener: MomentsListener, onUnreadable: (MomentsFileException) -> Unit): Subscription {
        // As [observe]: one call at a time, and everything heard on the main thread.
        var active = true
        val inner = locked {
            delegate.follow(
                listener = { moments -> scope.launch(main) { if (active) listener.onChanged(moments) } },
                onUnreadable = { e -> scope.launch(main) { if (active) onUnreadable(e) } },
            )
        }
        return Subscription {
            scope.launch(main) { active = false }
            scope.launch { locked { inner.cancel() } }
        }
    }
}
