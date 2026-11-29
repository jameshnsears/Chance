package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.ui.common.AsyncState

@OptIn(ExperimentalMaterial3Api::class)
data class PlayScreenState(
    val scaffoldState: BottomSheetScaffoldState,
    val isSaving: Boolean,
    val isUndoEnabled: Boolean,
    val isPlayEnabled: Boolean,
    val setsState: AsyncState<List<ChanceSet>>,
    val collectionsState: AsyncState<List<ChanceCollection>>,
    val exhaustedSetUuids: Set<String> = emptySet(),
    val onToggleSetSelected: (ChanceSet) -> Unit,
    val onToggleCollectionSelected: (ChanceCollection) -> Unit,
    val onShowSettings: () -> Unit,
    val playAction: PlayAction = PlayAction.PLAY,
)

enum class PlayAction {
    PLAY,
    REPLAY,
}

fun playActionFor(
    plays: List<Play>,
    lockedPlayUuids: List<String>,
): PlayAction {
    val latestEpoch = plays.maxOfOrNull { it.epoch }
    if (latestEpoch == null) return PlayAction.PLAY

    val latestPlays = plays.filter { it.epoch == latestEpoch }
    val lockedUuids = lockedPlayUuids.toSet()
    val lockedCount = latestPlays.count { it.uuid in lockedUuids }
    return when {
        lockedCount in 1 until latestPlays.size -> PlayAction.REPLAY
        else -> PlayAction.PLAY
    }
}

internal fun exhaustedDiscardSetUuids(
    plays: List<Play>,
    setsWithImages: List<ChanceSetWithImages>,
): Set<String> {
    val setUuidByElementUuid =
        setsWithImages
            .flatMap { set -> set.elements.map { it.uuid to set.chanceSet.uuid } }
            .toMap()
    val playsBySetUuid =
        plays
            .filter { it.discarded > 0 }
            .groupBy { play -> setUuidByElementUuid[play.elementUuid] }

    return setsWithImages
        .filter { set ->
            if (!set.chanceSet.discard || set.chanceSet.recycle || set.elements.isEmpty()) {
                false
            } else {
                val setPlays = playsBySetUuid[set.chanceSet.uuid].orEmpty()
                val currentCycle = setPlays.maxOfOrNull { it.discarded }
                currentCycle != null &&
                    setPlays
                        .asSequence()
                        .filter { it.discarded == currentCycle }
                        .map { it.elementUuid }
                        .distinct()
                        .count() == set.elements.size
            }
        }.mapTo(linkedSetOf()) { it.chanceSet.uuid }
}

private fun discardBoundarySetsByEpoch(
    plays: List<Play>,
    sets: List<ChanceSet>,
    elements: List<Element>,
    isTargetSet: (ChanceSet) -> Boolean,
): Map<Long, Set<String>> {
    val elementByUuid = elements.associateBy { it.uuid }
    val elementsBySetUuid = elements.groupBy { it.setUuid }
    val boundarySetsByEpoch = mutableMapOf<Long, MutableSet<String>>()

    val eligibleSets =
        sets.filter { chanceSet ->
            chanceSet.discard && isTargetSet(chanceSet) && !elementsBySetUuid[chanceSet.uuid].isNullOrEmpty()
        }

    for (chanceSet in eligibleSets) {
        val setElementUuids = elementsBySetUuid.getValue(chanceSet.uuid).mapTo(mutableSetOf()) { it.uuid }
        val cyclePlays =
            plays
                .filter { play ->
                    play.discarded > 0 && elementByUuid[play.elementUuid]?.setUuid == chanceSet.uuid
                }.groupBy { it.discarded }

        cyclePlays.values.forEach { playsInCycle ->
            findCycleBoundaryEpoch(playsInCycle, setElementUuids)?.let { epoch ->
                boundarySetsByEpoch.getOrPut(epoch) { mutableSetOf() }.add(chanceSet.uuid)
            }
        }
    }

    return boundarySetsByEpoch
}

private fun findCycleBoundaryEpoch(
    cyclePlays: List<Play>,
    setElementUuids: Set<String>,
): Long? {
    val seenElementUuids = mutableSetOf<String>()
    val playsByEpoch = cyclePlays.groupBy { it.epoch }.toSortedMap()
    return playsByEpoch.entries.firstNotNullOfOrNull { (epoch, epochPlays) ->
        seenElementUuids.addAll(epochPlays.map { it.elementUuid })
        if (seenElementUuids.containsAll(setElementUuids)) epoch else null
    }
}

internal fun recycleBoundarySetsByEpoch(
    plays: List<Play>,
    sets: List<ChanceSet>,
    elements: List<Element>,
): Map<Long, Set<String>> = discardBoundarySetsByEpoch(plays, sets, elements) { it.recycle }

internal fun decommissionedDiscardSetsByEpoch(
    plays: List<Play>,
    sets: List<ChanceSet>,
    elements: List<Element>,
): Map<Long, Set<String>> = discardBoundarySetsByEpoch(plays, sets, elements) { !it.recycle }

internal fun hasSelectedEnabledFilterChip(
    sets: List<ChanceSet>,
    collections: List<ChanceCollection>,
    exhaustedSetUuids: Set<String>,
): Boolean =
    sets.any { it.selected && it.uuid !in exhaustedSetUuids } ||
        collections.any { it.selected }
