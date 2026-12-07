/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.build

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** The art the converter reads: `art/motifs.json` and the SVGs in `art/motifs`. */
abstract class IllustrationSourcesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val metadata: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val drawings: DirectoryProperty

    protected fun convert(): IllustrationConverter.Output = try {
        IllustrationConverter(metadata.get().asFile, drawings.get().asFile).convert()
    } catch (e: IllegalStateException) {
        throw GradleException(e.message ?: "The illustrations can't be converted", e)
    }
}

/** Writes the drawing data the app's renderer reads (`illustrations.txt`). Fails on bad art. */
@CacheableTask
abstract class ConvertIllustrationsTask : IllustrationSourcesTask() {
    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun run() {
        output.get().asFile.apply { parentFile.mkdirs() }.writeText(convert().data)
    }
}

/** Writes the illustration catalogue (names, tags, leanings) as Kotlin source for `core`. */
@CacheableTask
abstract class GenerateIllustrationCatalogTask : IllustrationSourcesTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val dir = outputDir.get().asFile
        dir.deleteRecursively()
        val file = dir.resolve("io/github/davinkaru/anyversary/core/illustration/GeneratedIllustrationCatalog.kt")
        file.parentFile.mkdirs()
        file.writeText(convert().catalogSource)
    }
}

/**
 * Turns `data/matching-test-set.csv` (kind, typed, expected) into Kotlin test data, so the shared
 * matcher test runs on every platform, including the iOS simulator, which can't read repository files.
 */
@CacheableTask
abstract class GenerateMatchingTestSetTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val testSet: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val lines = testSet.get().asFile.readLines().filter { it.isNotBlank() }
        if (lines.firstOrNull()?.trim() != "kind,typed,expected") throw GradleException("matching-test-set.csv must start with the header kind,typed,expected")
        val rows = lines.drop(1).mapIndexed { index, line ->
            val cells = csvCells(line)
            if (cells.size != 3) throw GradleException("matching-test-set.csv line ${index + 2}: expected 3 cells, found ${cells.size}")
            cells
        }
        val dir = outputDir.get().asFile
        dir.deleteRecursively()
        val file = dir.resolve("io/github/davinkaru/anyversary/core/illustration/GeneratedMatchingTestSet.kt")
        file.parentFile.mkdirs()
        file.writeText(buildString {
            appendLine("/*")
            appendLine(" * This Source Code Form is subject to the terms of the Mozilla Public")
            appendLine(" * License, v. 2.0. If a copy of the MPL was not distributed with this")
            appendLine(" * file, You can obtain one at https://mozilla.org/MPL/2.0/.")
            appendLine(" */")
            appendLine()
            appendLine("// Generated from data/matching-test-set.csv by the generateMatchingTestSet task. Do not edit.")
            appendLine()
            appendLine("package io.github.davinkaru.anyversary.core.illustration")
            appendLine()
            appendLine("internal object GeneratedMatchingTestSet {")
            appendLine("    /** kind (as in the moments file), what was typed, the expected illustration id or QUIET_ANY. */")
            appendLine("    val rows: List<Triple<String, String, String>> = listOf(")
            rows.forEach { (kind, typed, expected) -> appendLine("        Triple(${q(kind)}, ${q(typed)}, ${q(expected)}),") }
            appendLine("    )")
            appendLine("}")
        })
    }

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""

    /** One CSV line: commas separate cells; double quotes wrap a cell and "" is a quote inside one. */
    private fun csvCells(line: String): List<String> {
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                quoted && c == '"' && line.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> { cells += cell.toString(); cell.clear() }
                else -> cell.append(c)
            }
            i++
        }
        cells += cell.toString()
        return cells.map { it.trim() }
    }
}
