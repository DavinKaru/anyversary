package io.github.davinkaru.anyversary

import android.app.Application
import android.content.Context
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import io.github.davinkaru.anyversary.core.storage.StoredMomentRepository
import io.github.davinkaru.anyversary.data.AtomicFileMomentStore
import io.github.davinkaru.anyversary.data.LockedMomentRepository
import java.io.File

/** Holds the app-wide objects. Plain construction, no dependency-injection framework. */
class AnyversaryApplication : Application() {

    /** Every moment, kept in [MOMENTS_FILE_NAME] in the app's private storage. */
    val moments: MomentRepository by lazy {
        LockedMomentRepository(
            StoredMomentRepository(AtomicFileMomentStore(File(filesDir, MOMENTS_FILE_NAME))),
        )
    }

    companion object {
        /**
         * The moments file. Named in `res/xml/data_extraction_rules.xml` and
         * `res/xml-v28/backup_rules.xml`, which allow it in phone-to-phone transfers only.
         */
        const val MOMENTS_FILE_NAME = "moments.json"
    }
}

/** The app's [MomentRepository]. */
val Context.momentRepository: MomentRepository
    get() = (applicationContext as AnyversaryApplication).moments
