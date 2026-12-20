/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package io.github.davinkaru.anyversary

import kotlin.test.Test
import kotlin.test.assertEquals

class AppVersionTest {
    @Test
    fun theVersionCarriesItsBuild() {
        assertEquals("0.1.1 (2)", versionWithBuild("0.1.1", "2"))
        assertEquals("0.1.1", versionWithBuild("0.1.1", null))
        assertEquals("0.1.1", versionWithBuild("0.1.1", " "))
        assertEquals("", versionWithBuild(null, "2"))
    }
}
