import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuildConfigField
import io.gitlab.arturbosch.detekt.Detekt
import java.security.MessageDigest
import org.gradle.process.CommandLineArgumentProvider
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    jacoco
}

// Passes the merged debug and release manifests to the unit tests (TASK-140); Gradle builds them first.
abstract class MergedManifestPaths : CommandLineArgumentProvider {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val debug: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val release: RegularFileProperty

    override fun asArguments() = listOf(
        "-Devangeliza.mergedManifest.debug=${debug.get().asFile.absolutePath}",
        "-Devangeliza.mergedManifest.release=${release.get().asFile.absolutePath}"
    )
}

val mergedManifestPaths = objects.newInstance<MergedManifestPaths>()

// Copies bundled files into generated assets with a manifest of their sizes and SHA-256 values (adr-016).
// The Bible text is licensed and the model and indexes are large, so they only ever exist in their git-ignored
// folders and in build/.
abstract class CopyManifestAssets : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val sources: ConfigurableFileCollection

    // Optional `<file>.sha256` files; a present one must match the copied file in every build type.
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val sidecars: ConfigurableFileCollection

    @get:Input
    abstract val folder: Property<String>

    @get:Input
    abstract val help: Property<String>

    @get:Input
    abstract val requireAll: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val (present, missing) = sources.files.partition { it.isFile }
        if (requireAll.get() && missing.isNotEmpty()) {
            val paths = missing.joinToString { it.path }
            throw GradleException(
                "A release build needs every ${folder.get()} file. Missing: $paths. ${help.get()}"
            )
        }
        val target = outputDir.get().asFile.resolve(folder.get())
        target.deleteRecursively()
        target.mkdirs()
        val manifest = sortedMapOf<String, String>()
        present.forEach { file ->
            val (size, hex) = copyWithDigest(file, target.resolve(file.name))
            checkSidecar(file, hex)
            manifest["${file.nameWithoutExtension}.bytes"] = size.toString()
            manifest["${file.nameWithoutExtension}.sha256"] = hex
        }
        manifest["format"] = "1"
        // Written by hand: Properties.store would add a timestamp and break reproducibility.
        target
            .resolve("manifest.properties")
            .writeText(manifest.entries.joinToString("") { "${it.key}=${it.value}\n" })
    }

    // Streams, because the model is over 100 MB.
    private fun copyWithDigest(source: File, destination: File): Pair<Long, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        source.inputStream().use { input ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                    size += read
                }
            }
        }
        return size to digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun checkSidecar(file: File, hex: String) {
        val sidecar = sidecars.files.firstOrNull { it.name == "${file.name}.sha256" }
        if (sidecar == null || !sidecar.isFile) return
        val expected = sidecar.readText().trim().substringBefore(' ').lowercase()
        if (expected != hex) {
            throw GradleException(
                "${file.name} does not match ${sidecar.name} (expected $expected, got $hex). ${help.get()}"
            )
        }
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
        buildConfig = true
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

// The folders can be overridden to check the missing-file behaviour without touching the real ones.
fun folderProperty(name: String, default: String) = providers
    .gradleProperty(name)
    .map { rootProject.layout.projectDirectory.dir(it) }
    .orElse(rootProject.layout.projectDirectory.dir(default))

val bibleDirectory = folderProperty("evangeliza.bibleDir", "bible")
val modelDirectory = folderProperty("evangeliza.modelDir", "models/multilingual-e5-base")
val indexDirectory = folderProperty("evangeliza.indexDir", "indexes")

val modelFiles =
    listOf(
        "model_quantized.onnx",
        "tokenizer.json",
        "tokenizer_config.json",
        "config.json"
    )
val bibleFiles = listOf("rvg_2004.csv", "rv_1909.csv", "rv_1858.csv")
val indexFiles = listOf("rvg_2004.vec")

// The included (default) AI key reaches only release builds, from the LLM_API_KEY environment variable
// (adr-023, Q15). Debug and CI builds get an empty key. Failures never print the value, not even a part.
fun checkedDefaultKey(raw: String): String {
    val value = raw.trim()
    val reason =
        when {
            value.isEmpty() -> "it is not set or is blank"
            value.any { it.code !in 0x20..0x7E } -> "it has a character that is not printable ASCII"
            value.any { it == '"' || it == '\\' } -> "it has a double quote or a backslash"
            else -> null
        }
    if (reason != null) {
        throw GradleException(
            "A release build needs the environment variable LLM_API_KEY: $reason. " +
                "See docs/ENVIRONMENT.md, \"Play internal testing\"."
        )
    }
    return value
}

androidComponents {
    onVariants { variant ->
        val defaultKey =
            if (variant.buildType == "release") {
                // The mapping runs only when the release BuildConfig is generated, never at configuration time.
                providers
                    .environmentVariable("LLM_API_KEY")
                    .orElse("")
                    .map {
                        BuildConfigField(
                            "String",
                            "\"${checkedDefaultKey(it)}\"",
                            "Included AI key"
                        )
                    }
            } else {
                providers.provider {
                    BuildConfigField("String", "\"\"", "Debug and CI builds carry no key")
                }
            }
        checkNotNull(variant.buildConfigFields) {
            "buildConfigFields is not available: enable buildFeatures.buildConfig (adr-023)"
        }.put("DEFAULT_LLM_KEY", defaultKey)
        val suffix = variant.name.replaceFirstChar { it.uppercase() }
        val release = variant.buildType == "release"
        val merged = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        if (release) {
            mergedManifestPaths.release.set(merged)
        } else if (variant.buildType == "debug") {
            mergedManifestPaths.debug.set(merged)
        }

        fun register(
            taskName: String,
            assetFolder: String,
            directory: Provider<Directory>,
            names: List<String>,
            helpText: String,
            withSidecars: Boolean = false
        ) {
            val task =
                tasks.register<CopyManifestAssets>("copy$suffix$taskName") {
                    folder.set(assetFolder)
                    help.set(helpText)
                    requireAll.set(release)
                    names.forEach { name ->
                        sources.from(directory.map { it.file(name) })
                        if (withSidecars) sidecars.from(directory.map { it.file("$name.sha256") })
                    }
                }
            variant.sources.assets?.addGeneratedSourceDirectory(task, CopyManifestAssets::outputDir)
        }
        register(
            "BibleAssets",
            "bible",
            bibleDirectory,
            bibleFiles,
            "See docs/ENVIRONMENT.md, \"Bible text in the build\"."
        )
        val searchHelp = "See docs/ENVIRONMENT.md, \"Search model and index in the build\"."
        register("SearchModelAssets", "search/model", modelDirectory, modelFiles, searchHelp)
        register("SearchIndexAssets", "search/index", indexDirectory, indexFiles, searchHelp, true)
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
    jvmArgumentProviders.add(mergedManifestPaths)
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
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.onnxruntime.android)
    implementation(libs.androidx.room.runtime)
    implementation(libs.okhttp)
    ksp(libs.androidx.room.compiler)
    robolectricSdk(libs.robolectric.android.all.instrumented)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.okhttp.mockwebserver)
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
