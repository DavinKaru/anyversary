/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.moment

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks the code against the repository's art metadata. It reads a file from the repository, so it
 * runs only as a JVM test on the build machine (Android host tests), not on devices or iOS.
 */
class KindDefaultsMatchArtTest {

    @Test
    fun `default illustrations match the kind defaults in art-motifs-json`() {
        // Gradle runs host tests from the module folder, so the repository's art/ is one level up.
        val motifs = Json.parseToJsonElement(File("../art/motifs.json").readText()).jsonObject
        val kindDefaults = motifs.getValue("kindDefaults").jsonObject
        val artName = mapOf(
            MomentKind.BIRTHDAY to "birthday",
            MomentKind.ANNIVERSARY to "anniversary",
            MomentKind.STARTED to "started",
            MomentKind.ACHIEVED to "achieved",
            MomentKind.REMEMBRANCE to "remembrance",
            MomentKind.OTHER to "other",
        )
        MomentKind.entries.forEach { kind ->
            assertEquals(kind.defaultIllustrationId, kindDefaults.getValue(artName.getValue(kind)).jsonPrimitive.content, kind.name)
        }
    }
}
