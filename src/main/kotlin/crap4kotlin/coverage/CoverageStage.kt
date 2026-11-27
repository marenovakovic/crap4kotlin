package crap4kotlin.coverage

import crap4kotlin.ToolFailure
import crap4kotlin.cli.Options
import crap4kotlin.process.CommandRunner
import crap4kotlin.source.BuildLayout
import crap4kotlin.source.PathFilter
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path

internal class CoverageStage(
    private val projectRoot: Path,
    private val options: Options,
    private val commands: CommandRunner,
    private val log: OutputStream,
) {
    private val naming = KoverReportNaming(options.variant)

    fun load(modules: Collection<Path>): Map<Path, CoverageIndex> {
        val reportByModule = modules.associateWith(::reportFor)
        val reports = reportByModule.values.distinct()
        if (!options.useExistingCoverage) regenerate(reports)
        val indexes = reports.associateWith { report ->
            read(report, reportByModule.filterValues { it == report }.keys)
        }
        return reportByModule.mapValues { indexes.getValue(it.value) }
    }

    private fun reportFor(module: Path): Path =
        options.koverReport?.let { projectRoot.resolve(it).normalize() } ?: module.resolve(naming.moduleReport)

    private fun regenerate(reports: List<Path>) {
        val command = coverageCommand()
        reports.forEach(::delete)
        val exit = commands.stream(command, projectRoot, log)
        if (exit != 0) throw ToolFailure("Coverage command failed (exit $exit): ${command.joinToString(" ")}")
    }

    private fun coverageCommand(): List<String> {
        options.coverageCommand?.let { return listOf("sh", "-c", it) }
        val wrapper = BuildLayout.findGradleWrapper(projectRoot)
            ?: throw ToolFailure(
                "No Gradle wrapper (gradlew) found in $projectRoot or its parents. " +
                    "Add one, or pass --coverage-command.",
            )
        return listOf(wrapper.toString(), "--quiet", naming.task)
    }

    private fun delete(report: Path) {
        try {
            Files.deleteIfExists(report)
        } catch (ex: IOException) {
            throw ToolFailure("Cannot delete stale coverage report $report: ${ex.message}")
        }
    }

    private fun read(report: Path, modules: Set<Path>): CoverageIndex {
        if (!Files.isRegularFile(report)) throw ToolFailure(missingReport(report, modules))
        return try {
            KoverXmlParser.parse(report)
        } catch (ex: IOException) {
            throw ToolFailure("Cannot read Kover XML report $report: ${ex.message}")
        }
    }

    private fun missingReport(report: Path, modules: Set<Path>): String {
        val shown = PathFilter.displayPath(projectRoot, report)
        if (options.useExistingCoverage) {
            return "Kover XML report not found: $shown. Generate coverage first, or drop --use-existing-coverage."
        }
        if (options.koverReport != null) {
            return "Kover XML report not found after running coverage: $shown."
        }
        val names = modules.joinToString(", ") { PathFilter.displayPath(projectRoot, it).ifEmpty { "." } }
        return "Kover XML report not found after running coverage: $shown. " +
            "Apply the Kover Gradle plugin (org.jetbrains.kotlinx.kover) to module $names, " +
            "narrow the analysis with path filters or --source-root, or pass --kover-report."
    }
}
