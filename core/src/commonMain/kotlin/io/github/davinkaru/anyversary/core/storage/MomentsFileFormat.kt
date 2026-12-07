/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// The shape of version 3 of the moments file. Field order here is the
// order written to the file. Changing these classes changes the format: that needs a new version
// and a migration in MomentsFile, never an in-place edit.
//
// Version 2 (Phase 6, milestone kinds): `countingIn` may be null (follow the app's defaults), and
// `milestoneKinds` and `milestoneExtras` were added, null meaning the defaults. Version 1 files
// are migrated: each moment keeps its units as its own choice, with kinds and extras null.
//
// Version 3 (Phase 6, round numbers always on; months by the calendar or by full moons):
// `milestoneKinds` is gone, and `countingIn` never holds both "months" and "full_moons" (full moons
// mean months counted by full moons). Version 2 files are migrated: kinds are dropped, and a moment
// with both keeps full moons.

@Serializable
internal data class MomentsFileV3(
    val format: String,
    val version: Int,
    val moments: List<MomentV3>,
)

@Serializable
internal data class MomentV3(
    val id: String,
    val title: String,
    val phrase: String? = null,
    val date: String,
    val datePrecision: String = "day",
    val kind: String,
    val owner: OwnerV1,
    val colour: String,
    val illustration: String? = null,
    val countingIn: List<String>? = null,
    val headsUp: String,
    val anniversaryOf: String? = null,
    val remembranceQuotes: Boolean = false,
    val milestoneExtras: List<String>? = null,
)

/** Written as `{"type": "mine"}`, `{"type": "someone", "name": …}` or `{"type": "ours", "with": …}`. */
@Serializable
internal sealed interface OwnerV1 {
    @Serializable
    @SerialName("mine")
    data object Mine : OwnerV1

    @Serializable
    @SerialName("someone")
    data class Someone(val name: String) : OwnerV1

    @Serializable
    @SerialName("ours")
    data class Ours(val with: String) : OwnerV1
}
