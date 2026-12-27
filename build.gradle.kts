buildscript {
    configurations.named("classpath") {
        resolutionStrategy.activateDependencyLocking()
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    // Not applied to any module: AGP 9 compiles Kotlin itself. Declaring it here pins the Kotlin Gradle Plugin to the catalog version.
    alias(libs.plugins.kotlin.android) apply false
    // Applied by core: a pure Kotlin/JVM module compiles Kotlin with the Kotlin JVM plugin (adr-013).
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidx.room) apply false
}
