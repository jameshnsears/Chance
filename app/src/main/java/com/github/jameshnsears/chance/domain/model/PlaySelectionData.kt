package com.github.jameshnsears.chance.domain.model

data class PlaySelectionData(
    val collections: List<ChanceCollection> = emptyList(),
    val collectionSets: List<CollectionSet> = emptyList(),
    val sets: List<ChanceSet> = emptyList(),
    val elements: List<Element> = emptyList(),
    val discardedElementUuids: Set<String> = emptySet(),
    val discardCycleBySet: Map<String, Int> = emptyMap(),
)
