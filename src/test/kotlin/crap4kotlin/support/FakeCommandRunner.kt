package crap4kotlin.support

import crap4kotlin.process.CommandResult
import crap4kotlin.process.CommandRunner
import java.io.OutputStream
import java.nio.file.Path

internal class FakeCommandRunner(
    private val onStream: (List<String>, Path) -> Int = { _, _ -> 0 },
    private val onCapture: (List<String>, Path) -> CommandResult = { _, _ -> CommandResult(0, "", "") },
) : CommandRunner {

    val streamed = mutableListOf<List<String>>()
    val captured = mutableListOf<List<String>>()

    override fun stream(command: List<String>, directory: Path, output: OutputStream): Int {
        streamed.add(command)
        return onStream(command, directory)
    }

    override fun capture(command: List<String>, directory: Path): CommandResult {
        captured.add(command)
        return onCapture(command, directory)
    }
}
