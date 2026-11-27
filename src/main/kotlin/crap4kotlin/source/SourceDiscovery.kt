package crap4kotlin.source

import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

internal object SourceDiscovery {

    fun moduleSources(projectRoot: Path): List<Path> =
        kotlinFiles(projectRoot).filter { SourceSets.isProduction(segments(projectRoot, it), requireSourceSet = true) }

    fun sourcesUnder(roots: List<Path>, projectRoot: Path): List<Path> =
        roots.flatMap { root ->
            val base = if (root.startsWith(projectRoot)) projectRoot else root
            kotlinFiles(root).filter { SourceSets.isProduction(segments(base, it), requireSourceSet = false) }
        }.distinct().sorted()

    private fun kotlinFiles(root: Path): List<Path> {
        val files = mutableListOf<Path>()
        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult =
                if (dir != root && isSkipped(dir)) FileVisitResult.SKIP_SUBTREE else FileVisitResult.CONTINUE

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (attrs.isRegularFile && file.fileName.toString().endsWith(".kt")) files.add(file)
                return FileVisitResult.CONTINUE
            }

            override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult = FileVisitResult.CONTINUE
        })
        return files.sorted()
    }

    private fun isSkipped(dir: Path): Boolean {
        val name = dir.fileName.toString()
        return name.startsWith(".") ||
            name == "node_modules" ||
            name == "buildSrc" ||
            BuildLayout.isBuildRoot(dir) ||
            BuildLayout.isBuildOutput(dir)
    }

    private fun segments(base: Path, file: Path): List<String> =
        base.relativize(file).map { it.toString() }
}
