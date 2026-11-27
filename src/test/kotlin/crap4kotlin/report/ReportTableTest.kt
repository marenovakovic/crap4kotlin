package crap4kotlin.report

import kotlin.test.Test
import kotlin.test.assertEquals

class ReportTableTest {

    @Test
    fun `table aligns columns to the widest cell`() {
        val entries = listOf(
            CrapEntry("untestedReducer", "com.x.Screen", "app/src/main/kotlin/com/x/Screen.kt", 22, 9, 0.0),
            CrapEntry("<get-empty>", "com.x.Cart\$Line", "core/src/main/kotlin/com/x/Cart.kt", 5, 1, null),
            CrapEntry("f", "K", "K.kt", 1, 2, 87.5),
        )
        val expected = """
            CRAP Report
            ===========
            Function         Class            CC   Cov%  CRAP  Location
            -----------------------------------------------------------------------------------------
            untestedReducer  com.x.Screen      9   0.0%  90.0  app/src/main/kotlin/com/x/Screen.kt:22
            <get-empty>      com.x.Cart${'$'}Line   1    N/A   2.0  core/src/main/kotlin/com/x/Cart.kt:5
            f                K                 2  87.5%   2.0  K.kt:1

        """.trimIndent()
        assertEquals(expected, ReportTable.format(entries))
    }

    @Test
    fun `empty report keeps the header`() {
        val lines = ReportTable.format(emptyList()).lines()
        assertEquals(listOf("CRAP Report", "===========", "Function  Class  CC  Cov%  CRAP  Location"), lines.take(3))
    }
}
