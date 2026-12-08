/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary.core.resources

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals

/**
 * Settings › About shows the app icon itself, never a redrawn copy: its image must be the same file
 * as the iOS app icon's default appearance. It reads files from the repository, so it runs on the
 * JVM only.
 */
class AppIconTest {
    @Test
    fun `about shows the real app icon`() {
        // Gradle runs host tests from the module folder, so the repository is one level up.
        val about = File("../composeApp/src/commonMain/composeResources/drawable/app_icon.png").readBytes()
        val appIcon = File("../iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-default-1024.png").readBytes()
        assertContentEquals(appIcon, about, "Copy AppIcon-default-1024.png to composeResources/drawable/app_icon.png.")
    }
}
