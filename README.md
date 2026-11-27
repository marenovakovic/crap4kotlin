# crap4kotlin

`crap4kotlin` computes the CRAP (Change Risk Anti-Patterns) score of every Kotlin function in a Gradle project, including multi-module Android projects.
It combines cyclomatic complexity from the Kotlin PSI with line coverage from Kover, and prints a report sorted worst first.
It follows the behavior of [crap4clj](https://github.com/unclebob/crap4clj).

## Formula

```text
CRAP = CC^2 * (1 - coverage)^3 + CC
```

| Score | Risk |
|-------|------|
| 1-5   | Low |
| 5-30  | Moderate, refactor or add tests |
| 30+   | High, complex and under-tested |

### What counts toward CC

CC starts at 1 and adds one for each decision point:

- `if` and every `else if`
- each condition of a `when` entry (`1, 2 ->` counts twice), and each `when` guard; `else ->` is free
- `for`, `while`, `do-while`
- each `catch`
- `&&`, `||`, and the elvis operator `?:`

Safe calls (`?.`) are not decision points.
Lambdas, local functions, and anonymous objects belong to the function that contains them, so their decisions count toward that function.

### What is reported

- Top-level functions, under their JVM file facade, for example `com.example.PricingKt`, or the name given by `@file:JvmName`.
- Member functions, under the JVM binary name of their class, for example `com.example.Outer$Inner` or `com.example.Outer$Companion`.
- Property accessors with a body, named `<get-name>` and `<set-name>`.

Functions without a body, constructors, `init` blocks, and property initializers are not reported.

### How coverage is mapped

Kover XML reports contain per-line instruction counters for every source file.
A function's coverage is the share of covered instructions on the lines from its `fun` keyword to its closing brace.
Lambda bodies compile to separate JVM methods, but their lines sit inside the enclosing function, so their coverage is credited to it.
This matters for Jetpack Compose, where most code lives in lambdas.

Each module is matched to its own Kover report, so two modules may contain files with the same package and name.

When a function has no coverage data, its `Cov%` column shows `N/A`, its CRAP score assumes 0% coverage, and a warning goes to stderr.
An unknown function can therefore still fail the threshold.

## Requirements

- JDK 17 or newer.
- The analyzed project has a Gradle wrapper (`gradlew`) in its root or a parent directory, unless you pass `--coverage-command`.
- Every analyzed module applies the [Kover Gradle plugin](https://github.com/Kotlin/kotlinx-kover) (`org.jetbrains.kotlinx.kover`).

A module that has Kotlin sources but produces no Kover report makes the run fail.
Narrow the run with path filters or `--source-root` to skip such modules.

## Running

### Babashka

The repository has a `bb.edn` with a `crap4kotlin` task, which is how SwarmForge runs it:

```bash
bb --config /path/to/crap4kotlin/bb.edn crap4kotlin [options] [path-filter ...]
```

Run it from the root of the project you want to analyze.

### Without Babashka

```bash
/path/to/crap4kotlin/scripts/crap4kotlin [options] [path-filter ...]
```

The script builds the tool with `./gradlew installDist` on first use and whenever its sources change, then runs `build/install/crap4kotlin/bin/crap4kotlin`.
Build output goes to stderr, so stdout holds only the report.

## CLI

```text
Usage: crap4kotlin [options] [path-filter ...]

  -h, --help                    Print the help message and exit.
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

  path-filter    Optional file, directory, or path fragment.
                 Only matching Kotlin source files are analyzed.
```

A path filter that names an existing file or directory matches files under it.
Any other filter matches files whose path, relative to the project root, contains it.
Unknown options are errors.

Examples:

```bash
crap4kotlin
crap4kotlin --changed
crap4kotlin feature/login core
crap4kotlin --threshold 15 --variant debug
crap4kotlin -s scripts --use-existing-coverage
crap4kotlin --coverage-command "./gradlew --offline --quiet koverXmlReport"
```

## Exit codes

| Code | Meaning |
|------|---------|
| `0` | Analysis succeeded and no CRAP score exceeds the threshold. Also returned by `--changed` when no Kotlin source file changed. |
| `1` | Invalid arguments, a missing source root, or no Kotlin source files to analyze. |
| `2` | At least one CRAP score exceeds the threshold. |
| `3` | Coverage failed (the command exited non-zero, or a report is missing or malformed), git failed, or another runtime step failed. |

Errors go to stderr as a single `Error:` line.
Usage errors are followed by the help text.

## What a run does

1. Select Kotlin files.
   By default this is every `.kt` file under `<module>/src/<source set>/` for every directory below the project root that has a `build.gradle.kts` or `build.gradle`.
   Test source sets (`test`, `test*`, `androidTest*`, `testFixtures`, and any name ending in `Test` or `Tests`) are skipped, as are `build/` output directories, hidden directories, `buildSrc`, and nested builds that have their own settings file.
2. Delete the Kover XML report of each selected module, so a stale report is never read.
3. Run `<gradlew> --quiet koverXmlReport` once, from the project root, which runs the task in every project that has it.
   Its output goes to stderr.
4. Read each module's `build/reports/kover/report.xml`.
5. Print the report to stdout, write `.metrics/crap.edn`, and exit with the codes above.

Running from a module directory analyzes only that module, and Gradle runs only that module's tasks.

## Output

```text
CRAP Report
===========
Function         Class                                 CC    Cov%  CRAP  Location
------------------------------------------------------------------------------------------------------------------------------
untestedReducer  com.fixture.app.Screen                 9    0.0%  90.0  app/src/main/kotlin/com/fixture/app/Screen.kt:22
parse            com.fixture.core.Formatter$Companion   4   92.3%   4.0  core/src/main/kotlin/com/fixture/core/Formatter.kt:28
Rows             com.fixture.app.Screen                 2   95.1%   2.0  app/src/main/kotlin/com/fixture/app/Screen.kt:8
pad              com.fixture.core.Formatter$Padding     2  100.0%   2.0  core/src/main/kotlin/com/fixture/core/Formatter.kt:19
```

When the threshold is exceeded, stderr names the worst function:

```text
CRAP threshold exceeded: 1 function(s) above 8.0. Worst: 90.0 for com.fixture.app.Screen.untestedReducer at app/src/main/kotlin/com/fixture/app/Screen.kt:22
```

### Metrics snapshot

Every completed analysis rewrites `.metrics/crap.edn` in the project root with the entries of that run, one per line:

```clojure
{:entries [{:name "untestedReducer" :namespace "com.fixture.app.Screen" :file "app/src/main/kotlin/com/fixture/app/Screen.kt" :line 22 :complexity 9 :coverage 0.0 :crap 90.0}
           {:name "pad" :namespace "com.fixture.core.Formatter$Padding" :file "core/src/main/kotlin/com/fixture/core/Formatter.kt" :line 19 :complexity 2 :coverage 100.0 :crap 2.0}]}
```

`:coverage` is `nil` when coverage is unknown.
The keys `:name`, `:namespace`, `:complexity`, `:coverage`, and `:crap` match crap4clj.

## Android projects

Apply Kover to the application module and to every library module you want analyzed:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlinx.kover")
}
```

Then run `crap4kotlin` from the root of the build.

Kover registers a total task, `koverXmlReport`, and one task per build variant, such as `koverXmlReportDebug`.
The total report is written to `build/reports/kover/report.xml`, and a variant report to `build/reports/kover/report<Variant>.xml`.
With AGP 9 the total task runs only the debug unit tests by default, because AGP 9 disables unit tests for the release build type.

To run one variant only, which is faster:

```bash
crap4kotlin --variant debug
```

Use `--variant freeDebug` for a flavored variant.
Instrumented tests (`androidTest`) do not contribute to these reports, and their sources are never analyzed.

To count tests in one module that exercise code in another, set up a merged Kover report in the root project with `dependencies { kover(project(":app")) }` and read it for every module:

```bash
crap4kotlin --kover-report build/reports/kover/report.xml
```

A merged report keys coverage by package and file name, so modules must not share a file with the same package and name.

Jetpack Compose functions compile with generated skipping branches that unit tests rarely execute, so a fully exercised composable usually shows slightly below 100%.

### Offline builds

`crap4kotlin` needs no network access itself.
The Gradle build it runs needs its plugins and dependencies, including the Android Gradle Plugin, in the Gradle cache.
Once the project has built online, pass `--coverage-command "./gradlew --offline --quiet koverXmlReport"` to keep Gradle offline.

## Development

```bash
./gradlew test
./gradlew fixtureTest
```

`test` runs the unit tests and the in-process end-to-end tests.
`fixtureTest` installs the tool and runs it against the real Gradle projects in `fixtures/`: a single-module JVM project, a multi-module JVM project, and an Android project with an application module, a library module, nested and companion classes, and Compose lambdas.
The Android fixture is skipped when `ANDROID_HOME` does not point at an Android SDK.
The first `fixtureTest` run needs network access to download Gradle plugins and dependencies.
Pass `-PfixturesDir=<dir>` to choose where the fixture copies are built.

The build applies Kover to itself, so `./gradlew koverXmlReport` measures the tool, and the fixture tests are excluded from that measurement.
