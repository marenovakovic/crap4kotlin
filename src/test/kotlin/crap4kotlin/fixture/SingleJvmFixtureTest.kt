package crap4kotlin.fixture

import kotlin.test.Test
import kotlin.test.assertEquals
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
class SingleJvmFixtureTest {

    private lateinit var project: FixtureProject

    @BeforeAll
    fun copyFixture() {
        project = FixtureProject.copy("single-jvm")
    }

    @Test
    @Order(1)
    fun `untested complex function fails the default threshold`() {
        val run = project.run()
        assertEquals(2, run.exit, run.toString())
        assertTrue(run.row("untested").contains("demo.PricingRules") && run.row("untested").contains("42.0"), run.toString())
        assertTrue(run.row("discount").contains("100.0%"), run.toString())
        assertTrue(run.row("cost").contains("demo.Cart\$Line") && run.row("cost").contains("87.5%"), run.toString())
        assertTrue(run.row("of").contains("demo.Cart\$Companion") && run.row("of").contains("100.0%"), run.toString())
        assertTrue(run.row("total").contains("100.0%"), run.toString())
        assertTrue(run.row("<get-empty>").contains("0.0%"), run.toString())
        assertTrue("CRAP threshold exceeded: 1 function(s) above 8.0" in run.err, run.toString())
        assertTrue(project.dir.resolve(".metrics/crap.edn").toFile().readText().contains(":name \"untested\""))
    }

    @Test
    @Order(2)
    fun `a higher threshold passes on existing coverage`() {
        val run = project.run("--threshold", "50", "--use-existing-coverage")
        assertEquals(0, run.exit, run.toString())
    }

    @Test
    @Order(3)
    fun `bad input fails with usage errors`() {
        assertEquals(1, project.run("--threshold", "abc").exit)
        assertEquals(1, project.run("--no-such-flag").exit)
        assertEquals(1, project.run("-s", "does/not/exist").exit)
        assertEquals(1, project.run("no-file-matches-this-filter").exit)
    }

    @Test
    @Order(4)
    fun `failing coverage command fails`() {
        val run = project.run("--coverage-command", "exit 7")
        assertEquals(3, run.exit, run.toString())
        assertTrue("Coverage command failed (exit 7): sh -c exit 7" in run.err, run.toString())
    }

    @Test
    @Order(5)
    fun `missing existing coverage fails`() {
        val run = project.run("--use-existing-coverage")
        assertEquals(3, run.exit, run.toString())
        assertTrue("Kover XML report not found: build/reports/kover/report.xml" in run.err, run.toString())
    }
}
