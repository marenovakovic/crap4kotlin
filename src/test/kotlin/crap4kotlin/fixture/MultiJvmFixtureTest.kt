package crap4kotlin.fixture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestMethodOrder

@Tag("fixture")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class MultiJvmFixtureTest {

    private lateinit var project: FixtureProject

    @BeforeAll
    fun copyFixture() {
        project = FixtureProject.copy("multi-jvm")
    }

    @Test
    @Order(1)
    fun `module without kover makes the full run fail`() {
        val run = project.run()
        assertEquals(3, run.exit, run.toString())
        assertTrue("Kover XML report not found after running coverage: plain/build/reports/kover/report.xml." in run.err, run.toString())
        assertTrue("module plain" in run.err, run.toString())
    }

    @Test
    @Order(2)
    fun `same file name in two modules maps to each module's own coverage`() {
        val run = project.run("lib-a", "services")
        assertEquals(2, run.exit, run.toString())
        assertTrue(run.row("clamp").contains("shared.UtilKt") && run.row("clamp").contains("100.0%"), run.toString())
        assertTrue(run.row("clamp").endsWith("lib-a/src/main/kotlin/shared/Util.kt:3"), run.toString())
        assertTrue(run.row("route").contains("0.0%") && run.row("route").contains("30.0"), run.toString())
        assertTrue(run.row("route").endsWith("services/api/src/main/kotlin/shared/Util.kt:3"), run.toString())
        assertTrue("Worst: 30.0 for shared.UtilKt.route" in run.err, run.toString())
    }

    @Test
    @Order(3)
    fun `a well tested module passes`() {
        val run = project.run("lib-a")
        assertEquals(0, run.exit, run.toString())
        assertEquals(1, run.rows.size, run.toString())
    }

    @Test
    @Order(4)
    fun `running inside a nested module analyzes only that module`() {
        val run = project.run(from = "services/api")
        assertEquals(2, run.exit, run.toString())
        assertEquals(1, run.rows.size, run.toString())
        assertTrue(run.row("route").endsWith("src/main/kotlin/shared/Util.kt:3"), run.toString())
    }

    @Test
    @Order(5)
    fun `changed mode finds new files in new directories`() {
        project.git("init", "-q")
        project.git("add", ".")
        project.git("commit", "-q", "-m", "fixture")
        project.write("lib-a/src/main/kotlin/fresh/deep/Fresh.kt", "package fresh.deep\n\nfun fresh(): Int = 1\n")
        project.write("lib-a/src/test/kotlin/fresh/deep/FreshTest.kt", "package fresh.deep\n\nclass FreshTest\n")
        val run = project.run("--changed")
        assertEquals(0, run.exit, run.toString())
        assertEquals(1, run.rows.size, run.toString())
        assertTrue(run.row("fresh").contains("fresh.deep.FreshKt") && run.row("fresh").contains("0.0%"), run.toString())
        assertFalse("clamp" in run.out, run.toString())
    }
}
