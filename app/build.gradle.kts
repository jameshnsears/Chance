import com.android.build.api.variant.BuildConfigField
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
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

apply(from = "gradle/git-hash.gradle.kts")
apply(from = "gradle/jacoco.gradle.kts")

@Suppress("UNCHECKED_CAST")
val gitHash = extra["chanceGitHash"] as Provider<String>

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
        minSdk = 32
        targetSdk = 37
        versionCode = 3032372
        versionName = "3.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("boolean", "FEATURE_GENERATE_IMPORT_EXPORT_TEST_DATABASE", "false")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("fdroid") {
            dimension = "distribution"
            isDefault = true
            buildConfigField("String", "VARIANT", "\"fdroid\"")
            extensions.configure<CrashlyticsExtension>("firebaseCrashlytics") {
                // No Crashlytics upload for F-Droid: the build has no google-services.json.
                mappingFileUploadEnabled = false
            }
        }
        create("googleplay") {
            dimension = "distribution"
            buildConfigField("String", "VARIANT", "\"googleplay\"")
            extensions.configure<CrashlyticsExtension>("firebaseCrashlytics") {
                mappingFileUploadEnabled = true
            }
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
