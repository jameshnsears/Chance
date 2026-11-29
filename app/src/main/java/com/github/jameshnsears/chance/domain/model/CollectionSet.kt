package com.github.jameshnsears.chance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CollectionSet(
    val collectionUuid: String,
    val instances: Int,
    val setUuid: String,
)
