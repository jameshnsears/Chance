package com.github.jameshnsears.chance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class LockedPlay(
    val playUuid: String,
    val displayIndex: Int? = null,
)
