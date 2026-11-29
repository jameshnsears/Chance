package com.github.jameshnsears.chance.data.repository

import android.content.Context
import android.content.res.AssetManager
import app.cash.sqldelight.db.SqlDriver
import com.github.jameshnsears.chance.ChanceApplicationContainer
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AppStartupUseCaseTest {
    @Test
    fun executeSqlSuccess() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val assetManager = mockk<AssetManager>()
            every { context.assets } returns assetManager
            every { assetManager.open("sql-repository-state.json") } returns
                """{"version": 1, "settings": null, "sets": [], "collections": [], "elements": [], "images": [], "locked": [], "plays": [], "collectionSets": []}"""
                    .trimIndent()
                    .byteInputStream()

            val chanceApplicationContainer =
                ChanceApplicationContainer(Dispatchers.Unconfined) { context, dispatcher ->
                    RepositoryFactory.buildSqlDelight(context, dispatcher, database = TestDatabase.createInMemory())
                }

            val result = chanceApplicationContainer.initializeRepository(context)

            assertTrue(result.isSuccess)
            result.getOrThrow().driver?.close()
        }

    @Test
    fun executeSqlMalformedAssetThrows() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val assetManager = mockk<AssetManager>()
            every { context.assets } returns assetManager
            every { assetManager.open("sql-repository-state.json") } returns "invalid json".byteInputStream()

            val chanceApplicationContainer =
                ChanceApplicationContainer(Dispatchers.Unconfined) { context, dispatcher ->
                    RepositoryFactory.buildSqlDelight(context, dispatcher, database = TestDatabase.createInMemory())
                }

            val result = chanceApplicationContainer.initializeRepository(context)

            assertTrue(result.isFailure)
        }

    @Test
    fun executeClosesBundleOnInitializationFailure() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val driver = mockk<SqlDriver>(relaxed = true)

            val chanceApplicationContainer =
                ChanceApplicationContainer(Dispatchers.Unconfined) { _, _ ->
                    ChanceRepository(
                        settingsRepository = mockk(),
                        setRepository = mockk(),
                        imageRepository = mockk(),
                        collectionRepository = mockk(),
                        playRepository = mockk(),
                        lockedPlayRepository = mockk(),
                        repositoryStateStore = mockk(),
                        driver = driver,
                    )
                }

            val result = chanceApplicationContainer.initializeRepository(context)

            assertTrue(result.isFailure)
            verify { driver.close() }
        }

    @Test
    fun executeClosesBundleOnInitializationCancellation() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val driver = mockk<SqlDriver>(relaxed = true)
            val stateStore = mockk<RepositoryStateStore>()
            coEvery { stateStore.hasInitialImportDone() } throws CancellationException("Initialization cancelled")

            val chanceApplicationContainer =
                ChanceApplicationContainer(Dispatchers.Unconfined) { _, _ ->
                    ChanceRepository(
                        settingsRepository = mockk(),
                        setRepository = mockk(),
                        imageRepository = mockk(),
                        collectionRepository = mockk(),
                        playRepository = mockk(),
                        lockedPlayRepository = mockk(),
                        repositoryStateStore = stateStore,
                        driver = driver,
                    )
                }

            assertFailsWith<CancellationException> {
                chanceApplicationContainer.initializeRepository(context)
            }
            verify { driver.close() }
        }
}
