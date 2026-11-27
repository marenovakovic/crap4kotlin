package crap4kotlin.report

internal data class CrapEntry(
    val name: String,
    val className: String,
    val file: String,
    val line: Int,
    val complexity: Int,
    val coverage: Double?,
) {
    val crap: Double = CrapScore.of(complexity, coverage ?: 0.0)

    val location: String get() = "$file:$line"

    companion object {
        val worstFirst: Comparator<CrapEntry> = compareByDescending<CrapEntry> { it.crap }
            .thenBy { it.className }
            .thenBy { it.name }
            .thenBy { it.file }
            .thenBy { it.line }
    }
}
