/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.core.moment.Moment
import io.github.davinkaru.anyversary.core.moment.MomentRepository
import kotlinx.coroutines.CancellationException

/**
 * [MomentRepository.saveAll], saying whether it worked instead of throwing: a file that can't be
 * saved (a full disk) or read leaves the moments as they were.
 */
suspend fun MomentRepository.trySaveAll(moments: List<Moment>): Boolean = try {
    saveAll(moments)
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    false
}
