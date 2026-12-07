/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.illustration

import io.github.davinkaru.anyversary.core.moment.MomentKind

/** Who may receive an illustration (docs/MOTIF-LIBRARY.md). */
enum class IllustrationUse {
    /** Never offered for remembrance moments. */
    CELEBRATORY,

    /** Fine for any celebratory or neutral moment. */
    EVERYDAY,

    /** Still and gentle: the only set offered for remembrance, and available to anyone. */
    QUIET,
}

/** One of the picker's categories, in picker order. */
data class IllustrationCategory(val id: String, val name: String, val description: String)

/**
 * An illustration's metadata, from `art/motifs.json`. The drawing itself is in the app's resources.
 *
 * @property tags words that suggest it, strongest first; consecutive words may come from one phrase.
 * @property phrases two-word (or longer) phrases that suggest it more strongly than single words.
 * @property exclusions phrases that rule it out ("hot dog" for the dog).
 * @property leans the kinds of moment it suits best, strongest first: a scoring nudge, not a limit.
 */
data class Illustration(
    val id: String,
    val name: String,
    val category: String,
    val use: IllustrationUse,
    val animated: Boolean,
    val tags: List<String>,
    val phrases: List<String>,
    val exclusions: List<String>,
    val leans: List<MomentKind>,
)

/** Every illustration, generated at build time from `art/motifs.json` (buildSrc). */
object IllustrationCatalog {
    /** In the order of `art/motifs.json`: by category, in picker order. */
    val all: List<Illustration> get() = GeneratedIllustrationCatalog.illustrations

    /** The picker's categories, in order. */
    val categories: List<IllustrationCategory> get() = GeneratedIllustrationCatalog.categories

    private val byId by lazy { all.associateBy { it.id } }

    operator fun get(id: String): Illustration? = byId[id]

    /** The illustration a kind of moment gets when nothing more specific fits. */
    fun defaultFor(kind: MomentKind): Illustration =
        byId.getValue(GeneratedIllustrationCatalog.kindDefaults.getValue(kind))

    /** The illustrations a moment of [kind] may receive: only quiet ones for a remembrance. */
    fun allowedFor(kind: MomentKind): List<Illustration> =
        if (kind == MomentKind.REMEMBRANCE) all.filter { it.use == IllustrationUse.QUIET } else all
}
