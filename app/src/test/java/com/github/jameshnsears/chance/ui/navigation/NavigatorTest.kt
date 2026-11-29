package com.github.jameshnsears.chance.ui.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
data class TestKey(
    val name: String,
) : NavKey

class NavigatorTest {
    @Test
    fun testNavigationAndBackStack() {
        val startRoute: NavKey = TestKey("start")
        val otherTopLevel: NavKey = TestKey("other")
        val childRoute: NavKey = TestKey("child")

        val topLevelRoutes = setOf(startRoute, otherTopLevel)
        val backStacks: Map<NavKey, NavBackStack<NavKey>> = topLevelRoutes.associateWith { key -> NavBackStack(key) }
        val navigationState =
            NavigationState(
                startRoute = startRoute,
                topLevelRoute = mutableStateOf(startRoute),
                backStacks = backStacks,
            )

        val navigator = Navigator(navigationState)

        assertTrue(navigationState.isTopLevelRoute(startRoute))
        assertTrue(navigationState.isTopLevelRoute(otherTopLevel))
        assertFalse(navigationState.isTopLevelRoute(childRoute))

        navigator.navigate(otherTopLevel)
        assertEquals(otherTopLevel, navigationState.topLevelRoute)

        navigator.navigate(childRoute)
        assertEquals(2, navigationState.currentStack().size)
        assertEquals(childRoute, navigationState.currentStack().last())

        val anotherChildRoute: NavKey = TestKey("another child")
        navigator.navigate(anotherChildRoute)
        assertEquals(3, navigationState.currentStack().size)
        navigator.navigate(otherTopLevel)
        assertEquals(listOf(otherTopLevel), navigationState.currentStack())

        navigator.navigate(childRoute)
        assertTrue(navigator.goBack())
        assertEquals(1, navigationState.currentStack().size)

        assertTrue(navigator.goBack())
        assertEquals(startRoute, navigationState.topLevelRoute)

        assertFalse(navigator.goBack())
    }
}
