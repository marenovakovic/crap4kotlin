package crap4kotlin.source

import crap4kotlin.support.ProjectTree
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class BuildLayoutTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `module of a file is its nearest ancestor with a build script`() {
        val tree = ProjectTree(dir)
        tree.module("")
        val feature = tree.module("feature/login")
        tree.file("feature/login/build.gradle")
        val file = tree.file("feature/login/src/main/kotlin/A.kt")
        assertEquals(feature, BuildLayout.moduleDirOf(file, dir))
    }

    @Test
    fun `groovy build scripts mark modules too`() {
        val tree = ProjectTree(dir)
        val legacy = tree.file("legacy/build.gradle").parent
        assertEquals(legacy, BuildLayout.moduleDirOf(tree.file("legacy/src/main/kotlin/A.kt"), dir))
    }

    @Test
    fun `files outside any module belong to the project root`() {
        val file = ProjectTree(dir).file("scripts/A.kt")
        assertEquals(dir, BuildLayout.moduleDirOf(file, dir))
    }

    @Test
    fun `module lookup never escapes the project root`() {
        val tree = ProjectTree(dir)
        tree.module("")
        val root = tree.file("inner/marker").parent
        assertEquals(root, BuildLayout.moduleDirOf(tree.file("inner/src/main/kotlin/A.kt"), root))
    }

    @Test
    fun `gradle wrapper is found in the project root or a parent`() {
        val tree = ProjectTree(dir)
        val wrapper = tree.file("gradlew")
        val module = tree.module("app")
        assertEquals(wrapper, BuildLayout.findGradleWrapper(module))
        assertEquals(wrapper, BuildLayout.findGradleWrapper(dir))
    }

    @Test
    fun `missing gradle wrapper is reported as null`() {
        assertNull(BuildLayout.findGradleWrapper(ProjectTree(dir).module("app").resolve("src")))
    }

    @Test
    fun `build output is a build directory next to a build or settings script`() {
        val tree = ProjectTree(dir)
        tree.module("app")
        tree.settings()
        assertTrue(BuildLayout.isBuildOutput(dir.resolve("app/build")))
        assertTrue(BuildLayout.isBuildOutput(dir.resolve("build")))
        assertFalse(BuildLayout.isBuildOutput(dir.resolve("app/src/main/kotlin/build")))
        assertFalse(BuildLayout.isBuildOutput(dir.resolve("app/output")))
    }
}
