package crap4kotlin.coverage

import crap4kotlin.ToolFailure
import crap4kotlin.support.KoverXml
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class KoverXmlParserTest {

    @TempDir
    lateinit var dir: Path

    private fun resource(name: String): Path = Path.of(checkNotNull(javaClass.getResource("/kover/$name")).toURI())

    private fun write(xml: String): Path = dir.resolve("report.xml").also { Files.writeString(it, xml) }

    @Test
    fun `real JVM Kover report maps source lines`() {
        val index = KoverXmlParser.parse(resource("single-jvm-report.xml"))
        val pricing = assertNotNull(index.forSource("demo", "Pricing.kt"))
        assertEquals(100.0, pricing.percentFor(9..13))
        assertEquals(0.0, pricing.percentFor(15..25))
        assertEquals(87.5, pricing.percentFor(35..38))
        assertNull(index.forSource("demo", "Missing.kt"))
    }

    @Test
    fun `real Android Kover report uses slash separated packages`() {
        val index = KoverXmlParser.parse(resource("android-app-reportDebug.xml"))
        val screen = assertNotNull(index.forSource("com.fixture.app", "Screen.kt"))
        assertEquals(0.0, screen.percentFor(22..32))
        assertTrue(screen.percentFor(6..14)!! > 90.0)
    }

    @Test
    fun `default package and duplicate source entries are merged`() {
        val xml = """
            <report name="r">
              <package name="">
                <sourcefile name="Main.kt"><line nr="1" mi="1" ci="1" mb="0" cb="0"/></sourcefile>
                <sourcefile name="Main.kt"><line nr="1" mi="0" ci="2" mb="0" cb="0"/></sourcefile>
              </package>
            </report>
        """.trimIndent()
        assertEquals(75.0, KoverXmlParser.parse(write(xml)).forSource("", "Main.kt")?.percentFor(1..1))
    }

    @Test
    fun `class and method elements are ignored`() {
        val xml = KoverXml.report("p/A.kt" to KoverXml.covered(3)).replace(
            "<package name=\"p\">",
            "<package name=\"p\"><class name=\"p/A\" sourcefilename=\"A.kt\"><method name=\"f\" desc=\"()V\">" +
                "<counter type=\"INSTRUCTION\" missed=\"9\" covered=\"0\"/></method></class>",
        )
        assertEquals(100.0, KoverXmlParser.parse(write(xml)).forSource("p", "A.kt")?.percentFor(1..10))
    }

    @Test
    fun `JaCoCo style doctype is accepted without fetching the DTD`() {
        val xml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<!DOCTYPE report PUBLIC \"-//JACOCO//DTD Report 1.1//EN\" \"http://127.0.0.1:1/report.dtd\">" +
            KoverXml.report("p/A.kt" to KoverXml.covered(1)).substringAfter("?>")
        assertEquals(100.0, KoverXmlParser.parse(write(xml)).forSource("p", "A.kt")?.percentFor(1..1))
    }

    @Test
    fun `external entities are never resolved`() {
        val secret = dir.resolve("secret.txt").also { Files.writeString(it, "42") }
        val xml = """
            <?xml version="1.0"?>
            <!DOCTYPE report [<!ENTITY leak SYSTEM "${secret.toUri()}">]>
            <report name="r"><package name="p"><sourcefile name="A.kt">
            <line nr="1" mi="0" ci="&leak;" mb="0" cb="0"/>
            </sourcefile></package></report>
        """.trimIndent()
        assertFailsWith<ToolFailure> { KoverXmlParser.parse(write(xml)) }
    }

    @Test
    fun `malformed xml is a tool failure`() {
        val failure = assertFailsWith<ToolFailure> { KoverXmlParser.parse(write("<report><package")) }
        assertTrue(failure.message.startsWith("Malformed Kover XML report"), failure.message)
    }

    @Test
    fun `non report xml is a tool failure`() {
        val failure = assertFailsWith<ToolFailure> { KoverXmlParser.parse(write("<html/>")) }
        assertTrue(failure.message.endsWith("missing <report> root element"), failure.message)
    }

    @Test
    fun `invalid line numbers are a tool failure`() {
        val xml = "<report><package name=\"p\"><sourcefile name=\"A.kt\"><line nr=\"x\" mi=\"0\" ci=\"1\"/></sourcefile></package></report>"
        val failure = assertFailsWith<ToolFailure> { KoverXmlParser.parse(write(xml)) }
        assertTrue(failure.message.endsWith("<line> has invalid nr attribute"), failure.message)
    }

    @Test
    fun `missing attributes are a tool failure`() {
        val xml = "<report><package name=\"p\"><sourcefile><line nr=\"1\" mi=\"0\" ci=\"1\"/></sourcefile></package></report>"
        val failure = assertFailsWith<ToolFailure> { KoverXmlParser.parse(write(xml)) }
        assertTrue(failure.message.endsWith("<sourcefile> lacks name attribute"), failure.message)
    }
}
