package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import org.junit.Assert.assertEquals
import org.junit.Test

class EditRuleExplodeTest {
    @Test
    fun availableExplodeWhenOptionsOnlyIncludeComparisonsSupportedByScores() {
        assertEquals(listOf("="), availableExplodeWhenOptions("2", listOf(2)))
        assertEquals(listOf("=", ">"), availableExplodeWhenOptions("1", listOf(1, 3)))
        assertEquals(listOf("=", "<"), availableExplodeWhenOptions("3", listOf(1, 3)))
        assertEquals(listOf("=", "<", ">"), availableExplodeWhenOptions("2", listOf(1, 3)))
    }

    @Test
    fun normalizeExplodeWhenResetsUnsupportedComparisonsToEquals() {
        assertEquals("=", normalizeExplodeWhen("<", "1", listOf(1, 3)))
        assertEquals("=", normalizeExplodeWhen(">", "3", listOf(1, 3)))
        assertEquals(">", normalizeExplodeWhen(">", "1", listOf(1, 3)))
    }
}
