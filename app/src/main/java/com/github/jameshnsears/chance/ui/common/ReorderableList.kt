package com.github.jameshnsears.chance.ui.common

fun <T> moveItemToIndex(
    items: List<T>,
    fromKey: Any,
    toIndex: Int,
    keyOf: (T) -> Any,
): List<T> {
    val fromIndex = items.indexOfFirst { keyOf(it) == fromKey }
    return if (fromIndex !in items.indices) {
        items
    } else {
        val targetIndex = toIndex.coerceIn(0, items.lastIndex)
        if (fromIndex == targetIndex) {
            items
        } else {
            items.toMutableList().apply {
                val moved = removeAt(fromIndex)
                add(targetIndex, moved)
            }
        }
    }
}
