package com.github.jameshnsears.chance.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class Settings(
    val id: Int = 1,
    val playIndexTime: Boolean = false,
    @SerialName("score")
    val total: Boolean = true,
    val setTitle: Boolean = false,
    @SerialName("elementValue")
    val elementScore: Boolean = true,
    @SerialName("rule")
    val rules: Boolean = false,
    val elementDescription: Boolean = false,
    val elementSVG: Boolean = true,
    @SerialName("shuffle")
    val shuffleSets: Boolean = false,
    @SerialName("scoreTTS")
    val totalTTS: Boolean = false,
    @SerialName("scaleZoom")
    val resize: Float = 2.0f,
    val collectionTitle: Boolean = false,
    val history: Boolean = false,
)
