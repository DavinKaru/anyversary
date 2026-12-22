/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.resources

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Phones show the app in portrait only, on Android as on iPhone. It reads files from the repository,
 * so it runs on the JVM only.
 */
class PortraitOnlyTest {
    @Test
    fun `the main activity is locked to portrait`() {
        // Gradle runs host tests from the module folder, so the repository is one level up.
        val manifest = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("../androidApp/src/main/AndroidManifest.xml"))
        val activities = manifest.getElementsByTagName("activity")
        val main = (0 until activities.length).map { activities.item(it).attributes }
            .single { it.getNamedItem("android:name").nodeValue == ".MainActivity" }
        assertEquals("portrait", main.getNamedItem("android:screenOrientation")?.nodeValue)
    }
}
