import com.android.build.api.variant.BuildConfigField
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import groovy.ant.AntBuilder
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

@CacheableTask
abstract class JacocoInstrumentTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDirs: ConfigurableFileCollection

    @get:Classpath
    abstract val jacocoAntClasspath: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun instrument() {
        val outputDirPath = outputDir.get().asFile.path

        // Project.ant is deprecated; build the Ant builder directly.
        val ant = AntBuilder()

        ant.withGroovyBuilder {
            "taskdef"(
                "name" to "instrument",
                "classname" to "org.jacoco.ant.InstrumentTask",
                "classpath" to jacocoAntClasspath.asPath,
            )
        }

        inputDirs.files.forEach { inputDir ->
            if (inputDir.exists()) {
                ant.withGroovyBuilder {
                    "instrument"("destdir" to outputDirPath) {
                        "fileset"("dir" to inputDir.path)
                    }
                }
            }
        }
    }
}

class DeleteFileAction(
    private val file: File,
) : Action<Task> {
    override fun execute(task: Task) {
        file.delete()
    }
}

jacoco {
    // Keep the offline instrumenter and runtime on the same version.
    toolVersion = libs.versions.jacoco.get()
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

val fdroidDebugKotlinClasses =
    layout.buildDirectory.dir(
        "intermediates/built_in_kotlinc/fdroidDebug/compileFdroidDebugKotlin/classes",
    )
val fdroidDebugJavaClasses =
    layout.buildDirectory.dir(
        "intermediates/javac/fdroidDebug/compileFdroidDebugJavaWithJavac/classes",
    )
val fdroidDebugClassDirectories =
    files(
        fileTree(fdroidDebugKotlinClasses) {
            exclude("**/R.class", "**/R\$*.class", "**/BuildConfig.*", "**/Manifest*.*")
        },
        fileTree(fdroidDebugJavaClasses) {
            exclude("**/R.class", "**/R\$*.class", "**/BuildConfig.*", "**/Manifest*.*")
        },
    )
val fdroidDebugSourceDirectories = files("src/main/java", "src/debug/java")

val fdroidDebugJacocoOfflineClasses =
    layout.buildDirectory.dir("intermediates/jacoco_offline/fdroidDebug/classes")
val fdroidDebugJacocoOfflineClassesDir = fdroidDebugJacocoOfflineClasses.get().asFile

val jacocoFdroidDebugInstrument =
    tasks.register<JacocoInstrumentTask>("jacocoFdroidDebugInstrument") {
        description = "jacocoFdroidDebugInstrument"
        dependsOn("compileFdroidDebugKotlin", "compileFdroidDebugJavaWithJavac")
        inputDirs.from(fdroidDebugKotlinClasses, fdroidDebugJavaClasses)
        jacocoAntClasspath.from(configurations.named("jacocoAnt"))
        outputDir.set(fdroidDebugJacocoOfflineClasses)
    }

val fdroidDebugUnitTestExec =
    layout.buildDirectory.file("outputs/jacoco_offline/fdroidDebugUnitTest/testFdroidDebugUnitTest.exec")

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
        versionCode = 2932372
        versionName = "3.0.0"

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
            all { test ->
                if (test.name == "testFdroidDebugUnitTest") {
                    test.dependsOn(jacocoFdroidDebugInstrument)

                    // Robolectric loads classes in a sandbox classloader that the
                    // JaCoCo agent does not instrument. Use offline-instrumented
                    // classes instead.
                    test.extensions.configure<JacocoTaskExtension> {
                        isEnabled = false
                    }
                    test.systemProperty("jacoco-agent.output", "file")
                    test.systemProperty("jacoco-agent.append", "true")
                    test.systemProperty(
                        "jacoco-agent.destfile",
                        fdroidDebugUnitTestExec.get().asFile.absolutePath,
                    )
                    test.outputs.file(fdroidDebugUnitTestExec)
                    test.doFirst(DeleteFileAction(fdroidDebugUnitTestExec.get().asFile))
                    test.classpath = files(fdroidDebugJacocoOfflineClassesDir) + test.classpath
                }
            }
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

tasks.register<JacocoReport>("jacocoFdroidDebugUnitTestReport") {
    description = "jacocoFdroidDebugUnitTestReport"
    dependsOn("testFdroidDebugUnitTest")
    classDirectories.setFrom(fdroidDebugClassDirectories)
    sourceDirectories.setFrom(fdroidDebugSourceDirectories)
    executionData.setFrom(fdroidDebugUnitTestExec)
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/unitTest.xml"))
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/unitTest/html"))
        csv.required.set(false)
    }
}

tasks.register<JacocoReport>("jacocoFdroidDebugAndroidTestReport") {
    description = "jacocoFdroidDebugAndroidTestReport"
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
    testRuntimeOnly("org.jacoco:org.jacoco.agent:${libs.versions.jacoco.get()}:runtime")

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
