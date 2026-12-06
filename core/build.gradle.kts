import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin/JVM domain module. No Android imports, so it can become a
// Kotlin Multiplatform `commonMain` source set later with mechanical changes only.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Exposed as `api` because public types such as Moment carry a LocalDate.
    api(libs.kotlinx.datetime)
    // The moments file format (core.storage); used only inside core.
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
