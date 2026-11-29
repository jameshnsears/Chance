package com.github.jameshnsears.chance.ui.navigation

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

class NavigationStateStoreTest {
    @Test
    fun `save persists every back stack and restores route arguments`() =
        runTest {
            val directory = Files.createTempDirectory("navigation-state-test").toFile()
            val dataStore =
                PreferenceDataStoreFactory.create(
                    scope = backgroundScope,
                    produceFile = { File(directory, "navigation_state.preferences_pb") },
                )
            try {
                val topLevelRoutes = setOf(SetRoute, CollectionRoute, PlayRoute)
                val snapshot =
                    NavigationStateSnapshot(
                        topLevelRoute = PlayRoute,
                        backStacks =
                            mapOf(
                                SetRoute to listOf(SetRoute, ErrorRoute("set", "set details")),
                                CollectionRoute to listOf(CollectionRoute),
                                PlayRoute to listOf(PlayRoute, ErrorRoute("play", null)),
                            ),
                    )
                val store = NavigationStateStore(dataStore)

                store.save(snapshot)

                assertEquals(snapshot, store.restore(topLevelRoutes))
            } finally {
                backgroundScope.cancel()
                directory.deleteRecursively()
            }
        }
}
