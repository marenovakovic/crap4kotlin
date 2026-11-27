package crap4kotlin.process

import java.io.OutputStream
import java.nio.file.Path

internal interface CommandRunner {
    fun stream(command: List<String>, directory: Path, output: OutputStream): Int

    fun capture(command: List<String>, directory: Path): CommandResult
}

internal data class CommandResult(val exitCode: Int, val stdout: String, val stderr: String)
