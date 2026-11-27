package crap4kotlin.report

internal object CrapScore {
    fun of(complexity: Int, coveragePercent: Double): Double {
        val cc = complexity.toDouble()
        val uncovered = 1.0 - coveragePercent / 100.0
        return cc * cc * uncovered * uncovered * uncovered + cc
    }
}
