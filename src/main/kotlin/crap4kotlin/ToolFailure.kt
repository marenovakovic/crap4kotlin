package crap4kotlin

internal class ToolFailure(
    override val message: String,
    val exitCode: ExitCode = ExitCode.FAILURE,
) : RuntimeException(message)
