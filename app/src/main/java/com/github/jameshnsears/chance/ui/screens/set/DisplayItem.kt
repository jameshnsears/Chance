package com.github.jameshnsears.chance.ui.screens.set

import com.github.jameshnsears.chance.domain.model.Image

data class DisplayItem(
    val uuid: String,
    val value: Int,
    val valueOverride: Int,
    val description: String?,
    val image: Image?,
)
