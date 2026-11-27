package shared

import kotlin.test.Test
import kotlin.test.assertEquals

class UtilTest {
    @Test
    fun clamps() {
        assertEquals(1, clamp(0, 1, 5))
        assertEquals(5, clamp(9, 1, 5))
        assertEquals(3, clamp(3, 1, 5))
    }
}
