/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

// The shared domain: moments, the milestone engine, the moments file, perspective facts and
// quotes. Kotlin Multiplatform for Android and iOS. Everything is in commonMain except the
// per-platform MomentStore file access.
import io.github.davinkaru.anyversary.build.CheckFactEndDatesTask
import io.github.davinkaru.anyversary.build.EmbedPerspectiveDataTask
import io.github.davinkaru.anyversary.build.GenerateIllustrationCatalogTask
import io.github.davinkaru.anyversary.build.GenerateMatchingTestSetTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

// The illustration catalogue (names, tags, leanings) for the matcher, generated from
// art/motifs.json. Fails the build if the art and its metadata disagree (buildSrc).
val generateIllustrationCatalog = tasks.register<GenerateIllustrationCatalogTask>("generateIllustrationCatalog") {
    metadata.set(rootProject.layout.projectDirectory.file("art/motifs.json"))
    drawings.set(rootProject.layout.projectDirectory.dir("art/motifs"))
    outputDir.set(layout.buildDirectory.dir("generated/illustrationCatalog/commonMain/kotlin"))
}

// data/facts.json and data/quotes.json as Kotlin strings, read by core.perspective.
val embedPerspectiveData = tasks.register<EmbedPerspectiveDataTask>("embedPerspectiveData") {
    facts.set(rootProject.layout.projectDirectory.file("data/facts.json"))
    quotes.set(rootProject.layout.projectDirectory.file("data/quotes.json"))
    outputDir.set(layout.buildDirectory.dir("generated/perspectiveData/commonMain/kotlin"))
}

// Fails `check` 90 days before any fact's end date, naming the fact and what to update.
val checkFactEndDates = tasks.register<CheckFactEndDatesTask>("checkFactEndDates") {
    facts.set(rootProject.layout.projectDirectory.file("data/facts.json"))
    today.set(providers.gradleProperty("anyversary.factsToday"))
}
tasks.named("check") { dependsOn(checkFactEndDates) }

// data/matching-test-set.csv as Kotlin, so the matcher test runs on the JVM and the iOS simulator.
val generateMatchingTestSet = tasks.register<GenerateMatchingTestSetTask>("generateMatchingTestSet") {
    testSet.set(rootProject.layout.projectDirectory.file("data/matching-test-set.csv"))
    outputDir.set(layout.buildDirectory.dir("generated/matchingTestSet/commonTest/kotlin"))
}

kotlin {
    android {
        namespace = "io.github.davinkaru.anyversary.core"
        // Compose Multiplatform 1.13 needs the 37.1+ minor SDK; 37.2 is the newest stable platform.
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 26

        // Runs commonTest (and androidHostTest) on the JVM, without a device.
        withHostTest {}
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir(generateIllustrationCatalog)
            kotlin.srcDir(embedPerspectiveData)
        }
        commonMain.dependencies {
            // Exposed as `api` because public types such as Moment carry a LocalDate.
            api(libs.kotlinx.datetime)
            // The moments file format (core.storage); used only inside core.
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest {
            kotlin.srcDir(generateMatchingTestSet)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// Android lint reads every source folder, including the generated ones, without picking up the
// tasks that write them.
tasks.configureEach {
    if (name.contains("Lint")) dependsOn(generateIllustrationCatalog, embedPerspectiveData, generateMatchingTestSet)
}
