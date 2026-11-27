package crap4kotlin.kotlin

internal data class KotlinFunction(
    val name: String,
    val className: String,
    val startLine: Int,
    val endLine: Int,
    val complexity: Int,
)
