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
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    id("chance.git-hash")
    id("chance.jacoco")
}

val googlePlayBuildTasks =
    setOf("assemble", "build", "bundle", "check", "connectedCheck", "deviceCheck", "lint", "publish", "test")
val requestedGoogleplayTask =
    gradle.startParameter.taskNames.any { taskName ->
        taskName.substringAfterLast(':').contains("googleplay", ignoreCase = true)
    }
val requestedGenericBuildTask =
    gradle.startParameter.taskNames.any { taskName ->
        taskName.substringAfterLast(':') in googlePlayBuildTasks
    }
val googleServicesJson = file("google-services.json")

if (requestedGoogleplayTask && !googleServicesJson.isFile) {
    throw GradleException(
        "googleplay builds require app/google-services.json",
    )
}

val googlePluginsApplied = googleServicesJson.isFile && (requestedGoogleplayTask || requestedGenericBuildTask)
if (googlePluginsApplied) {
    pluginManager.apply("com.google.gms.google-services")
    pluginManager.apply("com.google.firebase.crashlytics")
}

android {
    namespace = "com.github.jameshnsears.chance"

    compileSdk =
        libs.versions.compileSdk
            .get()
            .toInt()
    compileSdkMinor =
        libs.versions.compileSdkMinor
            .get()
            .toInt()

    defaultConfig {
        applicationId = "com.github.jameshnsears.chance"
        minSdk = 32
        targetSdk = 37
        versionCode = 313237
        versionName = "3.0.2"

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
            if (googlePluginsApplied) {
                extensions.configure<CrashlyticsExtension>("firebaseCrashlytics") {
                    mappingFileUploadEnabled = true
                }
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
    beforeVariants { variant ->
        // Without google-services.json (fresh clones, F-Droid buildserver) googleplay variants
        // cannot be wired for Firebase; disable them so generic tasks only build fdroid.
        if (variant.flavorName == "googleplay" && !googleServicesJson.isFile) {
            variant.enable = false
        }
    }

    onVariants { variant ->
        variant.buildConfigFields?.put(
            "GIT_HASH",
            chanceGitHash.value.map { BuildConfigField("String", "\"$it\"", null) },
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
