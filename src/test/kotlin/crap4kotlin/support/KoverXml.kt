package crap4kotlin.support

internal object KoverXml {

    data class Line(val number: Int, val missed: Int, val covered: Int)

    fun report(vararg sources: Pair<String, List<Line>>): String = buildString {
        append("<?xml version=\"1.0\" ?>\n<report name=\"test\">\n")
        sources.groupBy { it.first.substringBeforeLast('/', "") }.forEach { (pkg, files) ->
            append("<package name=\"").append(pkg).append("\">\n")
            files.forEach { (path, lines) ->
                append("<sourcefile name=\"").append(path.substringAfterLast('/')).append("\">\n")
                lines.forEach { append("<line nr=\"${it.number}\" mi=\"${it.missed}\" ci=\"${it.covered}\" mb=\"0\" cb=\"0\"/>\n") }
                append("</sourcefile>\n")
            }
            append("</package>\n")
        }
        append("</report>\n")
    }

    fun covered(vararg lines: Int): List<Line> = lines.map { Line(it, 0, 1) }

    fun missed(vararg lines: Int): List<Line> = lines.map { Line(it, 1, 0) }
}
