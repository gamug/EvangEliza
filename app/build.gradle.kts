import io.gitlab.arturbosch.detekt.Detekt

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    jacoco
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
    testImplementation(libs.junit)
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
    source.setFrom("src/main/kotlin", "src/test/kotlin", "src/androidTest/kotlin")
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
