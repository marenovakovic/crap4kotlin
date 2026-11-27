package crap4kotlin.source

import crap4kotlin.ExitCode
import crap4kotlin.ToolFailure
import crap4kotlin.cli.Options
import crap4kotlin.process.CommandResult
import crap4kotlin.support.FakeCommandRunner
import crap4kotlin.support.ProjectTree
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.io.TempDir

class SourceSelectionTest {

    @TempDir
    lateinit var tempDir: Path

    private val root: Path get() = tempDir.toRealPath()

    private fun project(): ProjectTree = ProjectTree(root).apply {
        settings()
        module("app")
        module("core")
        file("app/src/main/kotlin/A.kt")
        file("core/src/main/kotlin/C.kt")
        file("tools/T.kt")
    }

    private fun gitReporting(vararg changed: String) = FakeCommandRunner(onCapture = { command, _ ->
        if ("rev-parse" in command) {
            CommandResult(0, root.toString(), "")
        } else {
            CommandResult(0, changed.joinToString("") { " M $it\u0000" }, "")
        }
    })

    private fun select(options: Options, commands: FakeCommandRunner = FakeCommandRunner()): List<String> {
        val tree = ProjectTree(root)
        return SourceSelection(root, ChangedFiles(commands)).select(options).map(tree::relative)
    }

    @Test
    fun `default selection covers every module`() {
        project()
        assertEquals(listOf("app/src/main/kotlin/A.kt", "core/src/main/kotlin/C.kt"), select(Options()))
    }

    @Test
    fun `filters narrow the selection`() {
        project()
        assertEquals(listOf("core/src/main/kotlin/C.kt"), select(Options(filters = listOf("core"))))
    }

    @Test
    fun `source roots replace module discovery`() {
        project()
        assertEquals(listOf("tools/T.kt"), select(Options(sourceRoots = listOf("tools"))))
    }

    @Test
    fun `missing source root is a usage failure`() {
        project()
        val failure = assertFailsWith<ToolFailure> { select(Options(sourceRoots = listOf("nope"))) }
        assertEquals(ExitCode.USAGE, failure.exitCode)
        assertEquals("Source root is not a directory: nope", failure.message)
    }

    @Test
    fun `changed selection intersects git changes with production sources`() {
        project()
        val commands = gitReporting("core/src/main/kotlin/C.kt", "core/src/test/kotlin/CTest.kt", "README.md")
        assertEquals(listOf("core/src/main/kotlin/C.kt"), select(Options(changed = true), commands))
    }

    @Test
    fun `changed selection combines with filters`() {
        project()
        val commands = gitReporting("core/src/main/kotlin/C.kt", "app/src/main/kotlin/A.kt")
        assertEquals(listOf("app/src/main/kotlin/A.kt"), select(Options(changed = true, filters = listOf("app")), commands))
    }

    @Test
    fun `git is not consulted without changed`() {
        project()
        val commands = FakeCommandRunner()
        select(Options(), commands)
        assertEquals(emptyList(), commands.captured)
    }
}
