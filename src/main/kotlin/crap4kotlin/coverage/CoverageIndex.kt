package crap4kotlin.coverage

internal class CoverageIndex(private val sources: Map<String, LineCoverage>) {

    fun forSource(packageName: String, fileName: String): LineCoverage? = sources[key(packageName, fileName)]

    companion object {
        fun key(packageName: String, fileName: String): String {
            val packagePath = packageName.replace('.', '/').trim('/')
            return if (packagePath.isEmpty()) fileName else "$packagePath/$fileName"
        }
    }
}
