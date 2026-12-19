/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.settings

import io.github.davinkaru.anyversary.core.settings.AppSettings
import io.github.davinkaru.anyversary.core.settings.AppSettingsFile
import io.github.davinkaru.anyversary.core.storage.MomentStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * The person's app-wide settings, read from [store] (`settings.json`, next to the moments file)
 * and kept as observable state. Until the file has been read, [settings] holds the defaults, so
 * the app can draw straight away. The store is read and written on [io] (a background dispatcher;
 * tests pass their own).
 */
class AppPreferences(private val store: MomentStore, private val io: CoroutineContext = Dispatchers.Default) {
    private val lock = Mutex()
    private val state = MutableStateFlow(AppSettings())
    private var loaded = false

    /** Whether the saved settings have been read. */
    val isLoaded: Boolean get() = loaded

    /** The current settings. */
    val settings: StateFlow<AppSettings> = state.asStateFlow()

    /** Reads the saved settings once. Safe to call more than once. */
    suspend fun load() = lock.withLock {
        if (!loaded) {
            // A settings file that can't be read is not worth stopping the app for: defaults apply.
            val text = try {
                store.read()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            state.value = withContext(io) { AppSettingsFile.decode(text) }
            loaded = true
        }
    }

    /**
     * Changes the settings and saves them. A file that can't be saved isn't worth stopping the app
     * for either: the change still holds while the app runs, and the next change saves the whole
     * file again.
     */
    suspend fun update(change: (AppSettings) -> AppSettings) {
        load()
        lock.withLock {
            val new = change(state.value)
            if (new == state.value) return@withLock
            state.value = new
            try {
                withContext(io) { store.write(AppSettingsFile.encode(new)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Kept in memory only; see above.
            }
        }
    }

    companion object {
        /** The settings file's name, in the same private folder as the moments file. */
        const val FILE_NAME = "settings.json"
    }
}
