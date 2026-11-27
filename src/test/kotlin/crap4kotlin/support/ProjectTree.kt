package crap4kotlin.support

import java.nio.file.Files
import java.nio.file.Path

internal class ProjectTree(val root: Path) {

    fun file(relative: String, content: String = ""): Path {
        val path = root.resolve(relative)
        Files.createDirectories(path.parent)
        Files.writeString(path, content)
        return path
    }

    fun module(relative: String): Path = file(if (relative.isEmpty()) "build.gradle.kts" else "$relative/build.gradle.kts").parent

    fun settings(): Path = file("settings.gradle.kts")

    fun relative(path: Path): String = root.relativize(path).joinToString("/")
}
