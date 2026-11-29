package com.github.jameshnsears.chance.data.repository.preview

import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test

class PreviewRepositoryStateStoreAtomicityTest {
    @Test
    fun restoreIsAtomicAcrossFlows() =
        runTest {
            val components = RepositoryFactory.buildPreview()

            val initialSettings = Settings(shuffleSets = false)
            components.settingsRepository.store(initialSettings)
            val initialSet =
                ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "Initial")
            components.setRepository.store(initialSet)

            val newSettings = Settings(shuffleSets = true)
            val newSet = ChanceSet(uuid = "22222222-2222-2222-2222-222222222222", title = "New")
            val newState =
                RepositoryStateSnapshot(
                    version = 1,
                    settings = newSettings,
                    sets = listOf(newSet),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )

            val observedStates = mutableListOf<Pair<Settings?, List<ChanceSet>>>()

            val job =
                launch {
                    combine(
                        components.settingsRepository.getSettings(),
                        components.setRepository.getSets(),
                    ) { settings, sets ->
                        val settingsValue = settings.getOrThrow()
                        val setsValue = sets.getOrThrow()
                        Pair(settingsValue, setsValue)
                    }.collect {
                        observedStates.add(it)
                    }
                }

            while (observedStates.isEmpty()) {
                kotlinx.coroutines.yield()
            }

            components.repositoryStateStore.restoreRepositoryState(newState)

            while (observedStates.size < 2) {
                kotlinx.coroutines.yield()
            }

            job.cancel()

            observedStates.forEach { (settings, sets) ->
                val isInitial =
                    (settings?.shuffleSets == false) && sets.any { it.uuid == "11111111-1111-1111-1111-111111111111" }
                val isNew = (settings?.shuffleSets == true) && sets.any { it.uuid == "22222222-2222-2222-2222-222222222222" }

                Assert.assertTrue(
                    "State should be either entirely initial or entirely new. " +
                        "Found: settings.shuffleSets=${settings?.shuffleSets}, sets=${
                            sets.map {
                                it.uuid
                            }
                        }",
                    isInitial || isNew,
                )
            }
        }
}
