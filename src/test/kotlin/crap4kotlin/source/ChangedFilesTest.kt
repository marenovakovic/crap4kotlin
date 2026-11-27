package crap4kotlin.source

import crap4kotlin.ToolFailure
import crap4kotlin.process.CommandResult
import crap4kotlin.process.ProcessCommandRunner
import crap4kotlin.support.FakeCommandRunner
import crap4kotlin.support.ProjectTree
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class ChangedFilesTest {

    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `status parsing keeps modified, added, untracked and rename targets`() {
        val status = listOf(
            " M app/src/main/kotlin/A.kt",
            "A  app/src/main/kotlin/B.kt",
            "?? app/src/main/kotlin/new/dir/C.kt",
            "R  app/src/main/kotlin/Renamed.kt",
            "app/src/main/kotlin/Old.kt",
            "MM with space/D.kt",
        ).joinToString("\u0000", postfix = "\u0000")
        assertEquals(
            listOf(
                "app/src/main/kotlin/A.kt",
                "app/src/main/kotlin/B.kt",
                "app/src/main/kotlin/new/dir/C.kt",
                "app/src/main/kotlin/Renamed.kt",
                "with space/D.kt",
            ),
            ChangedFiles.parseStatus(status),
        )
    }

    @Test
    fun `status parsing drops deletions`() {
        val status = " D gone/A.kt\u0000D  gone/B.kt\u0000 M kept/C.kt\u0000"
        assertEquals(listOf("kept/C.kt"), ChangedFiles.parseStatus(status))
    }

    @Test
    fun `status parsing tolerates empty output`() {
        assertEquals(emptyList(), ChangedFiles.parseStatus(""))
    }

    @Test
    fun `paths resolve against the repository top level with untracked files expanded`() {
        val commands = FakeCommandRunner(onCapture = { command, _ ->
            when (command[3]) {
                "rev-parse" -> CommandResult(0, "/repo\n", "")
                else -> CommandResult(0, " M module/A.kt\u0000", "")
            }
        })
        val changed = ChangedFiles(commands).list(Path.of("/repo/module"))
        assertEquals(setOf(Path.of("/repo/module/A.kt")), changed)
        assertEquals(listOf("git", "-C", "/repo/module", "status", "--porcelain=v1", "-z", "--untracked-files=all"), commands.captured[1])
    }

    @Test
    fun `git failure becomes a tool failure`() {
        val commands = FakeCommandRunner(onCapture = { _, _ -> CommandResult(128, "", "fatal: not a git repository\n") })
        val failure = assertFailsWith<ToolFailure> { ChangedFiles(commands).list(tempDir) }
        assertEquals("git rev-parse failed (exit 128): fatal: not a git repository", failure.message)
    }

    @Test
    fun `real git reports new files inside new directories`() {
        val root = tempDir.toRealPath()
        val runner = ProcessCommandRunner()
        val tree = ProjectTree(root)
        tree.file("tracked/A.kt", "class A")
        git(runner, root, "init", "-q")
        git(runner, root, "add", ".")
        git(
            runner, root,
            "-c", "user.email=t@example.com", "-c", "user.name=t", "-c", "commit.gpgsign=false", "-c", "core.hooksPath=/dev/null",
            "commit", "-q", "-m", "init",
        )
        tree.file("tracked/A.kt", "class A2")
        val fresh = tree.file("brand/new/deep/B.kt", "class B")
        val changed = ChangedFiles(runner).list(root)
        assertTrue(fresh in changed, changed.toString())
        assertTrue(root.resolve("tracked/A.kt") in changed, changed.toString())
    }

    private fun git(runner: ProcessCommandRunner, root: Path, vararg args: String) {
        val result = runner.capture(listOf("git", "-C", root.toString()) + args, root)
        assertEquals(0, result.exitCode, result.stderr)
    }
}
