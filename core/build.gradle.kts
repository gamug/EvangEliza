import io.gitlab.arturbosch.detekt.Detekt

// Pure Kotlin/JVM module (adr-013): no Android Gradle Plugin and no Android dependency.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    jacoco
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
        vendor.set(JvmVendorSpec.ADOPTIUM)
    }
}

dependencies {
    testImplementation(libs.junit)
}

dependencyLocking {
    lockAllConfigurations()
}

ktlint {
    version.set(libs.versions.ktlint.get())
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom("src/main/kotlin", "src/test/kotlin")
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
}

tasks.test {
    useJUnit()
    // CI and the gate run this task. The fixture test needs the real model files, so it runs only in :core:tokenizerFixture.
    filter {
        excludeTestsMatching("*.TokenizerFixtureTest")
    }
}

// Local only (docs/ENVIRONMENT.md, Tokenizer oracle): compares the Kotlin tokenizer with the TASK-023 fixture on the
// real model files. It is not part of CI or the gate and fails loudly when the model files are missing.
tasks.register<Test>("tokenizerFixture") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description =
        "Local only: compares the Kotlin tokenizer with the TASK-023 fixture on the real model files."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnit()
    filter {
        includeTestsMatching("*.TokenizerFixtureTest")
    }
    maxHeapSize = "1g"
    systemProperty(
        "evangeliza.modelDir",
        providers.gradleProperty("evangeliza.modelDir")
            .orElse(
                rootProject.layout.projectDirectory.dir(
                    "models/multilingual-e5-small"
                ).asFile.absolutePath
            )
            .get()
    )
    outputs.upToDateWhen { false }
}

// The gate command (constitution, Executable commands) runs testDebugUnitTest in every project.
// A JVM module has no build variants, so this task runs the plain JVM tests.
tasks.register("testDebugUnitTest") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Runs the core unit tests, so the unchanged gate command covers core."
    dependsOn(tasks.test)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Coverage gate (docs/PRODUCT.md section 6, adr-013): every core class; core holds no UI code.
val coveredPackages = listOf("io/github/gamug/evangeliza/core/**")

tasks.register<JacocoCoverageVerification>("jacocoCoverageVerification") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Fails when line coverage of core code is below 80%."
    dependsOn(tasks.test)
    val coveredClasses =
        sourceSets.main.get().output.classesDirs.asFileTree.matching { include(coveredPackages) }
    // Guard: an empty class set would pass silently.
    doFirst {
        check(!coveredClasses.isEmpty) {
            "No core classes match $coveredPackages. Update coveredPackages in core/build.gradle.kts."
        }
    }
    executionData(tasks.test.get())
    classDirectories.setFrom(coveredClasses)
    sourceDirectories.setFrom(sourceSets.main.get().allSource.srcDirs)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}
