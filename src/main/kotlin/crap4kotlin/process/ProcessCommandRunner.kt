package crap4kotlin.process

import crap4kotlin.ToolFailure
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Path
import java.util.concurrent.CompletableFuture

internal class ProcessCommandRunner : CommandRunner {

    override fun stream(command: List<String>, directory: Path, output: OutputStream): Int {
        val process = start(ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true), command)
        process.outputStream.close()
        process.inputStream.transferTo(output)
        output.flush()
        return process.waitFor()
    }

    override fun capture(command: List<String>, directory: Path): CommandResult {
        val process = start(ProcessBuilder(command).directory(directory.toFile()), command)
        process.outputStream.close()
        val stderr = CompletableFuture.supplyAsync { process.errorStream.readBytes() }
        val stdout = process.inputStream.readBytes()
        val exitCode = process.waitFor()
        return CommandResult(exitCode, String(stdout), String(stderr.get()))
    }

    private fun start(builder: ProcessBuilder, command: List<String>): Process =
        try {
            builder.start()
        } catch (ex: IOException) {
            throw ToolFailure("Cannot run ${command.first()}: ${ex.message}")
        }
}
