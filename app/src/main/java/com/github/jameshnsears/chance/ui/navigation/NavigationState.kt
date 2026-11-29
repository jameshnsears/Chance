package com.github.jameshnsears.chance.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    topLevelRoutes: Set<NavKey>,
    restoredState: NavigationStateSnapshot? = null,
): NavigationState {
    val topLevelRoute =
        rememberSerializable(
            startRoute,
            topLevelRoutes,
            restoredState?.topLevelRoute,
            serializer = MutableStateSerializer(NavKeySerializer()),
        ) {
            mutableStateOf(restoredState?.topLevelRoute ?: startRoute)
        }

    val backStacks =
        topLevelRoutes.associateWith { key ->
            val initialBackStack = restoredState?.backStacks?.get(key) ?: listOf(key)
            rememberRestoredBackStack(initialBackStack)
        }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

@Composable
@Suppress("SpreadOperator")
private fun rememberRestoredBackStack(initialBackStack: List<NavKey>): NavBackStack<NavKey> = rememberNavBackStack(*initialBackStack.toTypedArray())

class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    var topLevelRoute: NavKey by topLevelRoute
    val stacksInUse: List<NavKey>
        get() = listOf(topLevelRoute)
}

fun NavigationState.snapshot(): NavigationStateSnapshot =
    NavigationStateSnapshot(
        topLevelRoute = topLevelRoute,
        backStacks = backStacks.mapValues { (_, backStack) -> backStack.toList() },
    )

fun NavigationState.isTopLevelRoute(route: NavKey): Boolean = route in backStacks

fun NavigationState.currentStack(): NavBackStack<NavKey> = backStacks[topLevelRoute] ?: error("Stack for $topLevelRoute not found")
