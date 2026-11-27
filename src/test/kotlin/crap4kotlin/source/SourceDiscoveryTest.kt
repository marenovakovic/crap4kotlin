package crap4kotlin.source

import crap4kotlin.support.ProjectTree
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.io.TempDir

class SourceDiscoveryTest {

    @TempDir
    lateinit var dir: Path

    private fun androidLikeProject(): ProjectTree = ProjectTree(dir).apply {
        settings()
        module("")
        module("app")
        module("core/data")
        file("app/src/main/kotlin/com/x/App.kt")
        file("app/src/main/java/com/x/Legacy.kt")
        file("app/src/main/java/com/x/Legacy.java")
        file("app/src/debug/kotlin/com/x/DebugOnly.kt")
        file("app/src/main/kotlin/com/x/build/InPackageNamedBuild.kt")
        file("app/src/test/kotlin/com/x/AppTest.kt")
        file("app/src/androidTest/kotlin/com/x/AppUiTest.kt")
        file("app/src/testDebug/kotlin/com/x/DebugTest.kt")
        file("app/build/generated/ksp/debug/kotlin/Generated.kt")
        file("core/data/src/main/kotlin/com/x/data/Repo.kt")
        file("core/data/src/testFixtures/kotlin/com/x/data/FakeRepo.kt")
        file("buildSrc/src/main/kotlin/Conventions.kt")
        file("build-logic/settings.gradle.kts")
        file("build-logic/convention/src/main/kotlin/Plugin.kt")
        file(".gradle/cache/Cached.kt")
        file("scripts/Tool.kt")
        file("app/Stray.kt")
    }

    @Test
    fun `module sources include only production source sets of every module`() {
        val tree = androidLikeProject()
        val found = SourceDiscovery.moduleSources(dir).map(tree::relative)
        assertEquals(
            listOf(
                "app/src/debug/kotlin/com/x/DebugOnly.kt",
                "app/src/main/java/com/x/Legacy.kt",
                "app/src/main/kotlin/com/x/App.kt",
                "app/src/main/kotlin/com/x/build/InPackageNamedBuild.kt",
                "core/data/src/main/kotlin/com/x/data/Repo.kt",
            ),
            found,
        )
    }

    @Test
    fun `explicit roots keep files outside source sets but still drop tests`() {
        val tree = androidLikeProject()
        val found = SourceDiscovery.sourcesUnder(listOf(dir.resolve("app"), dir.resolve("scripts")), dir).map(tree::relative)
        assertEquals(
            listOf(
                "app/Stray.kt",
                "app/src/debug/kotlin/com/x/DebugOnly.kt",
                "app/src/main/java/com/x/Legacy.kt",
                "app/src/main/kotlin/com/x/App.kt",
                "app/src/main/kotlin/com/x/build/InPackageNamedBuild.kt",
                "scripts/Tool.kt",
            ),
            found,
        )
    }

    @Test
    fun `an explicit test root yields nothing`() {
        androidLikeProject()
        assertEquals(emptyList(), SourceDiscovery.sourcesUnder(listOf(dir.resolve("app/src/test/kotlin")), dir))
    }

    @Test
    fun `an explicit nested build root is scanned`() {
        val tree = androidLikeProject()
        val found = SourceDiscovery.sourcesUnder(listOf(dir.resolve("build-logic")), dir).map(tree::relative)
        assertEquals(listOf("build-logic/convention/src/main/kotlin/Plugin.kt"), found)
    }

    @Test
    fun `overlapping roots do not duplicate files`() {
        val tree = androidLikeProject()
        val found = SourceDiscovery.sourcesUnder(listOf(dir.resolve("core"), dir.resolve("core/data/src")), dir)
        assertEquals(listOf("core/data/src/main/kotlin/com/x/data/Repo.kt"), found.map(tree::relative))
    }

    @Test
    fun `single project without settings is discovered`() {
        val tree = ProjectTree(dir).apply {
            module("")
            file("src/main/kotlin/A.kt")
            file("src/test/kotlin/ATest.kt")
        }
        assertEquals(listOf("src/main/kotlin/A.kt"), SourceDiscovery.moduleSources(dir).map(tree::relative))
    }
}
