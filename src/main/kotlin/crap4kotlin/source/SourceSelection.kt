package crap4kotlin.source

import crap4kotlin.ExitCode
import crap4kotlin.ToolFailure
import crap4kotlin.cli.Options
import java.nio.file.Files
import java.nio.file.Path

internal class SourceSelection(private val projectRoot: Path, private val changedFiles: ChangedFiles) {

    fun select(options: Options): List<Path> {
        val filter = PathFilter(projectRoot, options.filters)
        val matching = discover(options.sourceRoots).filter(filter::matches)
        if (!options.changed) return matching
        val changed = changedFiles.list(projectRoot)
        return matching.filter { it in changed }
    }

    private fun discover(roots: List<String>): List<Path> {
        if (roots.isEmpty()) return SourceDiscovery.moduleSources(projectRoot)
        return SourceDiscovery.sourcesUnder(roots.map(::sourceRoot), projectRoot)
    }

    private fun sourceRoot(root: String): Path {
        val path = projectRoot.resolve(root).normalize()
        if (!Files.isDirectory(path)) throw ToolFailure("Source root is not a directory: $root", ExitCode.USAGE)
        return path.toRealPath()
    }
}
