/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

// The shared UI for Android and iOS (Compose Multiplatform): theme, type, navigation, screens.
// Android's application module is androidApp (AGP 9 keeps app entry points out of multiplatform
// modules); iOS links this module as the ComposeApp framework from iosApp/.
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
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}

compose.resources {
    packageOfResClass = "io.github.davinkaru.anyversary.resources"
}
