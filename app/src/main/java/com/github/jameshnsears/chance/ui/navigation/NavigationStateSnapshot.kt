package com.github.jameshnsears.chance.ui.navigation

import androidx.navigation3.runtime.NavKey

data class NavigationStateSnapshot(
    val topLevelRoute: NavKey,
    val backStacks: Map<NavKey, List<NavKey>>,
)
