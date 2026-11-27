package crap4kotlin

import crap4kotlin.process.CommandResult
import crap4kotlin.support.FakeCommandRunner
import crap4kotlin.support.KoverXml
import crap4kotlin.support.ProjectTree
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class Crap4KotlinTest {

    @TempDir
    lateinit var tempDir: Path

    private val root: Path get() = tempDir.toRealPath()

    private class Run(val exit: Int, val out: String, val err: String)

    private fun run(vararg args: String, commands: FakeCommandRunner = FakeCommandRunner(), projectRoot: Path = root): Run {
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        val exit = Crap4Kotlin(projectRoot, PrintStream(out, true), PrintStream(err, true), commands).run(args.toList())
        return Run(exit, out.toString(), err.toString())
    }

    private fun gradleWriting(reports: Map<String, String>, exit: Int = 0) = FakeCommandRunner(onStream = { _, _ ->
        reports.forEach { (relative, xml) ->
            val path = root.resolve(relative)
            Files.createDirectories(path.parent)
            Files.writeString(path, xml)
        }
        exit
    })

    private fun androidLikeProject(): ProjectTree = ProjectTree(root).apply {
        settings()
        module("")
        file("gradlew")
        module("app")
        module("core")
        file(
            "app/src/main/kotlin/com/x/app/Screen.kt",
            """
            package com.x.app

            class Screen {
                fun render(items: List<Int>): List<String> =
                    items.map { if (it > 0) "+" else "-" }

                fun reduce(state: Int, event: String): Int {
                    if (event == "inc" && state < 10) return state + 1
                    if (event == "dec" && state > 0) return state - 1
                    return state
                }
            }
            """.trimIndent(),
        )
        file("app/src/test/kotlin/com/x/app/ScreenTest.kt", "package com.x.app\nclass ScreenTest { fun t() { if (true) {} } }")
        file("app/src/androidTest/kotlin/com/x/app/UiTest.kt", "package com.x.app\nclass UiTest { fun t() { if (true) {} } }")
        file(
            "core/src/main/kotlin/com/x/core/Format.kt",
            """
            package com.x.core

            class Format {
                class Padding {
                    fun pad(s: String): String = if (s.length > 3) s else " ${'$'}s"
                }
                companion object {
                    fun of(): Format = Format()
                }
            }
            """.trimIndent(),
        )
    }

    private val appReport = KoverXml.report("com/x/app/Screen.kt" to KoverXml.covered(3, 4, 5) + KoverXml.missed(8, 9, 10))
    private val coreReport = KoverXml.report("com/x/core/Format.kt" to KoverXml.covered(3, 5, 8))

    private val bothReports = mapOf(
        "app/build/reports/kover/report.xml" to appReport,
        "core/build/reports/kover/report.xml" to coreReport,
    )

    @Test
    fun `help prints usage to stdout and succeeds`() {
        val result = run("--help")
        assertEquals(0, result.exit)
        assertTrue(result.out.startsWith("Usage: crap4kotlin"))
        assertEquals("", result.err)
    }

    @Test
    fun `unknown flag fails with the error and usage on stderr`() {
        val result = run("--bogus")
        assertEquals(1, result.exit)
        assertEquals("", result.out)
        assertTrue(result.err.startsWith("Error: Unknown option: --bogus\n\nUsage: crap4kotlin"), result.err)
    }

    @Test
    fun `multi module project is analyzed from the root in one coverage run`() {
        androidLikeProject()
        val commands = gradleWriting(bothReports)
        val result = run(commands = commands)
        assertEquals(listOf(listOf(root.resolve("gradlew").toString(), "--quiet", "koverXmlReport")), commands.streamed)
        assertEquals(2, result.exit, result.err)
        val rows = result.out.lines().drop(4).filter { it.isNotBlank() }
        assertEquals(4, rows.size, result.out)
        assertTrue(rows[0].matches(Regex("reduce +com\\.x\\.app\\.Screen +5 +0\\.0% +30\\.0 +.*")) && rows[0].endsWith("app/src/main/kotlin/com/x/app/Screen.kt:7"), rows[0])
        assertTrue(rows.any { it.startsWith("pad") && "com.x.core.Format\$Padding" in it && "100.0%" in it }, result.out)
        assertTrue(rows.any { it.startsWith("of") && "com.x.core.Format\$Companion" in it }, result.out)
        assertFalse("ScreenTest" in result.out || "UiTest" in result.out, result.out)
        assertTrue(result.err.contains("CRAP threshold exceeded: 1 function(s) above 8.0. Worst: 30.0 for com.x.app.Screen.reduce"), result.err)
    }

    @Test
    fun `lambda lines are credited to the enclosing function`() {
        androidLikeProject()
        val result = run("--threshold", "100", commands = gradleWriting(bothReports))
        assertEquals(0, result.exit, result.err)
        assertTrue(result.out.lines().any { it.startsWith("render") && "100.0%" in it }, result.out)
    }

    @Test
    fun `metrics snapshot is written for every analysis`() {
        androidLikeProject()
        run(commands = gradleWriting(bothReports))
        val snapshot = Files.readString(root.resolve(".metrics/crap.edn"))
        assertTrue(snapshot.startsWith("{:entries [{:name \"reduce\" :namespace \"com.x.app.Screen\""), snapshot)
    }

    @Test
    fun `function missing from coverage still fails when its worst case exceeds the threshold`() {
        androidLikeProject()
        val result = run(commands = gradleWriting(mapOf("app/build/reports/kover/report.xml" to KoverXml.report(), "core/build/reports/kover/report.xml" to coreReport)))
        assertEquals(2, result.exit)
        assertTrue(result.out.lines().any { it.startsWith("reduce") && "N/A" in it && "30.0" in it }, result.out)
        assertTrue("Warning: app/src/main/kotlin/com/x/app/Screen.kt is not in its Kover XML report." in result.err, result.err)
        assertTrue("Warning: 2 function(s) have no coverage data" in result.err, result.err)
    }

    @Test
    fun `trivial functions without coverage pass`() {
        androidLikeProject()
        val result = run("core", commands = gradleWriting(mapOf("core/build/reports/kover/report.xml" to KoverXml.report())))
        assertEquals(0, result.exit, result.err)
    }

    @Test
    fun `module without a kover report fails`() {
        androidLikeProject()
        val result = run(commands = gradleWriting(mapOf("app/build/reports/kover/report.xml" to appReport)))
        assertEquals(3, result.exit)
        assertTrue(result.err.startsWith("Error: Kover XML report not found after running coverage: core/build/reports/kover/report.xml."), result.err)
        assertEquals("", result.out)
    }

    @Test
    fun `coverage command failure fails without a report`() {
        androidLikeProject()
        val result = run(commands = gradleWriting(emptyMap(), exit = 1))
        assertEquals(3, result.exit)
        assertTrue(result.err.startsWith("Error: Coverage command failed (exit 1)"), result.err)
        assertFalse(Files.exists(root.resolve(".metrics/crap.edn")))
    }

    @Test
    fun `filters and an inclusive threshold narrow the run`() {
        androidLikeProject()
        val result = run("core", "--threshold", "2", commands = gradleWriting(bothReports))
        assertEquals(0, result.exit, result.err)
        assertFalse("Screen" in result.out)
    }

    @Test
    fun `variant reads variant reports`() {
        androidLikeProject()
        val commands = gradleWriting(mapOf("core/build/reports/kover/reportDebug.xml" to coreReport))
        val result = run("--variant", "debug", "core", commands = commands)
        assertEquals(0, result.exit, result.err)
        assertEquals("koverXmlReportDebug", commands.streamed.single().last())
    }

    @Test
    fun `running inside a module analyzes only that module`() {
        androidLikeProject()
        val commands = gradleWriting(mapOf("core/build/reports/kover/report.xml" to coreReport))
        val result = run(commands = commands, projectRoot = root.resolve("core"))
        assertEquals(0, result.exit, result.err)
        assertTrue(result.out.lines().any { it.startsWith("pad") && it.endsWith("src/main/kotlin/com/x/core/Format.kt:5") }, result.out)
    }

    @Test
    fun `no kotlin sources is a usage failure`() {
        ProjectTree(root).module("")
        val result = run()
        assertEquals(1, result.exit)
        assertTrue(result.err.startsWith("Error: No Kotlin source files found to analyze"), result.err)
    }

    @Test
    fun `filter that matches nothing is a usage failure`() {
        androidLikeProject()
        assertEquals(1, run("nothing-matches-this").exit)
    }

    @Test
    fun `missing source root is a usage failure`() {
        androidLikeProject()
        val result = run("-s", "missing/dir")
        assertEquals(1, result.exit)
        assertEquals("Error: Source root is not a directory: missing/dir\n", result.err)
    }

    @Test
    fun `changed mode with nothing changed succeeds without running coverage`() {
        androidLikeProject()
        val commands = FakeCommandRunner(onCapture = { command, _ ->
            CommandResult(0, if ("rev-parse" in command) root.toString() else "", "")
        })
        val result = run("--changed", commands = commands)
        assertEquals(0, result.exit)
        assertEquals("No changed Kotlin source files to analyze.\n", result.out)
        assertEquals(emptyList(), commands.streamed)
    }

    @Test
    fun `changed mode outside git fails`() {
        androidLikeProject()
        val commands = FakeCommandRunner(onCapture = { _, _ -> CommandResult(128, "", "fatal: not a git repository") })
        val result = run("--changed", commands = commands)
        assertEquals(3, result.exit)
        assertEquals("Error: git rev-parse failed (exit 128): fatal: not a git repository\n", result.err)
    }

    @Test
    fun `existing coverage is used as is`() {
        val tree = androidLikeProject()
        bothReports.forEach { (path, xml) -> tree.file(path, xml) }
        val commands = FakeCommandRunner()
        val result = run("--use-existing-coverage", "--threshold", "50", commands = commands)
        assertEquals(0, result.exit, result.err)
        assertEquals(emptyList(), commands.streamed)
    }

    @Test
    fun `malformed coverage is a runtime failure`() {
        androidLikeProject()
        val result = run(commands = gradleWriting(mapOf("app/build/reports/kover/report.xml" to "<report", "core/build/reports/kover/report.xml" to coreReport)))
        assertEquals(3, result.exit)
        assertTrue(result.err.startsWith("Error: Malformed Kover XML report"), result.err)
    }
}
