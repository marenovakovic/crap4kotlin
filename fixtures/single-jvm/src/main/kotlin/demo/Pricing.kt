@file:JvmName("PricingRules")

package demo

/**
 * Docs.
 */
@Suppress("unused")
fun discount(total: Int, member: Boolean): Int {
    if (total > 100 && member) return 20
    if (total > 100) return 10
    return 0
}

fun untested(a: Int, b: Int, c: Int): Int {
    if (a > b) {
        if (b > c) return 1
        return 2
    }
    if (c > a) return 3
    return when (a) {
        1 -> 4
        2 -> 5
        else -> 6
    }
}

class Cart(private val items: List<Int>) {
    fun total(): Int = items.filter { it > 0 }.sumOf { if (it > 50) it - 5 else it }

    val empty: Boolean
        get() = items.isEmpty()

    class Line(val qty: Int) {
        fun cost(price: Int): Int {
            if (qty <= 0) return 0
            return qty * price
        }
    }

    companion object {
        @JvmStatic
        fun of(vararg xs: Int): Cart = Cart(xs.toList())
    }
}
