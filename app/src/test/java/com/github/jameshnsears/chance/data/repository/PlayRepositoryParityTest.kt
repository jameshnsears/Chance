package com.github.jameshnsears.chance.data.repository

import android.content.Context
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class PlayRepositoryParityTest {
    @Test
    fun discardedStateIsAvailableAndRestoredConsistently() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val sqlRepository =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    dispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val previewRepository = RepositoryFactory.buildPreview()
            val repositories = listOf(sqlRepository, previewRepository)
            val setUuid = UUID.randomUUID().toString()
            val discardedElementUuid = UUID.randomUUID().toString()
            val nextElementUuid = UUID.randomUUID().toString()
            val oldPlay =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    discarded = 1,
                    elementUuid = discardedElementUuid,
                )
            val newPlay =
                oldPlay.copy(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 2,
                    discarded = 2,
                    elementUuid = nextElementUuid,
                )

            repositories.forEach { repository ->
                repository.setRepository.store(ChanceSet(uuid = setUuid, title = "D6", discard = true))
                repository.setRepository.store(
                    Element(uuid = discardedElementUuid, setUuid = setUuid, value = 1, valueOverride = 1),
                )
                repository.setRepository.store(
                    Element(uuid = nextElementUuid, setUuid = setUuid, value = 2, valueOverride = 2),
                )
                repository.playRepository.store(oldPlay)
                repository.playRepository.store(newPlay)
            }

            repositories.forEach { repository ->
                val selectionData = repository.playRepository.getPlaySelectionData().getOrThrow()
                assertEquals(setOf(nextElementUuid), selectionData.discardedElementUuids)

                repository.playRepository.deleteByEpoch(newPlay.epoch).getOrThrow()
                assertEquals(
                    setOf(discardedElementUuid),
                    repository.playRepository
                        .getPlaySelectionData()
                        .getOrThrow()
                        .discardedElementUuids,
                )

                repository.playRepository.restoreDiscardedElements(setUuid).getOrThrow()
                assertTrue(
                    repository.playRepository
                        .getPlaySelectionData()
                        .getOrThrow()
                        .discardedElementUuids
                        .isEmpty(),
                )
                assertTrue(
                    repository.playRepository
                        .getPlays()
                        .first()
                        .getOrThrow()
                        .single { it.uuid == oldPlay.uuid }
                        .isDiscarded,
                )
            }

            val replacement = oldPlay.copy(uuid = UUID.randomUUID().toString(), elementUuid = nextElementUuid)
            repositories.forEach { repository ->
                repository.lockedPlayRepository.store(LockedPlay(oldPlay.uuid)).getOrThrow()
                repository.playRepository.replaceByEpoch(oldPlay.epoch, listOf(replacement)).getOrThrow()

                assertEquals(
                    listOf(replacement),
                    repository.playRepository
                        .getPlays()
                        .first()
                        .getOrThrow(),
                )
                assertTrue(
                    repository.lockedPlayRepository
                        .getLockedPlays()
                        .first()
                        .getOrThrow()
                        .isEmpty(),
                )

                val replayedReplacement = replacement.copy(uuid = UUID.randomUUID().toString())
                val carriedLock = LockedPlay(replayedReplacement.uuid, displayIndex = 0)
                repository.lockedPlayRepository.store(LockedPlay(replacement.uuid, displayIndex = 0)).getOrThrow()
                repository.playRepository
                    .replaceByEpoch(replacement.epoch, listOf(replayedReplacement), listOf(carriedLock))
                    .getOrThrow()

                assertEquals(
                    listOf(carriedLock),
                    repository.lockedPlayRepository
                        .getLockedPlays()
                        .first()
                        .getOrThrow(),
                )
            }
        }
}
