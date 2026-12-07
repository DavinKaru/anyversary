/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import android.app.Application
import io.github.davinkaru.anyversary.core.storage.AtomicFileMomentStore
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import io.github.davinkaru.anyversary.data.LockedMomentRepository
import java.io.File

/** Builds the app-wide [AppServices] once. Plain construction, no dependency-injection framework. */
class AnyversaryApplication : Application() {

    val services: AppServices by lazy {
        AppServices(
            moments = LockedMomentRepository(
                StoredMomentRepository(AtomicFileMomentStore(File(filesDir, MOMENTS_FILE_NAME))),
            ),
        )
    }

    companion object {
        /**
         * The moments file, in the app's private files folder. Named in
         * `res/xml/data_extraction_rules.xml` and `res/xml-v28/backup_rules.xml`, which allow it in
         * phone-to-phone transfers only.
         */
        const val MOMENTS_FILE_NAME = "moments.json"
    }
}
