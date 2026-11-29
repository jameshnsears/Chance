package com.github.jameshnsears.chance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ChanceSet(
    val uuid: String,
    val title: String,
    val selected: Boolean = false,
    val turns: Int = 1,
    val turnsBeforeDecommission: Int = 0,
    val explode: Boolean = false,
    val explodeWhen: String? = null,
    val explodeValue: Int? = null,
    val modifyScoreValue: Int? = null,
    val discard: Boolean = false,
    val recycle: Boolean = true,
    val displayIndex: Int = 0,
)
