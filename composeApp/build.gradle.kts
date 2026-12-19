/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

// The shared UI for Android and iOS (Compose Multiplatform): theme, type, navigation, screens.
// Android's application module is androidApp (AGP 9 keeps app entry points out of multiplatform
// modules); iOS links this module as the ComposeApp framework from iosApp/.
import io.github.davinkaru.anyversary.build.ConvertIllustrationsTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    android {
        namespace = "io.github.davinkaru.anyversary.shared"
        // Compose Multiplatform 1.13 needs the 37.1+ minor SDK; 37.2 is the newest stable platform.
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 26

        // Compose Multiplatform resources (fonts, strings) are packaged as Android resources.
        androidResources {
            enable = true
        }

        // Runs commonTest on the JVM, without a device.
        withHostTest {}
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}

// The illustrations: art/motifs/*.svg converted into one compact data file the renderer reads.
// Fails the build on art the renderer can't draw faithfully (see buildSrc's IllustrationConverter).
val convertIllustrations = tasks.register<ConvertIllustrationsTask>("convertIllustrations") {
    metadata.set(rootProject.layout.projectDirectory.file("art/motifs.json"))
    drawings.set(rootProject.layout.projectDirectory.dir("art/motifs"))
    output.set(layout.buildDirectory.file("generated/illustrations/illustrations.txt"))
}

// Shared resources = the hand-written ones in src/commonMain/composeResources plus the generated
// illustration data (as files/illustrations.txt), assembled in one place for Compose resources.
val generatedComposeResources = layout.buildDirectory.dir("generated/composeResources/commonMain")
val assembleCommonComposeResources = tasks.register<Sync>("assembleCommonComposeResources") {
    from("src/commonMain/composeResources")
    from(convertIllustrations) { into("files") }
    into(generatedComposeResources)
}

compose.resources {
    packageOfResClass = "io.github.davinkaru.anyversary.resources"
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = assembleCommonComposeResources.map { generatedComposeResources.get() },
    )
}

// TileWordsClearOfArtTest reads the converted illustrations, so it runs after them and again when
// they change.
tasks.matching { it.name == "testAndroidHostTest" }.configureEach {
    dependsOn(convertIllustrations)
    inputs.file(convertIllustrations.flatMap { it.output })
}
