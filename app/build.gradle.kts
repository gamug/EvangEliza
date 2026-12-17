import io.gitlab.arturbosch.detekt.Detekt
import java.security.MessageDigest
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    jacoco
}

// Copies the Bible files into generated assets with a manifest of their sizes and SHA-256 values (adr-016).
// The text is licensed, so it only ever exists in bible/ (git-ignored) and in build/.
abstract class CopyBibleAssets : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val sources: ConfigurableFileCollection

    @get:Input
    abstract val requireAll: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val (present, missing) = sources.files.partition { it.isFile }
        if (requireAll.get() && missing.isNotEmpty()) {
            val paths = missing.joinToString { it.path }
            val help = "See docs/ENVIRONMENT.md, \"Bible text in the build\"."
            throw GradleException("A release build needs every Bible file. Missing: $paths. $help")
        }
        val target = outputDir.get().asFile.resolve("bible")
        target.deleteRecursively()
        target.mkdirs()
        val manifest = sortedMapOf<String, String>()
        present.forEach { file ->
            val bytes = file.readBytes()
            target.resolve(file.name).writeBytes(bytes)
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            manifest["${file.nameWithoutExtension}.bytes"] = bytes.size.toString()
            manifest["${file.nameWithoutExtension}.sha256"] =
                digest.joinToString("") { "%02x".format(it) }
        }
        manifest["format"] = "1"
        // Written by hand: Properties.store would add a timestamp and break reproducibility.
        target
            .resolve("manifest.properties")
            .writeText(manifest.entries.joinToString("") { "${it.key}=${it.value}\n" })
    }
}

android {
    namespace = "io.github.gamug.evangeliza"
    // SDK API levels are not dependency versions, so they stay here.
    // compileSdk 37.1 is required by the approved Compose artifacts; targetSdk stays 36.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.gamug.evangeliza"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The upload key stays outside the repository (TASK-119). The values come from the
    // environment, so debug builds and CI never need them; bundleRelease fails if they are absent.
    signingConfigs {
        create("release") {
            val storePath = System.getenv("EVANGELIZA_UPLOAD_STORE_FILE")
            if (storePath != null) {
                storeFile = file(storePath)
                storePassword = System.getenv("EVANGELIZA_UPLOAD_STORE_PASSWORD")
                keyAlias = System.getenv("EVANGELIZA_UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("EVANGELIZA_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }

    lint {
        lintConfig = rootProject.file("lint.xml")
        abortOnError = true
        warningsAsErrors = true
    }
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
        vendor.set(JvmVendorSpec.ADOPTIUM)
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

ksp {
    arg("room.generateKotlin", "true")
}

// The folder can be overridden to check the missing-file behaviour without touching bible/.
val bibleDirectory =
    providers
        .gradleProperty("evangeliza.bibleDir")
        .map { rootProject.layout.projectDirectory.dir(it) }
        .orElse(rootProject.layout.projectDirectory.dir("bible"))

androidComponents {
    onVariants { variant ->
        val suffix = variant.name.replaceFirstChar { it.uppercase() }
        val copyBibleAssets =
            tasks.register<CopyBibleAssets>("copy${suffix}BibleAssets") {
                listOf("rvg_2004.csv", "rv_1909.csv", "rv_1858.csv").forEach { name ->
                    sources.from(bibleDirectory.map { it.file(name) })
                }
                requireAll.set(variant.buildType == "release")
            }
        variant.sources.assets?.addGeneratedSourceDirectory(
            copyBibleAssets,
            CopyBibleAssets::outputDir
        )
    }
}

// The Robolectric Android SDK jar is a locked dependency, so tests never download it at run time (adr-016).
val robolectricSdk =
    configurations.create("robolectricSdk") {
        isCanBeConsumed = false
        isTransitive = false
    }

val robolectricSdkDir = layout.buildDirectory.dir("robolectric-sdk")

val copyRobolectricSdk =
    tasks.register<Sync>("copyRobolectricSdk") {
        from(robolectricSdk)
        into(robolectricSdkDir)
    }

tasks.withType<Test>().configureEach {
    dependsOn(copyRobolectricSdk)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", robolectricSdkDir.get().asFile.absolutePath)
    // Classes loaded by Robolectric have no source location, so JaCoCo skips them by default.
    configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.onnxruntime.android)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    robolectricSdk(libs.robolectric.android.all.instrumented)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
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
    source.setFrom(
        "src/main/kotlin",
        "src/test/kotlin",
        "src/androidTest/kotlin"
    )
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Coverage gate (docs/PRODUCT.md section 6): domain and data code only; UI and everything else are excluded.
val coveredPackages =
    listOf("io/github/gamug/evangeliza/domain/**", "io/github/gamug/evangeliza/data/**")

tasks.register<JacocoCoverageVerification>("jacocoCoverageVerification") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description =
        "Fails when line coverage of domain and data code is below 80%. UI code is excluded."
    dependsOn("testDebugUnitTest")
    // Guard: if AGP moves its class output, an empty file tree would pass silently.
    val kotlinClassesDir =
        layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")
    val coveredClassTree =
        kotlinClassesDir.map { dir -> fileTree(dir) { include(coveredPackages) } }
    doFirst {
        check(kotlinClassesDir.get().asFile.isDirectory) {
            "Kotlin class directory not found: ${kotlinClassesDir.get().asFile}. " +
                "Update the path in jacocoCoverageVerification."
        }
        check(!coveredClassTree.get().isEmpty) {
            "No domain or data classes match $coveredPackages. " +
                "Update coveredPackages in app/build.gradle.kts."
        }
    }
    executionData.setFrom(
        layout.buildDirectory.file(
            "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
        )
    )
    classDirectories.setFrom(coveredClassTree)
    sourceDirectories.setFrom("src/main/kotlin")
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
