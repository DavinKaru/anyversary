/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

// The Android entry point: MainActivity, the Application object, the manifest and launcher
// resources. Everything else is shared, in :composeApp and :core.
// AGP 9 compiles Kotlin itself (built-in Kotlin), so only the Compose compiler plugin is applied here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing and the build number come from outside the repository, so no key, password or
// release counter is ever committed. `bundle exec fastlane android beta` sets all of them; a plain
// `./gradlew :androidApp:assembleRelease` without them still builds, unsigned, as version code 1.
//   ANYVERSARY_KEYSTORE            path to the upload keystore (.jks)
//   ANYVERSARY_KEYSTORE_PASSWORD   its password
//   ANYVERSARY_KEY_ALIAS           the upload key's alias
//   ANYVERSARY_KEY_PASSWORD        the upload key's password
//   -Panyversary.versionCode=N     the build number (Google Play refuses one it has seen before)
val uploadKeystore = providers.environmentVariable("ANYVERSARY_KEYSTORE").orNull?.takeIf { it.isNotBlank() }
val releaseVersionCode = providers.gradleProperty("anyversary.versionCode").orNull?.toInt()

android {
    namespace = "io.github.davinkaru.anyversary"
    // Compose Multiplatform 1.13 needs the 37.1+ minor SDK; 37.2 is the newest stable platform.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        // The app's identity in the stores (the iOS bundle id matches it). It differs from the
        // code's package (`namespace`, above) on purpose: the two don't have to agree.
        applicationId = "com.davinkaru.anyversary"
        minSdk = 26
        targetSdk = 37
        versionCode = releaseVersionCode ?: 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (uploadKeystore != null) {
            create("release") {
                storeFile = file(uploadKeystore)
                storePassword = providers.environmentVariable("ANYVERSARY_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANYVERSARY_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANYVERSARY_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            // Null without the keystore, which leaves the release build unsigned.
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // F-Droid friendly: don't embed the encrypted Google Play dependency metadata block.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        abortOnError = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":composeApp"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.compose.runtime)
    implementation(libs.androidx.activity.compose)
}
