package crap4kotlin.coverage

import crap4kotlin.ToolFailure
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import javax.xml.stream.XMLStreamException
import javax.xml.stream.XMLStreamReader

internal object KoverXmlParser {

    fun parse(report: Path): CoverageIndex =
        try {
            Files.newInputStream(report).use { parse(it) }
        } catch (ex: XMLStreamException) {
            throw ToolFailure("Malformed Kover XML report $report: ${ex.message}")
        } catch (ex: MalformedReport) {
            throw ToolFailure("Malformed Kover XML report $report: ${ex.message}")
        }

    fun parse(input: InputStream): CoverageIndex {
        val reader = secureFactory().createXMLStreamReader(input)
        try {
            return CoverageIndex(Collector().collect(reader))
        } finally {
            reader.close()
        }
    }

    private fun secureFactory(): XMLInputFactory = XMLInputFactory.newInstance().apply {
        setProperty(XMLInputFactory.SUPPORT_DTD, false)
        setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
    }

    private class Collector {
        private val sources = mutableMapOf<String, MutableMap<Int, LineCounts>>()
        private var packageName = ""
        private var lines: MutableMap<Int, LineCounts>? = null
        private var sawReport = false

        fun collect(reader: XMLStreamReader): Map<String, LineCoverage> {
            while (reader.hasNext()) {
                when (reader.next()) {
                    XMLStreamConstants.START_ELEMENT -> start(reader)
                    XMLStreamConstants.END_ELEMENT -> end(reader.localName)
                }
            }
            if (!sawReport) throw MalformedReport("missing <report> root element")
            return sources.mapValues { LineCoverage(it.value) }
        }

        private fun start(reader: XMLStreamReader) {
            when (reader.localName) {
                "report" -> sawReport = true
                "package" -> packageName = attribute(reader, "name")
                "sourcefile" -> lines = sources.getOrPut(CoverageIndex.key(packageName, attribute(reader, "name"))) {
                    mutableMapOf()
                }
                "line" -> lines?.let { line(reader, it) }
            }
        }

        private fun end(name: String) {
            when (name) {
                "package" -> packageName = ""
                "sourcefile" -> lines = null
            }
        }

        private fun line(reader: XMLStreamReader, target: MutableMap<Int, LineCounts>) {
            val number = number(reader, "nr")
            val counts = LineCounts(number(reader, "mi"), number(reader, "ci"))
            target.merge(number, counts, LineCounts::plus)
        }

        private fun number(reader: XMLStreamReader, name: String): Int =
            attribute(reader, name).toIntOrNull() ?: throw MalformedReport("<line> has invalid $name attribute")

        private fun attribute(reader: XMLStreamReader, name: String): String =
            reader.getAttributeValue(null, name) ?: throw MalformedReport("<${reader.localName}> lacks $name attribute")
    }

    private class MalformedReport(override val message: String) : RuntimeException(message)
}
