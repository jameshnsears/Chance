package com.github.jameshnsears.chance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ChanceCollection(
    val uuid: String,
    val name: String,
    val notes: String? = null,
    val displayIndex: Int = 0,
    val selected: Boolean = false,
)
