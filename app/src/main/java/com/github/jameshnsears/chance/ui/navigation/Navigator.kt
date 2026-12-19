package com.github.jameshnsears.chance.ui.navigation

import androidx.navigation3.runtime.NavKey

class Navigator(
    val state: NavigationState,
) {
    fun navigate(route: NavKey) {
        if (state.isTopLevelRoute(route)) {
            if (route == state.topLevelRoute) {
                val currentStack = state.currentStack()
                while (currentStack.size > 1) {
                    currentStack.removeLastOrNull()
                }
            }
            state.topLevelRoute = route
        } else {
            state.currentStack().add(route)
        }
    }

    fun goBack(): Boolean {
        val currentStack = state.currentStack()
        val currentRoute = currentStack.lastOrNull()

        return if (currentRoute == state.topLevelRoute) {
            if (state.topLevelRoute != state.startRoute) {
                state.topLevelRoute = state.startRoute
                true
            } else {
                false
            }
        } else {
            currentStack.removeLastOrNull()
            true
        }
    }
}
