package crap4kotlin

import crap4kotlin.cli.Options
import crap4kotlin.coverage.CoverageStage
import crap4kotlin.kotlin.KotlinParser
import crap4kotlin.process.CommandRunner
import crap4kotlin.report.CrapEntry
import crap4kotlin.report.MetricsSnapshot
import crap4kotlin.report.ReportTable
import crap4kotlin.report.Verdict
import crap4kotlin.source.BuildLayout
import crap4kotlin.source.ChangedFiles
import crap4kotlin.source.SourceSelection
import java.io.PrintStream
import java.nio.file.Path

internal class Analysis(
    private val projectRoot: Path,
    private val out: PrintStream,
    private val err: PrintStream,
    private val commands: CommandRunner,
) {

    fun run(options: Options): ExitCode {
        val files = SourceSelection(projectRoot, ChangedFiles(commands)).select(options)
        if (files.isEmpty()) return nothingToAnalyze(options)
        val moduleOf = files.associateWith { BuildLayout.moduleDirOf(it, projectRoot) }
        val coverage = CoverageStage(projectRoot, options, commands, err).load(moduleOf.values.toSet())
        val scores = KotlinParser().use { parser ->
            val scoring = FunctionScoring(projectRoot, parser)
            files.map { scoring.score(it, coverage.getValue(moduleOf.getValue(it))) }
        }
        val entries = scores.flatMap { it.entries }.sortedWith(CrapEntry.worstFirst)
        out.print(ReportTable.format(entries))
        out.flush()
        MetricsSnapshot.write(projectRoot, entries)
        warnAboutCoverage(scores, entries)
        return verdict(entries, options.threshold)
    }

    private fun nothingToAnalyze(options: Options): ExitCode {
        if (options.changed) {
            out.println("No changed Kotlin source files to analyze.")
            return ExitCode.OK
        }
        throw ToolFailure("No Kotlin source files found to analyze in $projectRoot.", ExitCode.USAGE)
    }

    private fun warnAboutCoverage(scores: List<FunctionScoring.FileScores>, entries: List<CrapEntry>) {
        scores.filter { !it.inCoverageReport && it.entries.isNotEmpty() }
            .forEach { err.println("Warning: ${it.file} is not in its Kover XML report.") }
        Verdict.unknownCoverageMessage(entries)?.let(err::println)
    }

    private fun verdict(entries: List<CrapEntry>, threshold: Double): ExitCode {
        val violations = Verdict.violations(entries, threshold)
        if (violations.isEmpty()) return ExitCode.OK
        err.println(Verdict.thresholdMessage(violations, threshold))
        return ExitCode.THRESHOLD_EXCEEDED
    }
}
