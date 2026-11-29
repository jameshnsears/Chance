package com.github.jameshnsears.chance.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class Element(
    val uuid: String,
    val setUuid: String,
    val value: Int,
    val imageUuid: String? = null,
    val description: String? = null,
    val valueOverride: Int,
)
