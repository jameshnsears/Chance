package com.github.jameshnsears.chance.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class Play(
    val uuid: String,
    val epoch: Long,
    val turnIndex: Int,
    val explodeIndex: Int,
    val scoreAdjustment: Int,
    val score: Int,
    /** Positive values are active discard cycles; negative values retain restored discard history. */
    val discarded: Int = 0,
    val elementUuid: String,
    val collectionUuid: String? = null,
) {
    val isDiscarded: Boolean
        get() = discarded != 0
}
