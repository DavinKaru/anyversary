/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import androidx.compose.ui.window.ComposeUIViewController
import io.github.davinkaru.anyversary.core.storage.FileMomentStore
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import io.github.davinkaru.anyversary.data.LockedMomentRepository
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/** The iOS entry point: the shared UI in a view controller, called from `iosApp/iosApp/ContentView.swift`. */
@Suppress("FunctionName", "unused") // Called from Swift.
fun MainViewController(): UIViewController = ComposeUIViewController { App(IosServices.services) }

/** The app-wide objects on iOS, built once. */
private object IosServices {
    val services: AppServices by lazy {
        AppServices(
            moments = LockedMomentRepository(StoredMomentRepository(FileMomentStore(momentsFileUrl()))),
        )
    }

    /** `Application Support/moments.json`: private to the app, and excluded from backups by the store. */
    @OptIn(ExperimentalForeignApi::class)
    private fun momentsFileUrl(): NSURL {
        val folder = NSFileManager.defaultManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: error("No Application Support folder.")
        return folder.URLByAppendingPathComponent(MOMENTS_FILE_NAME) ?: error("Couldn't build the moments file URL.")
    }

    private const val MOMENTS_FILE_NAME = "moments.json"
}
