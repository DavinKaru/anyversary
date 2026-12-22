/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.data

import io.github.davinkaru.anyversary.reminders.Reminders
import io.github.davinkaru.anyversary.settings.AppPreferences
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What Android copies to a new phone: the moments, the reminders and the settings, from phone to
 * phone only and never through cloud backup. It reads files from the repository.
 */
class PhoneTransferTest {
    private val travels = setOf("moments.json", Reminders.STATE_FILE_NAME, AppPreferences.FILE_NAME)

    // Gradle runs host tests from the module folder, so the repository is one level up.
    private fun rules(path: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("../androidApp/src/main/res/$path")).documentElement

    private fun Element.all(tag: String): List<Element> = getElementsByTagName(tag).let { found -> (0 until found.length).map { found.item(it) as Element } }

    /** The paths of these rules, all in the app's files folder. */
    private fun List<Element>.paths(): Set<String> {
        assertEquals(setOf("file"), map { it.getAttribute("domain") }.toSet())
        return map { it.getAttribute("path") }.toSet()
    }

    @Test
    fun `Android 12 and later`() {
        val rules = rules("xml/data_extraction_rules.xml")
        assertEquals(travels, rules.all("device-transfer").single().all("include").paths())
        val cloud = rules.all("cloud-backup").single()
        assertEquals(emptyList(), cloud.all("include"))
        assertEquals(setOf("root", "file", "database", "external"), cloud.all("exclude").map { it.getAttribute("domain") }.toSet())
    }

    @Test
    fun `Android 9 to 11`() {
        val included = rules("xml-v28/backup_rules.xml").all("include")
        assertEquals(travels, included.paths())
        assertEquals(setOf("deviceToDeviceTransfer"), included.map { it.getAttribute("requireFlags") }.toSet())
    }

    @Test
    fun `Android 8 copies nothing, as it can't tell the two apart`() {
        assertEquals(emptyList(), rules("xml/backup_rules.xml").all("include"))
    }
}
