package crap4kotlin.source

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceSetsTest {

    @Test
    fun `test source sets are recognized`() {
        val tests = listOf(
            "test", "testDebug", "testFixtures", "androidTest", "androidTestDebug",
            "jvmTest", "commonTest", "androidUnitTest", "androidInstrumentedTest", "integrationTest",
            "screenshotTest", "functionalTests",
        )
        tests.forEach { assertTrue(SourceSets.isTestSourceSet(it), it) }
    }

    @Test
    fun `production source sets are recognized`() {
        val production = listOf("main", "debug", "release", "freeDebug", "commonMain", "jvmMain", "androidMain", "testable", "contest")
        production.forEach { assertFalse(SourceSets.isTestSourceSet(it), it) }
    }

    @Test
    fun `source set is the segment after the first src`() {
        assertEquals("main", SourceSets.sourceSetOf("app/src/main/kotlin/com/x/src/test/A.kt".split("/")))
        assertNull(SourceSets.sourceSetOf("app/src/A.kt".split("/")))
        assertNull(SourceSets.sourceSetOf("scripts/A.kt".split("/")))
    }

    @Test
    fun `production requires a source set only when asked`() {
        assertTrue(SourceSets.isProduction("app/src/main/kotlin/A.kt".split("/"), requireSourceSet = true))
        assertFalse(SourceSets.isProduction("app/src/test/kotlin/A.kt".split("/"), requireSourceSet = false))
        assertFalse(SourceSets.isProduction("scripts/A.kt".split("/"), requireSourceSet = true))
        assertTrue(SourceSets.isProduction("scripts/A.kt".split("/"), requireSourceSet = false))
    }
}
