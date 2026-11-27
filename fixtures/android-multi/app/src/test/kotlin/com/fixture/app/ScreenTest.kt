package com.fixture.app

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.Assert.assertEquals
import org.junit.Test

private object UnitApplier : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) {}
    override fun insertBottomUp(index: Int, instance: Unit) {}
    override fun remove(index: Int, count: Int) {}
    override fun move(from: Int, to: Int, count: Int) {}
    override fun onClear() {}
}

class ScreenTest {
    @Test
    fun rendersRowsAndInvokesLambdas() {
        val sink = mutableListOf<String>()
        val selected = mutableListOf<Int>()
        val composition = Composition(UnitApplier, Recomposer(EmptyCoroutineContext))
        composition.setContent { Screen(sink).Rows(listOf(1, 3)) { selected.add(it) } }
        composition.dispose()
        assertEquals(listOf("$1", "$3"), sink)
        assertEquals(listOf(1, 30), selected)
    }
}
