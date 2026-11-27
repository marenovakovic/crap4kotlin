package crap4kotlin.cli

internal object ArgumentParser {

    private val variantPattern = Regex("[A-Za-z][A-Za-z0-9]*")

    private val flags: Map<String, (Options) -> Options> = mapOf(
        "--changed" to { it.copy(changed = true) },
        "--use-existing-coverage" to { it.copy(useExistingCoverage = true) },
    )

    private val valued: Map<String, (Options, String) -> Options> = mapOf(
        "-s" to { options, value -> options.copy(sourceRoots = options.sourceRoots + text("--source-root", value)) },
        "--source-root" to { options, value -> options.copy(sourceRoots = options.sourceRoots + text("--source-root", value)) },
        "--threshold" to { options, value -> options.copy(threshold = threshold(value)) },
        "--variant" to { options, value -> options.copy(variant = variant(value)) },
        "--coverage-command" to { options, value -> options.copy(coverageCommand = text("--coverage-command", value)) },
        "--kover-report" to { options, value -> options.copy(koverReport = text("--kover-report", value)) },
    )

    fun parse(args: List<String>): ParseResult {
        if (args.any { it == "-h" || it == "--help" }) return ParseResult.Help
        return try {
            ParseResult.Run(validated(parseOptions(Cursor(args))))
        } catch (ex: InvalidArguments) {
            ParseResult.Invalid(ex.message)
        }
    }

    private fun parseOptions(cursor: Cursor): Options {
        var options = Options()
        while (cursor.hasNext()) {
            options = apply(options, cursor.next(), cursor)
        }
        return options
    }

    private fun apply(options: Options, arg: String, cursor: Cursor): Options {
        flags[arg]?.let { return it(options) }
        valued[arg]?.let { return it(options, cursor.valueFor(arg)) }
        if (arg.startsWith("-")) throw InvalidArguments("Unknown option: $arg")
        return options.copy(filters = options.filters + arg)
    }

    private fun text(option: String, value: String): String {
        if (value.isBlank()) throw InvalidArguments("$option requires a non-blank value")
        return value
    }

    private fun threshold(value: String): Double {
        val number = value.toDoubleOrNull()
        if (number == null || !number.isFinite() || number < 0.0) {
            throw InvalidArguments("--threshold must be a non-negative number, got: $value")
        }
        return number
    }

    private fun variant(value: String): String {
        if (!variantPattern.matches(value)) {
            throw InvalidArguments("--variant must be a build variant name such as debug, got: $value")
        }
        return value
    }

    private fun validated(options: Options): Options {
        if (options.useExistingCoverage && options.coverageCommand != null) {
            throw InvalidArguments("--use-existing-coverage cannot be combined with --coverage-command")
        }
        return options
    }

    private class Cursor(private val args: List<String>) {
        private var index = 0

        fun hasNext(): Boolean = index < args.size

        fun next(): String = args[index++]

        fun valueFor(option: String): String {
            if (!hasNext()) throw InvalidArguments("$option requires a value")
            return next()
        }
    }

    private class InvalidArguments(override val message: String) : RuntimeException(message)
}
