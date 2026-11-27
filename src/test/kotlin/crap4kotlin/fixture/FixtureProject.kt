package crap4kotlin.fixture

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.TimeUnit
import kotlin.io.path.deleteRecursively
import kotlin.io.path.ExperimentalPathApi
import kotlin.test.assertTrue

internal class FixtureProject private constructor(val dir: Path) {

    class Run(val exit: Int, val out: String, val err: String) {
        val rows: List<String> get() = out.lines().drop(4).filter { it.isNotBlank() }

        fun row(function: String): String = rows.single { it.startsWith("$function ") }

        fun coverage(function: String): Double =
            checkNotNull(Regex("""(\d+\.\d)%""").find(row(function))) { row(function) }.groupValues[1].toDouble()

        override fun toString(): String = "exit=$exit\n--- stdout\n$out\n--- stderr\n$err"
    }

    fun run(vararg args: String, from: String = ""): Run {
        val workDir = dir.resolve(from)
        val stdout = Files.createTempFile("crap4kotlin-out", ".txt")
        val stderr = Files.createTempFile("crap4kotlin-err", ".txt")
        val process = ProcessBuilder(listOf(launcher.toString()) + args)
            .directory(workDir.toFile())
            .redirectOutput(stdout.toFile())
            .redirectError(stderr.toFile())
            .start()
        assertTrue(process.waitFor(15, TimeUnit.MINUTES), "crap4kotlin timed out in $workDir")
        return Run(process.exitValue(), Files.readString(stdout), Files.readString(stderr)).also {
            Files.delete(stdout)
            Files.delete(stderr)
        }
    }

    fun git(vararg args: String) {
        val command = listOf(
            "git", "-c", "user.email=fixture@example.com", "-c", "user.name=fixture",
            "-c", "commit.gpgsign=false", "-c", "core.hooksPath=/dev/null",
        ) + args
        val process = ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true).start()
        val output = process.inputStream.readAllBytes().decodeToString()
        assertTrue(process.waitFor() == 0, "git ${args.joinToString(" ")} failed: $output")
    }

    fun write(relative: String, content: String) {
        val path = dir.resolve(relative)
        Files.createDirectories(path.parent)
        Files.writeString(path, content)
    }

    companion object {
        private val repo: Path = Path.of(System.getProperty("crap4kotlin.repo", ".")).toAbsolutePath().normalize()
        private val launcher: Path = Path.of(checkNotNull(System.getProperty("crap4kotlin.launcher")) {
            "Run fixture tests through ./gradlew fixtureTest"
        })
        private val workRoot: Path = System.getProperty("crap4kotlin.fixtures").orEmpty()
            .ifBlank { repo.resolve("build/fixture-work").toString() }
            .let { Path.of(it).toAbsolutePath() }

        @OptIn(ExperimentalPathApi::class)
        fun copy(name: String): FixtureProject {
            val target = workRoot.resolve(name)
            if (Files.exists(target)) target.deleteRecursively()
            copyTree(repo.resolve("fixtures").resolve(name), target)
            copyTree(repo.resolve("gradle/wrapper"), target.resolve("gradle/wrapper"))
            Files.copy(repo.resolve("gradlew"), target.resolve("gradlew"), StandardCopyOption.COPY_ATTRIBUTES)
            return FixtureProject(target.toRealPath())
        }

        private fun copyTree(source: Path, target: Path) {
            Files.walk(source).use { paths ->
                paths.forEach { path ->
                    val destination = target.resolve(source.relativize(path).toString())
                    if (Files.isDirectory(path)) {
                        Files.createDirectories(destination)
                    } else {
                        Files.copy(path, destination, StandardCopyOption.COPY_ATTRIBUTES)
                    }
                }
            }
        }
    }
}
