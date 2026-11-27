package com.fixture.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatterTest {
    @Test
    fun labels() {
        assertEquals("none", label(0))
        assertEquals("one", label(1))
        assertEquals("many", label(7))
    }

    @Test
    fun formats() {
        val f = Formatter.dollars()
        assertEquals("$-", f.format(null))
        assertEquals("$(3)", f.format(-3))
        assertEquals("$4", f.format(4))
    }

    @Test
    fun pads() {
        assertEquals("  ab", Formatter.Padding(4).pad("ab"))
        assertEquals("abcde", Formatter.Padding(4).pad("abcde"))
    }

    @Test
    fun parses() {
        assertNull(Formatter.parse(" "))
        assertEquals(-5, Formatter.parse("-5"))
        assertEquals(7, Formatter.parse("7"))
    }
}
