package crap4kotlin

import crap4kotlin.cli.ArgumentParser
import crap4kotlin.cli.ParseResult
import crap4kotlin.cli.Usage
import crap4kotlin.process.CommandRunner
import java.io.PrintStream
import java.nio.file.Path

internal class Crap4Kotlin(
    private val projectRoot: Path,
    private val out: PrintStream,
    private val err: PrintStream,
    private val commands: CommandRunner,
) {

    fun run(args: List<String>): Int = execute(args).code

    private fun execute(args: List<String>): ExitCode = when (val parsed = ArgumentParser.parse(args)) {
        ParseResult.Help -> {
            out.println(Usage.TEXT)
            ExitCode.OK
        }
        is ParseResult.Invalid -> {
            err.println("Error: ${parsed.message}")
            err.println()
            err.println(Usage.TEXT)
            ExitCode.USAGE
        }
        is ParseResult.Run -> analyze(parsed)
    }

    private fun analyze(parsed: ParseResult.Run): ExitCode =
        try {
            Analysis(projectRoot, out, err, commands).run(parsed.options)
        } catch (failure: ToolFailure) {
            err.println("Error: ${failure.message}")
            failure.exitCode
        }
}
