package crap4kotlin.source

import java.nio.file.Files
import java.nio.file.Path

internal class PathFilter(private val projectRoot: Path, filters: List<String>) {

    private val existingPaths = mutableListOf<Path>()
    private val fragments = mutableListOf<String>()

    init {
        for (filter in filters) {
            val path = projectRoot.resolve(filter).normalize()
            if (Files.exists(path)) existingPaths.add(path.toRealPath()) else fragments.add(filter)
        }
    }

    fun isEmpty(): Boolean = existingPaths.isEmpty() && fragments.isEmpty()

    fun matches(file: Path): Boolean {
        if (isEmpty()) return true
        if (existingPaths.any { file.startsWith(it) }) return true
        val relative = displayPath(projectRoot, file)
        return fragments.any { relative.contains(it) }
    }

    companion object {
        fun displayPath(projectRoot: Path, file: Path): String {
            val shown = if (file.startsWith(projectRoot)) projectRoot.relativize(file) else file
            return shown.joinToString("/").let { if (shown.isAbsolute) "/$it" else it }
        }
    }
}
