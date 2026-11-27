package crap4kotlin.kotlin

import kotlin.test.Test
import kotlin.test.assertEquals

class LineIndexTest {

    @Test
    fun `offsets map to one based lines`() {
        val index = LineIndex("ab\ncd\n\nef")
        assertEquals(1, index.lineOf(0))
        assertEquals(1, index.lineOf(2))
        assertEquals(2, index.lineOf(3))
        assertEquals(3, index.lineOf(6))
        assertEquals(4, index.lineOf(7))
        assertEquals(4, index.lineOf(8))
    }

    @Test
    fun `empty text is one line`() {
        assertEquals(1, LineIndex("").lineOf(0))
    }
}
