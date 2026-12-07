package io.github.davinkaru.anyversary.core.testing

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/**
 * Runs a suspend block that never actually suspends (in-memory stores), with only the standard
 * library, so `core` tests need no coroutines dependency.
 */
fun <T> runSuspend(block: suspend () -> T): T {
    var result: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
    return checkNotNull(result) { "The block suspended; runSuspend only supports blocks that don't." }.getOrThrow()
}

/** [runSuspend] for a test body: always returns Unit, because JUnit 4 test methods must be void. */
fun suspendTest(block: suspend () -> Unit) = runSuspend(block)
