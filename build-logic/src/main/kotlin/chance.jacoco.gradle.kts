import groovy.ant.AntBuilder
import org.gradle.api.Action
import org.gradle.api.DefaultTask
import org.gradle.api.Task
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withGroovyBuilder
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport
import java.io.File

plugins {
    id("jacoco")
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

val jacocoVersion =
    extensions
        .getByType(VersionCatalogsExtension::class.java)
        .named("libs")
        .findVersion("jacoco")
        .get()
        .requiredVersion

configure<JacocoPluginExtension> {
    // Keep the offline instrumenter and runtime on the same version.
    toolVersion = jacocoVersion
}

dependencies.add("testRuntimeOnly", "org.jacoco:org.jacoco.agent:$jacocoVersion:runtime")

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

// Robolectric loads classes in a sandbox classloader that the JaCoCo agent does not
// instrument. Run the unit tests against offline-instrumented classes instead.
//
// Configured after evaluation so this runs after AGP has wired up the test tasks.
afterEvaluate {
    tasks.withType<Test>().configureEach {
        if (name == "testFdroidDebugUnitTest") {
            dependsOn(jacocoFdroidDebugInstrument)

            extensions.configure<JacocoTaskExtension> {
                isEnabled = false
            }
            systemProperty("jacoco-agent.output", "file")
            systemProperty("jacoco-agent.append", "true")
            systemProperty(
                "jacoco-agent.destfile",
                fdroidDebugUnitTestExec.get().asFile.absolutePath,
            )
            outputs.file(fdroidDebugUnitTestExec)
            doFirst(DeleteFileAction(fdroidDebugUnitTestExec.get().asFile))
            classpath = files(fdroidDebugJacocoOfflineClassesDir) + classpath
        }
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
