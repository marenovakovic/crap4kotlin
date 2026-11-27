package crap4kotlin.source

import crap4kotlin.ToolFailure
import crap4kotlin.process.CommandRunner
import java.nio.file.Path

internal class ChangedFiles(private val commands: CommandRunner) {

    fun list(projectRoot: Path): Set<Path> {
        val top = Path.of(git(projectRoot, "rev-parse", "--show-toplevel").trim())
        val status = git(projectRoot, "status", "--porcelain=v1", "-z", "--untracked-files=all")
        return parseStatus(status).map { top.resolve(it).normalize() }.toSet()
    }

    private fun git(projectRoot: Path, vararg args: String): String {
        val command = listOf("git", "-C", projectRoot.toString()) + args
        val result = commands.capture(command, projectRoot)
        if (result.exitCode != 0) {
            throw ToolFailure("git ${args.first()} failed (exit ${result.exitCode}): ${result.stderr.trim()}")
        }
        return result.stdout
    }

    companion object {
        fun parseStatus(output: String): List<String> {
            val tokens = output.split('\u0000')
            val paths = mutableListOf<String>()
            var index = 0
            while (index < tokens.size) {
                val token = tokens[index++]
                if (token.length < 4) continue
                val x = token[0]
                val y = token[1]
                if (x == 'R' || x == 'C') index++
                if (x == 'D' || y == 'D') continue
                paths.add(token.substring(3))
            }
            return paths
        }
    }
}
