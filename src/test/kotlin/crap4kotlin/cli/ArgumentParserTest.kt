package crap4kotlin.cli

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ArgumentParserTest {

    private fun options(vararg args: String): Options = assertIs<ParseResult.Run>(ArgumentParser.parse(args.toList())).options

    private fun invalid(vararg args: String): String = assertIs<ParseResult.Invalid>(ArgumentParser.parse(args.toList())).message

    @Test
    fun `no arguments analyze everything with defaults`() {
        assertEquals(Options(), options())
        assertEquals(8.0, Options().threshold)
    }

    @Test
    fun `help flags win wherever they appear`() {
        assertEquals(ParseResult.Help, ArgumentParser.parse(listOf("--help")))
        assertEquals(ParseResult.Help, ArgumentParser.parse(listOf("-h")))
        assertEquals(ParseResult.Help, ArgumentParser.parse(listOf("--changed", "--bogus", "-h")))
    }

    @Test
    fun `source roots repeat in order with short and long forms`() {
        assertEquals(listOf("app/src", "lib"), options("-s", "app/src", "--source-root", "lib").sourceRoots)
    }

    @Test
    fun `positional arguments become path filters`() {
        assertEquals(listOf("app", "core/data"), options("app", "--changed", "core/data").filters)
    }

    @Test
    fun `every option is parsed`() {
        val parsed = options(
            "--changed",
            "--threshold", "12.5",
            "--variant", "freeDebug",
            "--kover-report", "build/reports/kover/report.xml",
            "--use-existing-coverage",
        )
        assertEquals(true, parsed.changed)
        assertEquals(12.5, parsed.threshold)
        assertEquals("freeDebug", parsed.variant)
        assertEquals("build/reports/kover/report.xml", parsed.koverReport)
        assertEquals(true, parsed.useExistingCoverage)
    }

    @Test
    fun `coverage command is kept verbatim`() {
        assertEquals("./gradlew :app:koverXmlReport", options("--coverage-command", "./gradlew :app:koverXmlReport").coverageCommand)
    }

    @Test
    fun `zero threshold is allowed`() {
        assertEquals(0.0, options("--threshold", "0").threshold)
    }

    @Test
    fun `unknown options are rejected`() {
        assertEquals("Unknown option: --bogus", invalid("--bogus"))
        assertEquals("Unknown option: -x", invalid("app", "-x"))
        assertEquals("Unknown option: --threshold=9", invalid("--threshold=9"))
    }

    @Test
    fun `options that take values reject a missing value`() {
        for (option in listOf("-s", "--source-root", "--threshold", "--variant", "--coverage-command", "--kover-report")) {
            assertEquals("$option requires a value", invalid(option))
        }
    }

    @Test
    fun `text values must not be blank`() {
        assertEquals("--source-root requires a non-blank value", invalid("--source-root", " "))
        assertEquals("--coverage-command requires a non-blank value", invalid("--coverage-command", ""))
    }

    @Test
    fun `threshold must be a finite non-negative number`() {
        for (value in listOf("abc", "-1", "NaN", "Infinity", "")) {
            assertEquals("--threshold must be a non-negative number, got: $value", invalid("--threshold", value))
        }
    }

    @Test
    fun `variant must be an identifier`() {
        assertEquals("--variant must be a build variant name such as debug, got: free-debug", invalid("--variant", "free-debug"))
        assertEquals("--variant must be a build variant name such as debug, got: 1debug", invalid("--variant", "1debug"))
    }

    @Test
    fun `existing coverage cannot be combined with a coverage command`() {
        assertEquals(
            "--use-existing-coverage cannot be combined with --coverage-command",
            invalid("--use-existing-coverage", "--coverage-command", "true"),
        )
    }
}
