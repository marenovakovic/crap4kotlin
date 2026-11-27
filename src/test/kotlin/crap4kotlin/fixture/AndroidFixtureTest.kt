package crap4kotlin.fixture

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestMethodOrder

@Tag("fixture")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class AndroidFixtureTest {

    private lateinit var project: FixtureProject

    @BeforeAll
    fun copyFixture() {
        val sdk = System.getenv("ANDROID_HOME").orEmpty()
        assumeTrue(sdk.isNotBlank() && Files.isDirectory(Path.of(sdk)), "ANDROID_HOME must point at an Android SDK")
        project = FixtureProject.copy("android-multi")
    }

    @Test
    @Order(1)
    fun `android app and library are analyzed from the root`() {
        val run = project.run()
        assertEquals(2, run.exit, run.toString())
        val reducer = run.row("untestedReducer")
        assertTrue(reducer.contains("com.fixture.app.Screen") && reducer.contains("0.0%"), run.toString())
        assertTrue(run.coverage("Rows") > 90.0, run.toString())
        assertTrue(run.coverage("Row") > 90.0, run.toString())
        assertTrue(run.row("pad").contains("com.fixture.core.Formatter\$Padding") && run.row("pad").contains("100.0%"), run.toString())
        assertTrue(run.row("parse").contains("com.fixture.core.Formatter\$Companion"), run.toString())
        assertTrue(run.row("label").contains("com.fixture.core.Formatting") && run.row("label").contains("100.0%"), run.toString())
        assertFalse("DeviceOnly" in run.out || "complicated" in run.out, run.toString())
        assertTrue("Worst: " in run.err && "com.fixture.app.Screen.untestedReducer" in run.err, run.toString())
    }

    @Test
    @Order(2)
    fun `debug variant reports are used when asked`() {
        val run = project.run("--variant", "debug")
        assertEquals(2, run.exit, run.toString())
        assertTrue(Files.exists(project.dir.resolve("app/build/reports/kover/reportDebug.xml")))
        assertTrue(run.coverage("Rows") > 90.0, run.toString())
    }

    @Test
    @Order(3)
    fun `fully tested library passes`() {
        val run = project.run("core", "--variant", "debug")
        assertEquals(0, run.exit, run.toString())
        assertFalse("Screen" in run.out, run.toString())
    }

    @Test
    @Order(4)
    fun `missing merged report fails`() {
        val run = project.run("--use-existing-coverage", "--kover-report", "build/reports/kover/report.xml")
        assertEquals(3, run.exit, run.toString())
    }
}
