/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import io.github.davinkaru.anyversary.core.moment.MomentRepository

/**
 * "Delete all moments" with an Undo. Deleting first keeps a copy of every moment in [copy], then
 * removes them all, so the timeline empties and their reminders stop straight away. [undo] brings
 * them all back from the copy; [purge] throws the copy away once the Undo has expired. Nothing is
 * gone for good until then.
 */
class PendingDeletion(private val moments: MomentRepository, private val copy: MomentStore) {

    /**
     * Deletes every moment, keeping a copy for [undo]. Returns how many were deleted. The copy is
     * saved first, then every moment goes in one save, so a failure leaves all of them or none.
     */
    suspend fun deleteAll(): Int {
        val all = moments.list()
        copy.write(MomentsFile.encode(all))
        moments.clear()
        return all.size
    }

    /** Brings back every moment from the copy, then forgets it. Returns how many came back. */
    suspend fun undo(): Int {
        val text = copy.read()?.takeIf { it.isNotBlank() } ?: return 0
        val kept = MomentsFile.decode(text)
        moments.saveAll(kept)
        copy.write("")
        return kept.size
    }

    /**
     * Throws the copy away: the deleted moments are gone for good. Kept while any moment in it is
     * still here, as after a deletion whose save failed: then it was never the only record of them.
     */
    suspend fun purge() {
        val text = copy.read()?.takeIf { it.isNotBlank() } ?: return
        val kept = try {
            MomentsFile.decode(text)
        } catch (e: MomentsFileException) {
            emptyList() // A copy that can't be read can't bring anything back.
        }
        val here = try {
            moments.list().map { it.id }.toSet()
        } catch (e: MomentsFileException) {
            return // The moments can't be read, so the copy may be all there is: keep it.
        }
        if (kept.any { it.id in here }) return
        copy.write("")
    }

    /** Whether there's a copy waiting (a deletion not yet undone or purged). */
    suspend fun hasCopy(): Boolean = !copy.read().isNullOrBlank()
}
