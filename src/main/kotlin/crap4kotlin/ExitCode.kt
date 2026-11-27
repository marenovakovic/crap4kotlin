package crap4kotlin

internal enum class ExitCode(val code: Int) {
    OK(0),
    USAGE(1),
    THRESHOLD_EXCEEDED(2),
    FAILURE(3),
}
