package crap4kotlin.source

internal object SourceSets {

    fun isTestSourceSet(name: String): Boolean =
        startsWithWord(name, "test") ||
            startsWithWord(name, "androidTest") ||
            name.endsWith("Test") ||
            name.endsWith("Tests")

    fun sourceSetOf(relativePath: List<String>): String? {
        val src = relativePath.indexOf("src")
        if (src < 0 || src + 2 >= relativePath.size) return null
        return relativePath[src + 1]
    }

    fun isProduction(relativePath: List<String>, requireSourceSet: Boolean): Boolean {
        val sourceSet = sourceSetOf(relativePath) ?: return !requireSourceSet
        return !isTestSourceSet(sourceSet)
    }

    private fun startsWithWord(name: String, prefix: String): Boolean =
        name.startsWith(prefix) && (name.length == prefix.length || name[prefix.length].isUpperCase())
}
