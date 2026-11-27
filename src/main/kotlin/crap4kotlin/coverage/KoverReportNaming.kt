package crap4kotlin.coverage

internal class KoverReportNaming(variant: String?) {

    private val suffix = variant?.replaceFirstChar(Char::uppercaseChar).orEmpty()

    val task: String = "koverXmlReport$suffix"

    val moduleReport: String = "build/reports/kover/report$suffix.xml"
}
