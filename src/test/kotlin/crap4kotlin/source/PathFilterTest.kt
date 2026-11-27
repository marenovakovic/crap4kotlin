package crap4kotlin.source

import crap4kotlin.support.ProjectTree
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class PathFilterTest {

    @TempDir
    lateinit var tempDir: Path

    private val root: Path get() = tempDir.toRealPath()

    @Test
    fun `no filters match everything`() {
        val filter = PathFilter(root, emptyList())
        assertTrue(filter.isEmpty())
        assertTrue(filter.matches(root.resolve("anything.kt")))
    }

    @Test
    fun `existing directories match by path prefix only`() {
        val tree = ProjectTree(root)
        val inApp = tree.file("app/src/main/kotlin/A.kt")
        val inMyApp = tree.file("myapp/src/main/kotlin/B.kt")
        val filter = PathFilter(root, listOf("app"))
        assertTrue(filter.matches(inApp))
        assertFalse(filter.matches(inMyApp))
    }

    @Test
    fun `existing files and absolute paths match exactly`() {
        val tree = ProjectTree(root)
        val a = tree.file("app/src/main/kotlin/A.kt")
        val b = tree.file("app/src/main/kotlin/B.kt")
        val filter = PathFilter(root, listOf(a.toString()))
        assertTrue(filter.matches(a))
        assertFalse(filter.matches(b))
    }

    @Test
    fun `unknown paths are fragments matched anywhere in the relative path`() {
        val filter = PathFilter(root, listOf("login/ui"))
        assertTrue(filter.matches(root.resolve("feature/login/ui/src/main/kotlin/A.kt")))
        assertTrue(filter.matches(root.resolve("app/src/main/kotlin/com/x/login/ui/B.kt")))
        assertFalse(filter.matches(root.resolve("feature/login/data/src/main/kotlin/C.kt")))
    }

    @Test
    fun `display path is relative inside the root and absolute outside`() {
        assertEquals("app/src/A.kt", PathFilter.displayPath(root, root.resolve("app/src/A.kt")))
        assertEquals("", PathFilter.displayPath(root, root))
        assertEquals("/elsewhere/A.kt", PathFilter.displayPath(root, Path.of("/elsewhere/A.kt")))
    }
}
