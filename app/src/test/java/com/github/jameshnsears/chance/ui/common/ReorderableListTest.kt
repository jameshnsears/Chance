package com.github.jameshnsears.chance.ui.common

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ReorderableListTest {
    @Test
    fun moveItemToIndexMovesForwardAndBackwardWithoutMutatingSource() {
        val original = listOf("a", "b", "c", "d")

        assertEquals(
            listOf("b", "c", "a", "d"),
            moveItemToIndex(original, "a", 2) { it },
        )
        assertEquals(
            listOf("d", "a", "b", "c"),
            moveItemToIndex(original, "d", 0) { it },
        )
        assertEquals(listOf("a", "b", "c", "d"), original)
    }

    @Test
    fun moveItemToIndexClampsOutOfBoundsAndPreservesListForUnknownOrNoOpMoves() {
        val items = listOf("a", "b", "c", "d")

        assertEquals(
            listOf("b", "c", "d", "a"),
            moveItemToIndex(items, "a", 99) { it },
        )
        assertSame(items, moveItemToIndex(items, "missing", 0) { it })
        assertSame(items, moveItemToIndex(items, "a", 0) { it })
    }
}
