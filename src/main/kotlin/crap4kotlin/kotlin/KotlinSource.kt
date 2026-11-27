package crap4kotlin.kotlin

internal data class KotlinSource(
    val packageName: String,
    val fileName: String,
    val functions: List<KotlinFunction>,
)
