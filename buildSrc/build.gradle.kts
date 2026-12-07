/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

// Build-time tools. Only the JDK and Gradle's own API: no third-party libraries.
// The illustration converter turns art/motifs/*.svg and art/motifs.json into the data the app
// draws and matches with (see IllustrationTasks.kt).
plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
}
