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
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Embeds `data/facts.json` and `data/quotes.json` in `core` as Kotlin strings, so the shared code
 * reads them the same way on Android and iOS without a resources library. `core` checks the
 * content itself when it reads it (and its tests fail on any problem).
 */
@CacheableTask
abstract class EmbedPerspectiveDataTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val facts: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val quotes: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val dir = outputDir.get().asFile
        dir.deleteRecursively()
        val file = dir.resolve("io/github/davinkaru/anyversary/core/perspective/GeneratedPerspectiveData.kt")
        file.parentFile.mkdirs()
        file.writeText(buildString {
            appendLine("/*")
            appendLine(" * This Source Code Form is subject to the terms of the Mozilla Public")
            appendLine(" * License, v. 2.0. If a copy of the MPL was not distributed with this")
            appendLine(" * file, You can obtain one at https://mozilla.org/MPL/2.0/.")
            appendLine(" */")
            appendLine()
            appendLine("// Generated from data/facts.json and data/quotes.json by the embedPerspectiveData task. Do not edit.")
            appendLine()
            appendLine("package io.github.davinkaru.anyversary.core.perspective")
            appendLine()
            appendLine("internal object GeneratedPerspectiveData {")
            appendText("facts", facts.get().asFile.readText())
            appendText("quotes", quotes.get().asFile.readText())
            appendLine("}")
        })
    }

    /** One line per string literal, so no single constant gets near the JVM's size limit. */
    private fun StringBuilder.appendText(name: String, text: String) {
        appendLine("    val $name: String get() = listOf(")
        text.lines().forEach { appendLine("        ${q(it)},") }
        appendLine("    ).joinToString(\"\\n\")")
        appendLine()
    }

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
}

/**
 * Fails the build [WARNING_DAYS] days before any fact in `data/facts.json` reaches its end date
 * (`todayUntil`), naming the fact and what needs updating (its `validity` note). A fact past its end
 * date quietly leaves every deck, so without this nobody would notice the table needs a new row.
 *
 * It has no outputs, so it runs on every build: the answer depends on today's date.
 */
abstract class CheckFactEndDatesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val facts: RegularFileProperty

    /** Today, for trying the check out (`-Panyversary.factsToday=2028-05-01`); the real date otherwise. */
    @get:Input
    @get:Optional
    abstract val today: Property<String>

    @TaskAction
    fun run() {
        val today = today.orNull?.let(LocalDate::parse) ?: LocalDate.now()
        @Suppress("UNCHECKED_CAST")
        val root = MiniJson.parse(facts.get().asFile.readText()) as Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val entries = root["facts"] as List<Map<String, Any?>>
        val due = entries.mapNotNull { fact ->
            val end = (fact["todayUntil"] as String?)?.let(LocalDate::parse) ?: return@mapNotNull null
            val daysLeft = ChronoUnit.DAYS.between(today, end)
            if (daysLeft > WARNING_DAYS) return@mapNotNull null
            val left = if (daysLeft >= 0) "in $daysLeft days" else "${-daysLeft} days ago"
            "- \"${fact["id"]}\" stops showing on $end ($left). ${fact["validity"] ?: "Say why in its validity note."}"
        }
        if (due.isNotEmpty()) {
            throw GradleException(
                "These perspective facts end within $WARNING_DAYS days. Update data/facts.json " +
                    "(add the new rows and move todayUntil, or retire the fact):\n" + due.joinToString("\n"),
            )
        }
    }

    companion object {
        const val WARNING_DAYS = 90L
    }
}
