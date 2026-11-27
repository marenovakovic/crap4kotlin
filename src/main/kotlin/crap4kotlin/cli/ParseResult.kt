package crap4kotlin.cli

internal sealed interface ParseResult {
    data object Help : ParseResult
    data class Run(val options: Options) : ParseResult
    data class Invalid(val message: String) : ParseResult
}
