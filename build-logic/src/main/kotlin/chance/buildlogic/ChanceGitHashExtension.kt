package chance.buildlogic

import org.gradle.api.provider.Property

abstract class ChanceGitHashExtension {
    abstract val value: Property<String>
}
