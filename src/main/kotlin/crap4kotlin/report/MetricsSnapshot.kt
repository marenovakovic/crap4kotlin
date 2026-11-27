package crap4kotlin.report

import crap4kotlin.ToolFailure
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal object MetricsSnapshot {

    fun write(projectRoot: Path, entries: List<CrapEntry>): Path {
        val target = projectRoot.resolve(".metrics").resolve("crap.edn")
        try {
            Files.createDirectories(target.parent)
            Files.writeString(target, render(entries))
        } catch (ex: IOException) {
            throw ToolFailure("Cannot write metrics snapshot $target: ${ex.message}")
        }
        return target
    }

    fun render(entries: List<CrapEntry>): String =
        entries.joinToString(separator = "\n           ", prefix = "{:entries [", postfix = "]}\n") { entry ->
            listOf(
                ":name ${string(entry.name)}",
                ":namespace ${string(entry.className)}",
                ":file ${string(entry.file)}",
                ":line ${entry.line}",
                ":complexity ${entry.complexity}",
                ":coverage ${entry.coverage ?: "nil"}",
                ":crap ${entry.crap}",
            ).joinToString(separator = " ", prefix = "{", postfix = "}")
        }

    private fun string(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\t' -> append("\\t")
                '\r' -> append("\\r")
                else -> append(char)
            }
        }
        append('"')
    }
}
