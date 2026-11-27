package crap4kotlin.report

import java.util.Locale

internal object ReportTable {

    private val headers = listOf("Function", "Class", "CC", "Cov%", "CRAP", "Location")
    private val rightAligned = setOf(2, 3, 4)

    fun format(entries: List<CrapEntry>): String {
        val rows = entries.map(::cells)
        val widths = headers.indices.map { column -> (rows.map { it[column] } + headers[column]).maxOf { it.length } }
        val header = line(headers, widths)
        val body = rows.map { line(it, widths) }
        val width = (body + header).maxOf { it.length }
        return (listOf("CRAP Report", "===========", header, "-".repeat(width)) + body).joinToString("\n", postfix = "\n")
    }

    private fun cells(entry: CrapEntry): List<String> = listOf(
        entry.name,
        entry.className,
        entry.complexity.toString(),
        entry.coverage?.let { String.format(Locale.ROOT, "%.1f%%", it) } ?: "N/A",
        String.format(Locale.ROOT, "%.1f", entry.crap),
        entry.location,
    )

    private fun line(cells: List<String>, widths: List<Int>): String =
        cells.mapIndexed { column, cell ->
            if (column in rightAligned) cell.padStart(widths[column]) else cell.padEnd(widths[column])
        }.joinToString("  ").trimEnd()
}
