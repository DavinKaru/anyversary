/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.resources

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks the app's UI strings. Compose resources fill only numbered placeholders (`%1$d`, `%2$s`);
 * a bare `%d` or `%s` is shown to the person as typed ("%d moments use custom settings"). It reads
 * the strings file from the repository, so it runs on the JVM only.
 */
class StringPlaceholdersTest {
    @Test
    fun `every placeholder in the UI strings is numbered`() {
        // Gradle runs host tests from the module folder, so composeApp/ is one level up.
        val strings = File("../composeApp/src/commonMain/composeResources/values/strings.xml").readLines()
        val bare = Regex("""%[ds]""")
        val unnumbered = strings.withIndex().filter { (_, line) -> bare.containsMatchIn(line) }.map { (i, line) -> "${i + 1}: ${line.trim()}" }
        assertEquals(emptyList(), unnumbered, "Use %1\$d / %1\$s: Compose resources don't fill a bare %d or %s.")
    }
}
