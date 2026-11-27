package crap4kotlin.coverage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LineCoverageTest {

    private val coverage = LineCoverage(
        mapOf(
            3 to LineCounts(missed = 0, covered = 6),
            4 to LineCounts(missed = 2, covered = 2),
            8 to LineCounts(missed = 10, covered = 0),
        ),
    )

    @Test
    fun `coverage is instruction weighted over the lines in range`() {
        assertEquals(80.0, coverage.percentFor(1..5))
        assertEquals(100.0, coverage.percentFor(3..3))
        assertEquals(0.0, coverage.percentFor(8..20))
        assertEquals(40.0, coverage.percentFor(1..10))
    }

    @Test
    fun `ranges without instructions have unknown coverage`() {
        assertNull(coverage.percentFor(5..7))
        assertNull(LineCoverage(emptyMap()).percentFor(1..100))
        assertNull(LineCoverage(mapOf(1 to LineCounts(0, 0))).percentFor(1..1))
    }

    @Test
    fun `counts add up`() {
        assertEquals(LineCounts(3, 5), LineCounts(1, 2) + LineCounts(2, 3))
    }
}
