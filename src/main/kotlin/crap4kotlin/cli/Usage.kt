package crap4kotlin.cli

internal object Usage {
    val TEXT: String = """
        Usage: crap4kotlin [options] [path-filter ...]
           or: bb crap4kotlin [options] [path-filter ...]

        Runs Kover coverage through Gradle, computes the CRAP score of every Kotlin
        function, and prints a report sorted worst first. Run it from the Gradle
        project root, or from a module directory to analyze only that module.

        Options:
          -h, --help                    Print this help message and exit.
          -s, --source-root <path>      Directory to scan for .kt files. May be repeated.
                                        Default: src/<source set>/ of every Gradle module.
                                        Test source sets are always excluded.
              --changed                 Analyze only Kotlin files changed in the git
                                        working tree, including untracked files.
              --threshold <number>      Fail when any CRAP score exceeds this number.
                                        Default: 8.0.
              --variant <name>          Android build variant, for example debug. Runs
                                        koverXmlReport<Variant> and reads
                                        build/reports/kover/report<Variant>.xml.
              --coverage-command <cmd>  Shell command that produces the Kover XML reports,
                                        run instead of <gradlew> --quiet koverXmlReport.
              --kover-report <path>     Read this one Kover XML report for every module,
                                        for example a merged report of the root project.
              --use-existing-coverage   Do not delete or regenerate coverage reports.

        Arguments:
          path-filter    Optional file, directory, or path fragment. Only matching
                         Kotlin source files are analyzed.

        Exit codes:
          0  Analysis succeeded and no CRAP score exceeds the threshold.
          1  Invalid arguments, or no Kotlin source files to analyze.
          2  At least one CRAP score exceeds the threshold.
          3  Coverage, git, or another runtime step failed.
    """.trimIndent()
}
