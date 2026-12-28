import chance.buildlogic.ChanceGitHashExtension
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import java.io.File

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

val chanceGitHash = extensions.create<ChanceGitHashExtension>("chanceGitHash")
chanceGitHash.value.set(gitHash)
