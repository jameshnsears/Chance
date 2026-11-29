package com.github.jameshnsears.chance.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateSnapshotCodecTest {
    private val topLevelRoutes = setOf(SetRoute, CollectionRoute, PlayRoute)

    @Test
    fun `encode and decode retains selected route, all stacks, and route arguments`() {
        val snapshot =
            NavigationStateSnapshot(
                topLevelRoute = CollectionRoute,
                backStacks =
                    mapOf(
                        SetRoute to listOf(SetRoute, ErrorRoute("set-error", "set details")),
                        CollectionRoute to listOf(CollectionRoute, ErrorRoute("collection-error", "details")),
                        PlayRoute to listOf(PlayRoute, ErrorRoute("play-error", null)),
                    ),
            )

        assertEquals(
            snapshot,
            NavigationStateSnapshotCodec.decode(NavigationStateSnapshotCodec.encode(snapshot), topLevelRoutes),
        )
    }

    @Test
    fun `decode returns null for malformed and outdated snapshots`() {
        val validSnapshot =
            NavigationStateSnapshot(
                topLevelRoute = SetRoute,
                backStacks = topLevelRoutes.associateWith { listOf(it) },
            )
        val encoded = NavigationStateSnapshotCodec.encode(validSnapshot)

        assertNull(NavigationStateSnapshotCodec.decode("{", topLevelRoutes))
        assertNull(
            NavigationStateSnapshotCodec.decode(
                encoded.replace("\"version\":1", "\"version\":99"),
                topLevelRoutes,
            ),
        )
    }

    @Test
    fun `decode fills newly added top-level stacks with their root routes`() {
        val supportedRoutes = setOf(SetRoute, CollectionRoute)
        val oldSnapshot =
            NavigationStateSnapshot(
                topLevelRoute = SetRoute,
                backStacks = mapOf(SetRoute to listOf(SetRoute), PlayRoute to listOf(PlayRoute, ErrorRoute("x", null))),
            )

        assertEquals(
            NavigationStateSnapshot(SetRoute, mapOf(SetRoute to listOf(SetRoute), CollectionRoute to listOf(CollectionRoute))),
            NavigationStateSnapshotCodec.decode(NavigationStateSnapshotCodec.encode(oldSnapshot), supportedRoutes),
        )
    }

    @Test
    fun `encode stores routes as unified polymorphic JSON`() {
        val snapshot =
            NavigationStateSnapshot(
                topLevelRoute = SetRoute,
                backStacks =
                    mapOf(
                        SetRoute to listOf(SetRoute, ErrorRoute("set-error", "set details")),
                    ),
            )

        val encoded = NavigationStateSnapshotCodec.encode(snapshot)

        assertFalse(encoded.contains("\\\""))
        assertTrue(encoded.contains("\"topLevelRoute\""))
        assertFalse(encoded.contains("\"topLevelRoute\":\""))
    }
}
