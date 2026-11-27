package crap4kotlin.report

import kotlin.test.Test
import kotlin.test.assertEquals

class CrapEntryTest {

    private fun entry(name: String, complexity: Int, coverage: Double?, className: String = "a.B", line: Int = 1) =
        CrapEntry(name, className, "src/main/kotlin/a/B.kt", line, complexity, coverage)

    @Test
    fun `unknown coverage scores as zero coverage`() {
        assertEquals(12.0, entry("f", 3, null).crap)
        assertEquals(2.0, entry("g", 1, null).crap)
    }

    @Test
    fun `location joins file and line`() {
        assertEquals("src/main/kotlin/a/B.kt:7", entry("f", 1, 100.0, line = 7).location)
    }

    @Test
    fun `worst first sorts by score then identity`() {
        val sorted = listOf(
            entry("low", 1, 100.0),
            entry("b", 3, null, className = "z.Z"),
            entry("a", 3, null, className = "z.Z"),
            entry("high", 5, 0.0),
            entry("b", 3, 0.0, className = "a.A"),
        ).sortedWith(CrapEntry.worstFirst).map { "${it.className}.${it.name}" }
        assertEquals(listOf("a.B.high", "a.A.b", "z.Z.a", "z.Z.b", "a.B.low"), sorted)
    }
}
