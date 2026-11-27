package crap4kotlin.coverage

internal data class LineCounts(val missed: Int, val covered: Int) {
    operator fun plus(other: LineCounts) = LineCounts(missed + other.missed, covered + other.covered)
}

internal class LineCoverage(private val lines: Map<Int, LineCounts>) {

    fun percentFor(range: IntRange): Double? {
        var missed = 0L
        var covered = 0L
        for ((line, counts) in lines) {
            if (line in range) {
                missed += counts.missed
                covered += counts.covered
            }
        }
        val total = missed + covered
        if (total == 0L) return null
        return covered * 100.0 / total
    }
}
