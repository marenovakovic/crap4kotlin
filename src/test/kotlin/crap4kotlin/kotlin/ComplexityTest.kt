package crap4kotlin.kotlin

import crap4kotlin.support.SharedParser
import kotlin.test.Test
import kotlin.test.assertEquals

class ComplexityTest {

    private fun complexity(body: String): Int =
        SharedParser.function("fun f(a: Int, b: Boolean, s: String?, xs: List<Int>): Any? {\n$body\n}", "f").complexity

    @Test
    fun `straight line code has complexity one`() {
        assertEquals(1, complexity("return a + 1"))
    }

    @Test
    fun `each if and else if is a decision`() {
        assertEquals(3, complexity("return if (a > 1) 1 else if (a > 0) 2 else 3"))
    }

    @Test
    fun `loops are decisions`() {
        assertEquals(4, complexity("for (x in xs) {}\nwhile (b) {}\ndo {} while (b)\nreturn null"))
    }

    @Test
    fun `catch clauses are decisions but finally is not`() {
        assertEquals(3, complexity("try { a } catch (e: IllegalStateException) { 1 } catch (e: Exception) { 2 } finally { 3 }\nreturn null"))
    }

    @Test
    fun `boolean operators are decisions`() {
        assertEquals(4, complexity("return (b && a > 1) || a < 0 && b"))
    }

    @Test
    fun `elvis is a decision but safe calls are not`() {
        assertEquals(2, complexity("return s?.trim()?.length ?: 0"))
        assertEquals(1, complexity("return s?.trim()?.lowercase()?.length"))
    }

    @Test
    fun `when entries count their conditions and else is free`() {
        assertEquals(4, complexity("return when (a) { 1, 2 -> \"low\"; 3 -> \"mid\"; else -> \"high\" }"))
        assertEquals(3, complexity("return when { a > 1 -> 1; b -> 2; else -> 3 }"))
    }

    @Test
    fun `when guards are decisions`() {
        assertEquals(4, complexity("return when (s) { is String if s.isEmpty() -> 1; is String -> 2; else -> 3 }"))
    }

    @Test
    fun `lambda bodies count toward the enclosing function`() {
        assertEquals(3, complexity("return xs.filter { it > 0 }.map { if (it > 5) it else 0 }.firstOrNull { b && it > 1 }"))
    }

    @Test
    fun `local functions and anonymous objects count toward the enclosing function`() {
        val body = """
            fun helper(x: Int) = if (x > 0) x else -x
            val listener = object : Runnable { override fun run() { if (b) println(a) } }
            return helper(a) + listener.hashCode()
        """.trimIndent()
        assertEquals(3, complexity(body))
    }

    @Test
    fun `default parameter values are part of the function`() {
        assertEquals(2, SharedParser.function("fun g(x: Int = if (System.nanoTime() > 0) 1 else 2) = x", "g").complexity)
    }
}
