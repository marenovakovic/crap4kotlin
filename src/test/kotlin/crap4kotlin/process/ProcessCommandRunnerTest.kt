package crap4kotlin.process

import crap4kotlin.ToolFailure
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class ProcessCommandRunnerTest {

    @TempDir
    lateinit var dir: Path

    private val runner = ProcessCommandRunner()

    @Test
    fun `stream merges stdout and stderr into the sink and returns the exit code`() {
        val sink = ByteArrayOutputStream()
        val exit = runner.stream(listOf("sh", "-c", "echo out; echo err >&2; exit 4"), dir, sink)
        assertEquals(4, exit)
        assertEquals(setOf("out", "err"), sink.toString().lines().filter { it.isNotEmpty() }.toSet())
    }

    @Test
    fun `stream runs in the given directory`() {
        val sink = ByteArrayOutputStream()
        runner.stream(listOf("pwd"), dir, sink)
        assertEquals(dir.toRealPath().toString(), sink.toString().trim())
    }

    @Test
    fun `capture keeps streams apart`() {
        val result = runner.capture(listOf("sh", "-c", "printf out; printf err >&2; exit 3"), dir)
        assertEquals(CommandResult(3, "out", "err"), result)
    }

    @Test
    fun `capture copes with large output on both streams`() {
        val result = runner.capture(listOf("sh", "-c", "yes o | head -c 200000; yes e | head -c 200000 >&2"), dir)
        assertEquals(200000, result.stdout.length)
        assertEquals(200000, result.stderr.length)
    }

    @Test
    fun `missing executables are tool failures`() {
        val failure = assertFailsWith<ToolFailure> { runner.capture(listOf("crap4kotlin-no-such-binary"), dir) }
        assertTrue(failure.message.startsWith("Cannot run crap4kotlin-no-such-binary"), failure.message)
    }
}
