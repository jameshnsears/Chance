package com.github.jameshnsears.chance.domain.util

import java.security.SecureRandom

internal fun <T> fisherYatesShuffle(
    elements: List<T>,
    secureRandom: SecureRandom,
): List<T> {
    val shuffled = elements.toMutableList()
    for (index in shuffled.lastIndex downTo 1) {
        val randomIndex = secureRandom.nextInt(index + 1)
        val element = shuffled[index]
        shuffled[index] = shuffled[randomIndex]
        shuffled[randomIndex] = element
    }
    return shuffled
}
