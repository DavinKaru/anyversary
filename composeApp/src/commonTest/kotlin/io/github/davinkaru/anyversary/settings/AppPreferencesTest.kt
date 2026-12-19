/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.settings

import io.github.davinkaru.anyversary.core.settings.AppSettingsFile
import io.github.davinkaru.anyversary.core.storage.MomentStore
import io.github.davinkaru.anyversary.core.storage.MomentStoreException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppPreferencesTest {
    /** A settings file in memory whose writes fail while [failing] is set. */
    private class FlakyStore : MomentStore {
        var failing = true
        var text: String? = null
        override suspend fun read(): String? = text
        override suspend fun write(text: String) {
            if (failing) throw MomentStoreException("Couldn't save the settings file: the disk is full.")
            this.text = text
        }
    }

    /** Runs a block that never suspends: the store is in memory and the context is the caller's. */
    private fun runInMemory(block: suspend () -> Unit) {
        var result: Result<Unit>? = null
        block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        assertNotNull(result, "The block suspended.").getOrThrow()
    }

    @Test
    fun aSaveThatFailsKeepsTheChangeAndDoesNotThrow() = runInMemory {
        val store = FlakyStore()
        val preferences = AppPreferences(store, io = EmptyCoroutineContext)

        preferences.update { it.copy(extrasTipDone = true) }

        assertTrue(preferences.settings.value.extrasTipDone)
        assertEquals(null, store.text)
    }

    @Test
    fun theNextChangeSavesEverythingOnceSavingWorksAgain() = runInMemory {
        val store = FlakyStore()
        val preferences = AppPreferences(store, io = EmptyCoroutineContext)
        preferences.update { it.copy(extrasTipDone = true) }

        store.failing = false
        preferences.update { it.copy(higherContrast = true) }

        val saved = AppSettingsFile.decode(store.text)
        assertTrue(saved.extrasTipDone)
        assertTrue(saved.higherContrast)
    }
}
