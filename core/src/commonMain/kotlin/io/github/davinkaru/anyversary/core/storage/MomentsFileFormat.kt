/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.storage

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// The shape of version 1 of the moments file (docs/MOMENTS-FILE.md). Field order here is the
// order written to the file. Changing these classes changes the format: that needs a new version
// and a migration in MomentsFile, never an in-place edit.

@Serializable
internal data class MomentsFileV1(
    val format: String,
    val version: Int,
    val moments: List<MomentV1>,
)

@Serializable
internal data class MomentV1(
    val id: String,
    val title: String,
    val phrase: String? = null,
    val date: String,
    val datePrecision: String = "day",
    val kind: String,
    val owner: OwnerV1,
    val colour: String,
    val illustration: String? = null,
    val countingIn: List<String>,
    val headsUp: String,
    val anniversaryOf: String? = null,
    val remembranceQuotes: Boolean = false,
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
