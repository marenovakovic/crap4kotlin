package crap4kotlin.report

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.io.TempDir

class MetricsSnapshotTest {

    @TempDir
    lateinit var dir: Path

    private val entries = listOf(
        CrapEntry("total", "demo.Cart", "src/main/kotlin/demo/Cart.kt", 4, 2, 50.0),
        CrapEntry("<get-empty>", "demo.Cart\$Line", "src/main/kotlin/demo/Cart.kt", 9, 1, null),
    )

    @Test
    fun `snapshot is an edn map of entries one per line`() {
        val expected = "{:entries [" +
            "{:name \"total\" :namespace \"demo.Cart\" :file \"src/main/kotlin/demo/Cart.kt\" :line 4 :complexity 2 :coverage 50.0 :crap 2.5}\n" +
            "           {:name \"<get-empty>\" :namespace \"demo.Cart\$Line\" :file \"src/main/kotlin/demo/Cart.kt\" :line 9 :complexity 1 :coverage nil :crap 2.0}" +
            "]}\n"
        assertEquals(expected, MetricsSnapshot.render(entries))
    }

    @Test
    fun `strings are escaped`() {
        val odd = CrapEntry("say \"hi\"\\now", "a.B", "x\ty.kt", 1, 1, 100.0)
        val rendered = MetricsSnapshot.render(listOf(odd))
        assertEquals(true, rendered.contains(":name \"say \\\"hi\\\"\\\\now\""), rendered)
        assertEquals(true, rendered.contains(":file \"x\\ty.kt\""), rendered)
    }

    @Test
    fun `empty snapshot is an empty vector`() {
        assertEquals("{:entries []}\n", MetricsSnapshot.render(emptyList()))
    }

    @Test
    fun `snapshot is written under the metrics directory`() {
        val target = MetricsSnapshot.write(dir, entries)
        assertEquals(dir.resolve(".metrics/crap.edn"), target)
        assertEquals(MetricsSnapshot.render(entries), Files.readString(target))
    }
}
