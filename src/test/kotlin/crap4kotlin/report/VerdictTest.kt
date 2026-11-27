package crap4kotlin.report

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VerdictTest {

    private val entries = listOf(
        CrapEntry("ok", "a.A", "A.kt", 1, 2, 100.0),
        CrapEntry("edge", "a.A", "A.kt", 5, 8, 100.0),
        CrapEntry("bad", "a.A", "A.kt", 9, 3, null),
        CrapEntry("worse", "a.B", "B.kt", 2, 4, 0.0),
    )

    @Test
    fun `violations are scores strictly above the threshold, worst first`() {
        assertEquals(listOf("worse", "bad"), Verdict.violations(entries, 8.0).map { it.name })
        assertEquals(emptyList(), Verdict.violations(entries, 20.0))
        assertEquals(4, Verdict.violations(entries, 0.0).size)
    }

    @Test
    fun `threshold message names the worst function`() {
        assertEquals(
            "CRAP threshold exceeded: 2 function(s) above 8.0. Worst: 20.0 for a.B.worse at B.kt:2",
            Verdict.thresholdMessage(Verdict.violations(entries, 8.0), 8.0),
        )
    }

    @Test
    fun `unknown coverage is called out`() {
        assertEquals(
            "Warning: 1 function(s) have no coverage data (Cov% N/A); their CRAP assumes 0% coverage.",
            Verdict.unknownCoverageMessage(entries),
        )
        assertNull(Verdict.unknownCoverageMessage(entries.filter { it.coverage != null }))
    }
}
