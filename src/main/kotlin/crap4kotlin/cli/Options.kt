package crap4kotlin.cli

internal data class Options(
    val sourceRoots: List<String> = emptyList(),
    val filters: List<String> = emptyList(),
    val changed: Boolean = false,
    val threshold: Double = DEFAULT_THRESHOLD,
    val variant: String? = null,
    val coverageCommand: String? = null,
    val koverReport: String? = null,
    val useExistingCoverage: Boolean = false,
) {
    companion object {
        const val DEFAULT_THRESHOLD = 8.0
    }
}
