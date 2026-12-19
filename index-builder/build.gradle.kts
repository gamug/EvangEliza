import io.gitlab.arturbosch.detekt.Detekt
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

// Pure Kotlin/JVM module (adr-013, adr-019): builds the int8 vector indexes offline. No Android Gradle Plugin.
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
    implementation(project(":core"))
    implementation(libs.onnxruntime.jvm)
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
    // CI and the gate run this task. The real-model check needs the 118 MB model files, so it runs only in :index-builder:indexDeterminism.
    filter {
        excludeTestsMatching("*.RealModelDeterminismTest")
    }
    // SearchQuerySetTest checks that every approved query is in the tokenizer parity queries file.
    val parityQueries =
        rootProject.layout.projectDirectory.file(
            "core/src/test/resources/tokenizer/parity-queries.txt"
        )
    inputs.file(parityQueries)
    systemProperty("evangeliza.parityQueries", parityQueries.asFile.absolutePath)
}

// The gate command (constitution, Executable commands) runs testDebugUnitTest in every project.
// A JVM module has no build variants, so this task runs the plain JVM tests.
tasks.register("testDebugUnitTest") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description =
        "Runs the index-builder unit tests, so the unchanged gate command covers this module."
    dependsOn(tasks.test)
}

val root = rootProject.layout.projectDirectory

// Local only (docs/ENVIRONMENT.md, Building the vector indexes): embeds every verse of the real Bible CSV files with
// the real model and writes one index file per version. It needs bible/ and models/, so it is not part of CI or the gate.
tasks.register<JavaExec>("buildIndexes") {
    group = "application"
    description =
        "Local only: builds the vector index of each Bible version into indexes/ (TASK-075)."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.github.gamug.evangeliza.indexbuilder.IndexBuilderMainKt")
    maxHeapSize = "1g"
    fun property(name: String, default: String) =
        providers.gradleProperty(name).orElse(default).get()
    args(
        "--bible-dir",
        property("evangeliza.bibleDir", root.dir("bible").asFile.absolutePath),
        "--model-dir",
        property(
            "evangeliza.modelDir",
            root.dir("models/multilingual-e5-small").asFile.absolutePath
        ),
        "--out-dir",
        property("evangeliza.indexOutDir", root.dir("indexes").asFile.absolutePath),
        "--versions",
        property("evangeliza.indexVersions", "rvg_2004,rv_1909,rv_1858")
    )
    outputs.upToDateWhen { false }
}

// Local only (docs/ENVIRONMENT.md, Building the vector indexes): builds a small invented excerpt twice with the real
// model and compares it with the stored hash (adr-019, RSK-004). It needs the model files, so it is not part of CI or
// the gate and fails loudly when they are missing.
tasks.register<Test>("indexDeterminism") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description =
        "Local only: builds an invented excerpt twice with the real model and compares it with the stored hash."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnit()
    filter {
        includeTestsMatching("*.RealModelDeterminismTest")
    }
    maxHeapSize = "1g"
    systemProperty(
        "evangeliza.modelDir",
        providers.gradleProperty("evangeliza.modelDir")
            .orElse(root.dir("models/multilingual-e5-small").asFile.absolutePath)
            .get()
    )
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
        exceptionFormat = TestExceptionFormat.FULL
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Coverage gate (docs/PRODUCT.md section 6, adr-013): every index-builder class except two that need the 118 MB model
// and so can never run in the gate: the ONNX Runtime adapter (OrtJvmEncoderSession) and the main function
// (IndexBuilderMainKt). Their logic is thin; the real run is checked by :index-builder:indexDeterminism and TASK-075.
val coveredPackages = listOf("io/github/gamug/evangeliza/indexbuilder/**")
val needsRealModel =
    listOf(
        "io/github/gamug/evangeliza/indexbuilder/OrtJvmEncoderSession*",
        "io/github/gamug/evangeliza/indexbuilder/IndexBuilderMainKt*"
    )

tasks.register<JacocoCoverageVerification>("jacocoCoverageVerification") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Fails when line coverage of index-builder code is below 80%."
    dependsOn(tasks.test)
    val coveredClasses =
        sourceSets.main.get().output.classesDirs.asFileTree.matching {
            include(coveredPackages)
            exclude(needsRealModel)
        }
    // Guard: an empty class set would pass silently.
    doFirst {
        check(!coveredClasses.isEmpty) {
            "No index-builder classes match $coveredPackages. " +
                "Update coveredPackages in index-builder/build.gradle.kts."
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
