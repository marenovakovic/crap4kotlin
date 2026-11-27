package crap4kotlin.report

import java.util.Locale

internal object Verdict {

    fun violations(entries: List<CrapEntry>, threshold: Double): List<CrapEntry> =
        entries.filter { it.crap > threshold }.sortedWith(CrapEntry.worstFirst)

    fun thresholdMessage(violations: List<CrapEntry>, threshold: Double): String {
        val worst = violations.first()
        return String.format(
            Locale.ROOT,
            "CRAP threshold exceeded: %d function(s) above %.1f. Worst: %.1f for %s.%s at %s",
            violations.size,
            threshold,
            worst.crap,
            worst.className,
            worst.name,
            worst.location,
        )
    }

    fun unknownCoverageMessage(entries: List<CrapEntry>): String? {
        val unknown = entries.count { it.coverage == null }
        if (unknown == 0) return null
        return "Warning: $unknown function(s) have no coverage data (Cov% N/A); " +
            "their CRAP assumes 0% coverage."
    }
}
