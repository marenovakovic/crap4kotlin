package crap4kotlin.report

import kotlin.test.Test
import kotlin.test.assertEquals

class CrapScoreTest {

    @Test
    fun `full coverage leaves the complexity`() {
        assertEquals(1.0, CrapScore.of(1, 100.0))
        assertEquals(10.0, CrapScore.of(10, 100.0))
    }

    @Test
    fun `no coverage squares the complexity`() {
        assertEquals(2.0, CrapScore.of(1, 0.0))
        assertEquals(12.0, CrapScore.of(3, 0.0))
        assertEquals(110.0, CrapScore.of(10, 0.0))
    }

    @Test
    fun `partial coverage follows the cubic formula`() {
        assertEquals(10.0 * 10.0 * 0.125 + 10.0, CrapScore.of(10, 50.0))
        assertEquals(4.0 * 0.001 + 2.0, CrapScore.of(2, 90.0), 1e-9)
    }
}
