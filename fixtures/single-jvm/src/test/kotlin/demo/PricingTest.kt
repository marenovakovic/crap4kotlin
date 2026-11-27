package demo

import kotlin.test.Test
import kotlin.test.assertEquals

class PricingTest {
    @Test
    fun discounts() {
        assertEquals(20, discount(200, true))
        assertEquals(10, discount(200, false))
        assertEquals(0, discount(5, true))
    }

    @Test
    fun cart() {
        assertEquals(100, Cart.of(60, 45, -1).total())
        assertEquals(6, Cart.Line(2).cost(3))
    }
}
