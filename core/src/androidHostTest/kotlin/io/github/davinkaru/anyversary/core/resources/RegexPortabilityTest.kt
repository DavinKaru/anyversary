/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.resources

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks every regular expression the apps build from a string literal. Android compiles them with
 * ICU, which rejects a brace that isn't a quantifier (`\{([^}]*)}` crashes there), while the JVM
 * these tests run on accepts it. So every literal brace must be escaped. It reads the source files
 * from the repository, so it runs on the JVM only.
 */
class RegexPortabilityTest {
    @Test
    fun `every brace in a regex is escaped or a quantifier`() {
        // Gradle runs host tests from the module folder, so the repository root is one level up.
        val folders = listOf(
            "../core/src/commonMain", "../core/src/androidMain",
            "../composeApp/src/commonMain", "../composeApp/src/androidMain",
            "../androidApp/src/main",
        ).map(::File)
        val sources = folders.filter { it.isDirectory }.flatMap { folder -> folder.walk().filter { it.extension == "kt" }.toList() }
        assertTrue(sources.isNotEmpty(), "Found no Kotlin sources to check.")
        val problems = sources.flatMap { file ->
            regexLiterals(file.readText()).filter { !bracesArePortable(it) }.map { "${file.path}: $it" }
        }
        assertEquals(emptyList(), problems, "Escape literal braces in these regexes (\\\\{ and \\\\}): Android rejects bare ones.")
    }

    @Test
    fun `the check catches a bare brace`() {
        assertTrue(!bracesArePortable("""\{([^}]*)}"""))
        assertTrue(!bracesArePortable("""\{([a-z_]+)}"""))
        assertTrue(bracesArePortable("""\{([^\}]*)\}"""))
        assertTrue(bracesArePortable("""[0-9]{2,4}x{3}y{1,}"""))
    }

    /** The patterns in `Regex("…")` and `Regex("""…""")`, with Kotlin's escapes undone and templates removed. */
    private fun regexLiterals(source: String): List<String> {
        val raw = Regex("Regex\\(\\s*\"\"\"(.*?)\"\"\"", RegexOption.DOT_MATCHES_ALL).findAll(source).map { it.groupValues[1] }
        val plain = Regex("Regex\\(\\s*\"((?:\\\\.|[^\"\\\\])*)\"").findAll(source).map { unescape(it.groupValues[1]) }
        return (raw + plain).map { it.replace(Regex("\\$\\{[^\\}]*\\}"), "") }.toList()
    }

    private fun unescape(literal: String): String = buildString {
        var i = 0
        while (i < literal.length) {
            if (literal[i] == '\\' && i + 1 < literal.length) {
                append(literal[i + 1])
                i += 2
            } else {
                append(literal[i++])
            }
        }
    }

    /** True when every `{` opens a quantifier (`{n}`, `{n,}`, `{n,m}`) and every other brace is escaped. */
    private fun bracesArePortable(pattern: String): Boolean {
        val quantifier = Regex("\\{\\d+(,\\d*)?\\}")
        var i = 0
        while (i < pattern.length) {
            when (pattern[i]) {
                '\\' -> i += 2
                '{' -> {
                    val match = quantifier.matchAt(pattern, i) ?: return false
                    i = match.range.last + 1
                }
                '}' -> return false
                else -> i++
            }
        }
        return true
    }
}
