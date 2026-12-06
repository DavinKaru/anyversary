package io.github.davinkaru.anyversary.data

import android.os.Handler
import android.os.Looper
import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentId
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.moment.MomentsListener
import io.github.davinkaru.anyversary.core.moment.Subscription
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Makes a [MomentRepository] safe to use from anywhere in the app: one call at a time, always off
 * the main thread, with change notifications delivered on the main thread.
 */
class LockedMomentRepository(
    private val delegate: MomentRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : MomentRepository {
    private val mutex = Mutex()
    private val mainThread = Handler(Looper.getMainLooper())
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
        val active = AtomicBoolean(true)
        val inner = locked {
            delegate.observe { moments ->
                mainThread.post { if (active.get()) listener.onChanged(moments) }
            }
        }
        return Subscription {
            active.set(false)
            scope.launch { locked { inner.cancel() } }
        }
    }
}
