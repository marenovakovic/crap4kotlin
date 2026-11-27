package crap4kotlin.kotlin

internal class LineIndex(text: String) {

    private val lineStarts: IntArray = buildList {
        add(0)
        text.forEachIndexed { index, char -> if (char == '\n') add(index + 1) }
    }.toIntArray()

    fun lineOf(offset: Int): Int {
        val found = lineStarts.binarySearch(offset)
        return if (found >= 0) found + 1 else -found - 1
    }
}
