@file:JvmName("Formatting")

package com.fixture.core

fun label(count: Int): String =
    when {
        count == 0 -> "none"
        count == 1 -> "one"
        else -> "many"
    }

class Formatter(private val prefix: String) {
    fun format(value: Int?): String {
        val v = value ?: return "$prefix-"
        return if (v < 0) "$prefix(${-v})" else "$prefix$v"
    }

    class Padding(private val width: Int) {
        fun pad(text: String): String {
            if (text.length >= width) return text
            return " ".repeat(width - text.length) + text
        }
    }

    companion object {
        fun dollars(): Formatter = Formatter("$")

        fun parse(text: String): Int? {
            if (text.isBlank()) return null
            if (text.startsWith("-")) return -(text.drop(1).toIntOrNull() ?: return null)
            return text.toIntOrNull()
        }
    }
}
