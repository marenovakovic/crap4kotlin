package crap4kotlin.source

import java.nio.file.Files
import java.nio.file.Path

internal object BuildLayout {

    private val buildScripts = listOf("build.gradle.kts", "build.gradle")
    private val settingsScripts = listOf("settings.gradle.kts", "settings.gradle")

    fun isModule(dir: Path): Boolean = buildScripts.any { Files.isRegularFile(dir.resolve(it)) }

    fun isBuildRoot(dir: Path): Boolean = settingsScripts.any { Files.isRegularFile(dir.resolve(it)) }

    fun isBuildOutput(dir: Path): Boolean {
        val parent = dir.parent ?: return false
        return dir.fileName.toString() == "build" && (isModule(parent) || isBuildRoot(parent))
    }

    fun moduleDirOf(file: Path, projectRoot: Path): Path {
        var current: Path? = file.parent
        while (current != null && current.startsWith(projectRoot)) {
            if (isModule(current)) return current
            current = current.parent
        }
        return projectRoot
    }

    fun findGradleWrapper(projectRoot: Path): Path? {
        var current: Path? = projectRoot
        while (current != null) {
            val wrapper = current.resolve("gradlew")
            if (Files.isRegularFile(wrapper)) return wrapper
            current = current.parent
        }
        return null
    }
}
