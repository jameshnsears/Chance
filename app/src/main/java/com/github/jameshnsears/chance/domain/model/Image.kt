package com.github.jameshnsears.chance.domain.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
@Stable
data class Image(
    val uuid: String,
    @SerialName("svg")
    @Serializable(with = SvgSerializer::class)
    val svg: String?,
) {
    @Transient
    val bytes: ByteArray = svg?.toByteArray() ?: byteArrayOf()
}
