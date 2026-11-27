package crap4kotlin.support

import crap4kotlin.kotlin.KotlinFunction
import crap4kotlin.kotlin.KotlinParser
import crap4kotlin.kotlin.KotlinSource

internal object SharedParser {

    private val parser by lazy { KotlinParser() }

    fun parse(source: String, fileName: String = "Sample.kt"): KotlinSource = parser.parse(fileName, source.trimIndent())

    fun functions(source: String, fileName: String = "Sample.kt"): List<KotlinFunction> = parse(source, fileName).functions

    fun function(source: String, name: String): KotlinFunction = functions(source).single { it.name == name }
}
