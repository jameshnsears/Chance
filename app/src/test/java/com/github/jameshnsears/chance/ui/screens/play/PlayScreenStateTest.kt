package com.github.jameshnsears.chance.ui.screens.play

import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Play
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayScreenStateTest {
    @Test
    fun playActionReflectsLocksInLatestRoll() {
        val latestPlay = play("play-1", "element-1", cycle = 0)
        val unlockedLatestPlay = play("play-2", "element-2", cycle = 0)
        val olderPlay = play("play-3", "element-3", cycle = 0).copy(epoch = 0L)
        val plays = listOf(latestPlay, unlockedLatestPlay, olderPlay)

        assertEquals(PlayAction.PLAY, playActionFor(plays, emptyList()))
        assertEquals(PlayAction.REPLAY, playActionFor(plays, listOf("play-1")))
        assertEquals(PlayAction.PLAY, playActionFor(plays, listOf("play-1", "play-2")))
        assertEquals(PlayAction.PLAY, playActionFor(plays, listOf("play-3")))
        assertEquals(PlayAction.PLAY, playActionFor(emptyList(), listOf("play-1")))
    }

    @Test
    fun playRequiresASelectedEnabledFilterChip() {
        val selectedSet = ChanceSet(uuid = "set", title = "D6", selected = true)
        val selectedCollection = ChanceCollection(uuid = "collection", name = "Collection", selected = true)

        assertEquals(false, hasSelectedEnabledFilterChip(listOf(selectedSet), emptyList(), setOf("set")))
        assertEquals(true, hasSelectedEnabledFilterChip(listOf(selectedSet), emptyList(), emptySet()))
        assertEquals(true, hasSelectedEnabledFilterChip(emptyList(), listOf(selectedCollection), emptySet()))
        assertEquals(false, hasSelectedEnabledFilterChip(emptyList(), emptyList(), emptySet()))
    }

    @Test
    fun exhaustedSetUsesOnlyTheLatestDiscardCycle() {
        val firstElement = Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "element-2", setUuid = "set", value = 2, valueOverride = 2)
        val set =
            ChanceSetWithImages(
                chanceSet = ChanceSet(uuid = "set", title = "D2", discard = true, recycle = false),
                images = emptyList(),
                elements = listOf(firstElement, secondElement),
            )
        val exhaustedPlays =
            listOf(
                play("play-1", "element-1", cycle = 1),
                play("play-2", "element-2", cycle = 1),
            )

        assertEquals(setOf("set"), exhaustedDiscardSetUuids(exhaustedPlays, listOf(set)))
        assertEquals(
            emptySet<String>(),
            exhaustedDiscardSetUuids(exhaustedPlays + play("play-3", "element-1", cycle = 2), listOf(set)),
        )
        assertEquals(
            emptySet<String>(),
            exhaustedDiscardSetUuids(exhaustedPlays.map { it.copy(discarded = 0) }, listOf(set)),
        )
    }

    @Test
    fun restoreDiscardSetIsNotExhausted() {
        val firstElement = Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "element-2", setUuid = "set", value = 2, valueOverride = 2)
        val set =
            ChanceSetWithImages(
                chanceSet = ChanceSet(uuid = "set", title = "D2", discard = true, recycle = true),
                images = emptyList(),
                elements = listOf(firstElement, secondElement),
            )
        val exhaustedPlays =
            listOf(
                play("play-1", "element-1", cycle = 1),
                play("play-2", "element-2", cycle = 1),
            )

        assertEquals(emptySet<String>(), exhaustedDiscardSetUuids(exhaustedPlays, listOf(set)))
    }

    @Test
    fun recycleBoundarySetIsIdentifiedOnTheRowThatCompletesTheCycle() {
        val elements =
            listOf(
                Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1),
                Element(uuid = "element-2", setUuid = "set", value = 2, valueOverride = 2),
                Element(uuid = "element-3", setUuid = "set", value = 3, valueOverride = 3),
            )
        val set = ChanceSet(uuid = "set", title = "D3", discard = true, recycle = true)
        val plays =
            listOf(
                play("play-1", "element-1", cycle = 1).copy(epoch = 1L),
                play("play-2", "element-2", cycle = 1).copy(epoch = 1L),
                play("play-3", "element-3", cycle = 1).copy(epoch = 1L),
                play("play-4", "element-1", cycle = 2).copy(epoch = 2L),
            )

        assertEquals(
            mapOf(1L to setOf("set")),
            recycleBoundarySetsByEpoch(plays, listOf(set), elements),
        )
        assertEquals(
            emptyMap<Long, Set<String>>(),
            recycleBoundarySetsByEpoch(plays.drop(1), listOf(set), elements),
        )
    }

    @Test
    fun decommissionedSetEpochIsTheRowThatCompletesTheDiscardCycle() {
        val elements =
            listOf(
                Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1),
                Element(uuid = "element-2", setUuid = "set", value = 2, valueOverride = 2),
            )
        val set = ChanceSet(uuid = "set", title = "D2", discard = true, recycle = false)
        val plays =
            listOf(
                play("play-1", "element-1", cycle = 1).copy(epoch = 1L),
                play("play-2", "element-2", cycle = 1).copy(epoch = 2L),
                play("play-3", "element-1", cycle = 0).copy(epoch = 3L),
            )

        assertEquals(
            mapOf(2L to setOf("set")),
            decommissionedDiscardSetsByEpoch(plays, listOf(set), elements),
        )
    }

    private fun play(
        uuid: String,
        elementUuid: String,
        cycle: Int,
    ) = Play(
        uuid = uuid,
        epoch = 1L,
        turnIndex = 0,
        explodeIndex = 0,
        scoreAdjustment = 0,
        score = 1,
        discarded = cycle,
        elementUuid = elementUuid,
    )
}
