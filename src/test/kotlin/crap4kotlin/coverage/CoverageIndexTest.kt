package crap4kotlin.coverage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class CoverageIndexTest {

    @Test
    fun `keys join the package path and file name`() {
        assertEquals("com/example/A.kt", CoverageIndex.key("com.example", "A.kt"))
        assertEquals("com/example/A.kt", CoverageIndex.key("com/example", "A.kt"))
        assertEquals("A.kt", CoverageIndex.key("", "A.kt"))
    }

    @Test
    fun `lookup uses the Kotlin package`() {
        val lines = LineCoverage(emptyMap())
        val index = CoverageIndex(mapOf("com/example/A.kt" to lines))
        assertSame(lines, index.forSource("com.example", "A.kt"))
        assertNull(index.forSource("com.other", "A.kt"))
    }

    @Test
    fun `variant naming picks the task and report file`() {
        assertEquals("koverXmlReport", KoverReportNaming(null).task)
        assertEquals("build/reports/kover/report.xml", KoverReportNaming(null).moduleReport)
        assertEquals("koverXmlReportDebug", KoverReportNaming("debug").task)
        assertEquals("build/reports/kover/reportFreeDebug.xml", KoverReportNaming("freeDebug").moduleReport)
    }
}
