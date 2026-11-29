package com.github.jameshnsears.chance.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface ChanceNavKey : NavKey

@Serializable
data class ErrorRoute(
    val code: String,
    val details: String?,
) : ChanceNavKey

@Serializable
data object SetRoute : ChanceNavKey

@Serializable
data object CollectionRoute : ChanceNavKey

@Serializable
data object PlayRoute : ChanceNavKey
