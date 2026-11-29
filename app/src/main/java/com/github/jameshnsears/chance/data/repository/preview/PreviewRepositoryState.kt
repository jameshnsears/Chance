package com.github.jameshnsears.chance.data.repository.preview

import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings

data class PreviewRepositoryState(
    val settings: Settings? = null,
    val sets: List<ChanceSet> = emptyList(),
    val elements: List<Element> = emptyList(),
    val images: List<Image> = emptyList(),
    val collections: List<ChanceCollection> = emptyList(),
    val collectionSets: List<CollectionSet> = emptyList(),
    val plays: List<Play> = emptyList(),
    val lockedPlays: List<LockedPlay> = emptyList(),
)
