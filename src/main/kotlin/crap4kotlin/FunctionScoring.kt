package crap4kotlin

import crap4kotlin.coverage.CoverageIndex
import crap4kotlin.kotlin.KotlinParser
import crap4kotlin.report.CrapEntry
import crap4kotlin.source.PathFilter
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal class FunctionScoring(private val projectRoot: Path, private val parser: KotlinParser) {

    data class FileScores(val file: String, val entries: List<CrapEntry>, val inCoverageReport: Boolean)

    fun score(file: Path, coverage: CoverageIndex): FileScores {
        val shown = PathFilter.displayPath(projectRoot, file)
        val source = parser.parse(file.fileName.toString(), read(file))
        val lines = coverage.forSource(source.packageName, source.fileName)
        val entries = source.functions.map { function ->
            CrapEntry(
                name = function.name,
                className = function.className,
                file = shown,
                line = function.startLine,
                complexity = function.complexity,
                coverage = lines?.percentFor(function.startLine..function.endLine),
            )
        }
        return FileScores(shown, entries, lines != null)
    }

    private fun read(file: Path): String =
        try {
            Files.readString(file)
        } catch (ex: IOException) {
            throw ToolFailure("Cannot read Kotlin source $file: ${ex.message}")
        }
}
