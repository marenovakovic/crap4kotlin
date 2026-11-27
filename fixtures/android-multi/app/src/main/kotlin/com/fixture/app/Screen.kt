package com.fixture.app

import androidx.compose.runtime.Composable
import com.fixture.core.Formatter

class Screen(private val sink: MutableList<String>) {
    @Composable
    fun Rows(items: List<Int>, onSelect: (Int) -> Unit) {
        items.forEach { item ->
            Row(item) {
                if (item > 2) onSelect(item * 10) else onSelect(item)
            }
        }
    }

    @Composable
    fun Row(value: Int, onClick: () -> Unit) {
        sink.add(Formatter.dollars().format(value))
        onClick()
    }

    fun untestedReducer(state: Int, event: String): Int {
        if (event == "inc" && state < 10) return state + 1
        if (event == "dec" && state > 0) return state - 1
        if (event == "reset") return 0
        return when (state) {
            1 -> 2
            2 -> 3
            3 -> 4
            else -> state
        }
    }
}
