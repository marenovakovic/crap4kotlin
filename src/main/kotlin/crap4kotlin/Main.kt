package crap4kotlin

import crap4kotlin.process.ProcessCommandRunner
import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val code = try {
        val projectRoot = Path.of("").toAbsolutePath().toRealPath()
        Crap4Kotlin(projectRoot, System.out, System.err, ProcessCommandRunner()).run(args.toList())
    } catch (ex: Exception) {
        System.err.println("Error: unexpected failure")
        ex.printStackTrace()
        ExitCode.FAILURE.code
    }
    System.out.flush()
    System.err.flush()
    exitProcess(code)
}
