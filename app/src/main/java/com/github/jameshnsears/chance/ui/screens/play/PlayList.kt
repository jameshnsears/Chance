package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.plus

@Composable
fun PlayList(
    plays: List<Play>,
    allPlays: List<Play> = plays,
    playListData: PlayListData = PlayListData(),
    settings: Settings,
    lockedPlays: List<LockedPlay> = emptyList(),
    onTogglePlayLocked: (String, Int) -> Unit = { _, _ -> },
    onInversePlayLocked: (Map<String, Int>) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState,
    imageRepository: ImageRepository? = null,
    onEditSetRules: (String) -> Unit = {},
) {
    val setsWithImages = playListData.setsWithImages
    val elementsByUuid =
        remember(setsWithImages) {
            setsWithImages.flatMap { it.elements }.associateBy { it.uuid }
        }
    val imagesByUuid =
        remember(setsWithImages) {
            setsWithImages.flatMap { it.images }.associateBy { it.uuid }
        }
    val setsByUuid =
        remember(setsWithImages) {
            setsWithImages.associateBy { it.chanceSet.uuid }
        }
    val availableSets =
        remember(setsWithImages) {
            setsWithImages.map { it.chanceSet }.sortedBy { it.displayIndex }
        }
    val playsWithAvailableElements =
        remember(plays, elementsByUuid) {
            plays.filter { it.elementUuid in elementsByUuid }
        }
    val allPlaysWithAvailableElements =
        remember(allPlays, elementsByUuid) {
            allPlays.filter { it.elementUuid in elementsByUuid }
        }
    val collectionsByUuid =
        remember(playListData.collections) {
            playListData.collections.associateBy { it.uuid }
        }
    val totalPlayGroups =
        remember(allPlaysWithAvailableElements) {
            allPlaysWithAvailableElements
                .groupBy { it.epoch }
                .size
        }
    val playGroups =
        remember(playsWithAvailableElements) {
            playsWithAvailableElements
                .groupBy { it.epoch }
                .values
                .sortedByDescending { it.first().epoch }
        }
    val newestEpoch =
        remember(allPlaysWithAvailableElements) {
            allPlaysWithAvailableElements.maxOfOrNull { it.epoch }
        }
    val playedSetUuids =
        remember(allPlaysWithAvailableElements, elementsByUuid, newestEpoch) {
            allPlaysWithAvailableElements
                .filter { it.epoch == newestEpoch }
                .mapNotNullTo(mutableSetOf()) { play -> elementsByUuid[play.elementUuid]?.setUuid }
        }
    val nonLockableSetsByEpoch =
        remember(allPlaysWithAvailableElements, setsWithImages) {
            val sets = setsWithImages.map { it.chanceSet }
            val elements = setsWithImages.flatMap { it.elements }
            val nonLockableSets = mutableMapOf<Long, MutableSet<String>>()

            decommissionedDiscardSetsByEpoch(
                allPlaysWithAvailableElements,
                sets,
                elements,
            ).forEach { (epoch, setUuids) ->
                nonLockableSets.getOrPut(epoch) { mutableSetOf() }.addAll(setUuids)
            }
            recycleBoundarySetsByEpoch(allPlaysWithAvailableElements, sets, elements).forEach { (epoch, setUuids) ->
                nonLockableSets.getOrPut(epoch) { mutableSetOf() }.addAll(setUuids)
            }
            nonLockableSets
        }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = contentPadding.plus(PaddingValues(16.dp)),
    ) {
        itemsIndexed(playGroups, key = { _, roll -> roll.first().epoch }) { index, roll ->
            PlayRow(
                collections =
                    PlayRowCollections(
                        plays = roll,
                        availableSets = availableSets,
                        playedSetUuids = playedSetUuids,
                        elements =
                            roll.map { play ->
                                val element = elementsByUuid[play.elementUuid]
                                val chanceSet = element?.let { setsByUuid[it.setUuid]?.chanceSet }
                                val collection = play.collectionUuid?.let(collectionsByUuid::get)
                                PlayRowElement(
                                    element = element,
                                    image = element?.imageUuid?.let(imagesByUuid::get),
                                    scoreAdjustment = play.scoreAdjustment,
                                    score = play.score,
                                    explodeIndex = play.explodeIndex,
                                    isExplosion = play.explodeIndex > 0,
                                    isDiscarded = play.isDiscarded,
                                    turnIndex = play.turnIndex,
                                    setUuid = element?.setUuid,
                                    collectionUuid = play.collectionUuid,
                                    setTitle = chanceSet?.title,
                                    collectionTitle = collection?.name,
                                    setDisplayIndex = chanceSet?.displayIndex ?: 0,
                                    collectionDisplayIndex = collection?.displayIndex ?: 0,
                                    playUuid = play.uuid,
                                )
                            },
                        lockedPlays = lockedPlays,
                        nonLockableSetUuids = nonLockableSetsByEpoch[roll.first().epoch].orEmpty(),
                    ),
                playIndex = totalPlayGroups - index,
                settings = settings,
                isLatestPlayRow = roll.first().epoch == newestEpoch,
                isLockablePlayRow = roll.first().epoch == newestEpoch,
                onTogglePlayLocked = onTogglePlayLocked,
                onInversePlayLocked = onInversePlayLocked,
                onEditSetRules = onEditSetRules,
                resize = settings.resize,
                imageRepository = imageRepository,
            )
        }
    }
}

data class PlayListData(
    val setsWithImages: List<ChanceSetWithImages> = emptyList(),
    val collections: List<ChanceCollection> = emptyList(),
)
