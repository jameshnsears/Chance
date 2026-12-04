import com.android.build.api.variant.BuildConfigField
import io.gitlab.arturbosch.detekt.Detekt

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    id("jacoco")
}

abstract class GitHashValueSource : ValueSource<String, GitHashValueSource.Parameters> {
    interface Parameters : ValueSourceParameters {
        @get:Input
        val gitDirectory: Property<String>

        @get:InputFiles
        val gitMetadataFiles: ConfigurableFileCollection
    }

    override fun obtain(): String {
        val gitDirectory = File(parameters.gitDirectory.get())

        return try {
            val head = File(gitDirectory, "HEAD").readText().trim()
            val objectId =
                if (head.startsWith("ref: ")) {
                    val ref = head.removePrefix("ref: ").trim()
                    if (!ref.startsWith("refs/")) {
                        return "unknown"
                    }

                    val looseRef = File(gitDirectory, ref)
                    if (looseRef.isFile) {
                        looseRef.readText().trim()
                    } else {
                        File(gitDirectory, "packed-refs").useLines { lines ->
                            lines.firstNotNullOfOrNull { line ->
                                val separator = line.indexOf(' ')
                                if (separator > 0 && line.substring(separator + 1) == ref) {
                                    line.substring(0, separator)
                                } else {
                                    null
                                }
                            }
                        } ?: return "unknown"
                    }
                } else {
                    head
                }

            if (
                (objectId.length == 40 || objectId.length == 64) &&
                objectId.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }
            ) {
                objectId.take(8)
            } else {
                "unknown"
            }
        } catch (_: Exception) {
            "unknown"
        }
    }
}

val gitMetadataLocation = rootProject.file(".git")
val gitDirectory =
    if (gitMetadataLocation.isFile) {
        val gitDirectoryPath = gitMetadataLocation.readText().trim().removePrefix("gitdir: ")
        File(gitMetadataLocation.parentFile, gitDirectoryPath)
    } else {
        gitMetadataLocation
    }
val gitHash =
    providers
        .environmentVariable("GIT_HASH")
        .orElse(
            providers.of(GitHashValueSource::class) {
                parameters.gitDirectory.set(gitDirectory.absolutePath)
                if (gitMetadataLocation.isFile) {
                    parameters.gitMetadataFiles.from(gitMetadataLocation)
                }
                parameters.gitMetadataFiles.from(
                    File(gitDirectory, "HEAD"),
                    File(gitDirectory, "packed-refs"),
                    rootProject.fileTree(File(gitDirectory, "refs")),
                )
            },
        ).map { it.trim().take(8) }

android {
    namespace = "com.github.jameshnsears.chance"
    compileSdk {
        version =
            release(
                libs.versions.compileSdk
                    .get()
                    .toInt(),
            ) {
                minorApiLevel = 2
            }
    }

    defaultConfig {
        applicationId = "com.github.jameshnsears.chance"
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.targetSdk
                .get()
                .toInt()
        versionCode =
            libs.versions.appVersionCode
                .get()
                .toInt()
        versionName = libs.versions.appVersionName.get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("boolean", "FEATURE_GENERATE_IMPORT_EXPORT_TEST_DATABASE", "false")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("fdroid") {
            dimension = "distribution"
            isDefault = true
            buildConfigField("String", "VARIANT", "\"fdroid\"")
        }
        create("googleplay") {
            dimension = "distribution"
            buildConfigField("String", "VARIANT", "\"googleplay\"")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }

        debug {
            buildConfigField("boolean", "FEATURE_GENERATE_IMPORT_EXPORT_TEST_DATABASE", "true")
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        getByName("test") {
            resources.directories.add("src/main/assets")
        }
    }

    lint {
        baseline = file("../config/lint/baseline.xml")
        showAll = true
        explainIssues = true
        abortOnError = true
    }
}

val fdroidDebugClassDirectories =
    files(
        fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/fdroidDebug")) {
            exclude("**/R.class", "**/R\$*.class", "**/BuildConfig.*", "**/Manifest*.*")
        },
        fileTree(layout.buildDirectory.dir("intermediates/javac/fdroidDebug")) {
            exclude("**/R.class", "**/R\$*.class", "**/BuildConfig.*", "**/Manifest*.*")
        },
    )
val fdroidDebugSourceDirectories = files("src/main/java", "src/debug/java")

tasks.register<JacocoReport>("jacocoFdroidDebugUnitTestReport") {
    dependsOn("testFdroidDebugUnitTest")
    classDirectories.setFrom(fdroidDebugClassDirectories)
    sourceDirectories.setFrom(fdroidDebugSourceDirectories)
    executionData.setFrom(
        layout.buildDirectory.file(
            "outputs/unit_test_code_coverage/fdroidDebugUnitTest/testFdroidDebugUnitTest.exec",
        ),
    )
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/unitTest.xml"))
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/unitTest/html"))
        csv.required.set(false)
    }
}

tasks.register<JacocoReport>("jacocoFdroidDebugAndroidTestReport") {
    dependsOn("connectedFdroidDebugAndroidTest")
    classDirectories.setFrom(fdroidDebugClassDirectories)
    sourceDirectories.setFrom(fdroidDebugSourceDirectories)
    executionData.setFrom(
        fileTree(layout.buildDirectory.dir("outputs/code_coverage/fdroidDebugAndroidTest")) {
            include("**/*.ec")
        },
    )
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/androidTest.xml"))
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/androidTest/html"))
        csv.required.set(false)
    }
}

androidComponents {
    onVariants { variant ->
        variant.buildConfigFields?.put(
            "GIT_HASH",
            gitHash.map { BuildConfigField("String", "\"$it\"", null) },
        )
    }
}

detekt {
    toolVersion = libs.versions.detekt.get()
    config.setFrom(files("../config/detekt/detekt.yml"))
    baseline = file("../config/detekt/baseline.xml")
}

tasks.withType<Detekt>().configureEach {
    reports {
        txt.required.set(true)
        txt.outputLocation.set(rootProject.file("detekt-report.txt"))
    }
}

sqldelight {
    databases {
        create("ChanceDatabase") {
            packageName.set("com.github.jameshnsears.chance.data.repository.sql.local")
            srcDirs.setFrom("src/main/sqldelight")
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.ui.automator)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.leakcanary.android)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.google.material)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.sqldelight.androidDriver)
    implementation(libs.sqldelight.coroutinesExtensions)
    implementation(libs.sqldelight.primitiveAdapters)
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.timber)
    implementation(libs.reorderable)

    "googleplayImplementation"(platform(libs.firebase.bom))
    "googleplayImplementation"(libs.firebase.crashlytics)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinTest)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.sqldelight.sqliteDriver)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.robolectric)
}

googleServices {
    // Allow F-Droid builds without a google-services.json file.
    missingGoogleServicesStrategy = com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
}
