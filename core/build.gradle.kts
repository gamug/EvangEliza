import io.gitlab.arturbosch.detekt.Detekt
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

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
    // The parity test also needs the licensed bible/ folder, so it runs only in :core:tokenizerParity.
    // The real-file CSV check needs that folder too, so it runs only in :core:bibleCsvCheck.
    // The old-spelling candidate report needs it as well, so it runs only in :core:spellingCandidates.
    filter {
        excludeTestsMatching("*.TokenizerFixtureTest")
        excludeTestsMatching("*.TokenizerParityTest")
        excludeTestsMatching("*.BibleCsvRealFilesTest")
        excludeTestsMatching("*.SpellingCandidatesRealFilesTest")
    }
}

// Local only: parses the real CSV files in bible/ and validates verse order and uniqueness (TASK-049). It is not part
// of CI or the gate and fails loudly when a file is missing. It prints counts only, never verse text.
tasks.register<Test>("bibleCsvCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Local only: parses the real CSV files in bible/ and prints counts (TASK-049)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnit()
    filter {
        includeTestsMatching("*.BibleCsvRealFilesTest")
    }
    systemProperty(
        "evangeliza.bibleDir",
        providers.gradleProperty("evangeliza.bibleDir")
            .orElse(rootProject.layout.projectDirectory.dir("bible").asFile.absolutePath)
            .get()
    )
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
        exceptionFormat = TestExceptionFormat.FULL
    }
}

// Local only (docs/ENVIRONMENT.md, Old-spelling candidates): lists the word forms of rv_1858 and rv_1909 that rvg_2004
// does not have, with proposed modern forms, into the git-ignored spelling-candidates/ folder (TASK-076). It is not
// part of CI or the gate and fails loudly when a file is missing. The reports hold word forms and counts only.
tasks.register<Test>("spellingCandidates") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description =
        "Local only: lists old-spelling candidates from rv_1858 and rv_1909 into spelling-candidates/ (TASK-076)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnit()
    filter {
        includeTestsMatching("*.SpellingCandidatesRealFilesTest")
    }
    maxHeapSize = "1g"
    systemProperty(
        "evangeliza.bibleDir",
        providers.gradleProperty("evangeliza.bibleDir")
            .orElse(rootProject.layout.projectDirectory.dir("bible").asFile.absolutePath)
            .get()
    )
    systemProperty(
        "evangeliza.spellingOutDir",
        providers.gradleProperty("evangeliza.spellingOutDir")
            .orElse(
                rootProject.layout.projectDirectory.dir("spelling-candidates").asFile.absolutePath
            )
            .get()
    )
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
        exceptionFormat = TestExceptionFormat.FULL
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

// Local only (docs/ENVIRONMENT.md, Kotlin tokenizer parity check): compares the Kotlin tokenizer with the full oracle
// output over bible/ and the test queries (TASK-025). It is not part of CI or the gate and fails loudly when an input is
// missing. If no test matches the filter Gradle fails, so it can never pass silently.
tasks.register<Test>("tokenizerParity") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description =
        "Local only: compares the Kotlin tokenizer with the full oracle output over bible/ and the test queries (TASK-025)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnit()
    filter {
        includeTestsMatching("*.TokenizerParityTest")
    }
    maxHeapSize = "1g"
    val root = rootProject.layout.projectDirectory
    val defaults =
        mapOf(
            "evangeliza.modelDir" to root.dir("models/multilingual-e5-small").asFile.absolutePath,
            "evangeliza.bibleDir" to root.dir("bible").asFile.absolutePath,
            "evangeliza.oracleDir" to root.dir("tokenizer-oracle").asFile.absolutePath,
            "evangeliza.parityQueries" to
                layout.projectDirectory.file("src/test/resources/tokenizer/parity-queries.txt")
                    .asFile.absolutePath,
            "evangeliza.parityReport" to
                layout.buildDirectory.file(
                    "reports/tokenizer-parity/parity.txt"
                ).get().asFile.absolutePath
        )
    for ((name, default) in defaults) {
        systemProperty(name, providers.gradleProperty(name).orElse(default).get())
    }
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
        exceptionFormat = TestExceptionFormat.FULL
    }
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
