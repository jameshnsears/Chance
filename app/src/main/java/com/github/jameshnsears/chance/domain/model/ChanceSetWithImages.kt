package com.github.jameshnsears.chance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ChanceSetWithImages(
    val chanceSet: ChanceSet,
    val images: List<Image>,
    val elements: List<Element> = emptyList(),
)
