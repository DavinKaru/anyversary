/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.illustration

import io.github.davinkaru.anyversary.core.moment.MomentKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IllustrationCatalogTest {

    @Test
    fun `wave 1 has 64 illustrations in 10 categories`() {
        assertEquals(64, IllustrationCatalog.all.size)
        assertEquals(10, IllustrationCatalog.categories.size)
        assertEquals("celebrations", IllustrationCatalog.categories.first().id)
        assertEquals("quiet-moments", IllustrationCatalog.categories.last().id)
        val categoryIds = IllustrationCatalog.categories.map { it.id }.toSet()
        assertTrue(IllustrationCatalog.all.all { it.category in categoryIds })
    }

    @Test
    fun `the catalogue's kind defaults match each kind's default illustration`() {
        MomentKind.entries.forEach { kind ->
            assertEquals(kind.defaultIllustrationId, IllustrationCatalog.defaultFor(kind).id, kind.name)
        }
    }

    @Test
    fun `quiet illustrations never move and are the only ones allowed for remembrance`() {
        assertTrue(IllustrationCatalog.all.filter { it.use == IllustrationUse.QUIET }.none { it.animated })
        val allowed = IllustrationCatalog.allowedFor(MomentKind.REMEMBRANCE)
        assertEquals(6, allowed.size)
        assertTrue(allowed.all { it.use == IllustrationUse.QUIET })
        assertEquals(64, IllustrationCatalog.allowedFor(MomentKind.BIRTHDAY).size)
    }
}
