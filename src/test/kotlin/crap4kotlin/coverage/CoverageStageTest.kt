package crap4kotlin.coverage

import crap4kotlin.ToolFailure
import crap4kotlin.cli.Options
import crap4kotlin.support.FakeCommandRunner
import crap4kotlin.support.KoverXml
import crap4kotlin.support.ProjectTree
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class CoverageStageTest {

    @TempDir
    lateinit var dir: Path

    private val xml = KoverXml.report("p/A.kt" to KoverXml.covered(1))

    private fun tree() = ProjectTree(dir).apply { settings(); file("gradlew") }

    private fun stage(options: Options, commands: FakeCommandRunner) = CoverageStage(dir, options, commands, ByteArrayOutputStream())

    private fun writingReports(vararg reports: Path, exit: Int = 0) = FakeCommandRunner(onStream = { _, _ ->
        reports.forEach { Files.createDirectories(it.parent); Files.writeString(it, xml) }
        exit
    })

    @Test
    fun `default command runs the kover task once through the wrapper`() {
        val tree = tree()
        val app = tree.module("app")
        val core = tree.module("core")
        val commands = writingReports(app.resolve("build/reports/kover/report.xml"), core.resolve("build/reports/kover/report.xml"))
        val indexes = stage(Options(), commands).load(listOf(app, core))
        assertEquals(listOf(listOf(dir.resolve("gradlew").toString(), "--quiet", "koverXmlReport")), commands.streamed)
        assertNotNull(indexes.getValue(app).forSource("p", "A.kt"))
        assertNotNull(indexes.getValue(core).forSource("p", "A.kt"))
    }

    @Test
    fun `variant selects the variant task and report`() {
        val app = tree().module("app")
        val commands = writingReports(app.resolve("build/reports/kover/reportDebug.xml"))
        stage(Options(variant = "debug"), commands).load(listOf(app))
        assertEquals("koverXmlReportDebug", commands.streamed.single().last())
    }

    @Test
    fun `wrapper is found above a module project root`() {
        val app = tree().module("app")
        val commands = writingReports(app.resolve("build/reports/kover/report.xml"))
        CoverageStage(app, Options(), commands, ByteArrayOutputStream()).load(listOf(app))
        assertEquals(dir.resolve("gradlew").toString(), commands.streamed.single().first())
    }

    @Test
    fun `stale reports are deleted before coverage runs`() {
        val app = tree().module("app")
        val report = ProjectTree(dir).file("app/build/reports/kover/report.xml", xml)
        val commands = FakeCommandRunner(onStream = { _, _ ->
            assertFalse(Files.exists(report))
            0
        })
        val failure = assertFailsWith<ToolFailure> { stage(Options(), commands).load(listOf(app)) }
        assertTrue(failure.message.startsWith("Kover XML report not found after running coverage: app/build/reports/kover/report.xml."))
        assertTrue("org.jetbrains.kotlinx.kover" in failure.message && "module app" in failure.message, failure.message)
    }

    @Test
    fun `custom coverage command runs through the shell`() {
        val app = tree().module("app")
        val commands = writingReports(app.resolve("build/reports/kover/report.xml"))
        stage(Options(coverageCommand = "make coverage"), commands).load(listOf(app))
        assertEquals(listOf(listOf("sh", "-c", "make coverage")), commands.streamed)
    }

    @Test
    fun `failing coverage command is a tool failure`() {
        val app = tree().module("app")
        val failure = assertFailsWith<ToolFailure> { stage(Options(), writingReports(exit = 1)).load(listOf(app)) }
        assertEquals("Coverage command failed (exit 1): ${dir.resolve("gradlew")} --quiet koverXmlReport", failure.message)
    }

    @Test
    fun `missing wrapper is a tool failure unless a command is given`() {
        val app = ProjectTree(dir).module("app")
        val failure = assertFailsWith<ToolFailure> { stage(Options(), FakeCommandRunner()).load(listOf(app)) }
        assertTrue(failure.message.startsWith("No Gradle wrapper (gradlew) found in $dir"), failure.message)
    }

    @Test
    fun `existing coverage is read without running anything`() {
        val app = tree().module("app")
        ProjectTree(dir).file("app/build/reports/kover/report.xml", xml)
        val commands = FakeCommandRunner()
        stage(Options(useExistingCoverage = true), commands).load(listOf(app))
        assertEquals(emptyList(), commands.streamed)
    }

    @Test
    fun `missing existing coverage explains how to fix it`() {
        val app = tree().module("app")
        val failure = assertFailsWith<ToolFailure> { stage(Options(useExistingCoverage = true), FakeCommandRunner()).load(listOf(app)) }
        assertEquals(
            "Kover XML report not found: app/build/reports/kover/report.xml. Generate coverage first, or drop --use-existing-coverage.",
            failure.message,
        )
    }

    @Test
    fun `one kover report serves every module`() {
        val tree = tree()
        val app = tree.module("app")
        val core = tree.module("core")
        val merged = dir.resolve("build/reports/kover/report.xml")
        val indexes = stage(Options(koverReport = "build/reports/kover/report.xml"), writingReports(merged)).load(listOf(app, core))
        assertSame(indexes.getValue(app), indexes.getValue(core))
    }

    @Test
    fun `missing explicit report is a tool failure`() {
        val app = tree().module("app")
        val failure = assertFailsWith<ToolFailure> { stage(Options(koverReport = "merged.xml"), writingReports()).load(listOf(app)) }
        assertEquals("Kover XML report not found after running coverage: merged.xml.", failure.message)
    }
}
