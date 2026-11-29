package com.github.jameshnsears.chance.data.repository

import android.content.Context
import android.content.res.AssetManager
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Test
import kotlin.test.assertFailsWith

class RepositoryStateImporterTest {
    @Test
    fun importMalformedAssetThrows() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val assetManager = mockk<AssetManager>()
            every { context.assets } returns assetManager
            every { assetManager.open("malformed.json") } returns "invalid json".byteInputStream()

            val components = RepositoryFactory.buildPreview()
            val importer = RepositoryStateImporter(components.repositoryStateStore)

            assertFailsWith<SerializationException> {
                importer.import(context, "malformed.json", AppErrors.Log.LOAD_SQL_STATE_FAILED.toString())
            }
        }

    @Test
    fun importPropagatesCancellation() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val assetManager = mockk<AssetManager>()
            every { context.assets } returns assetManager
            every { assetManager.open("cancelled.json") } throws CancellationException("cancelled")

            val components = RepositoryFactory.buildPreview()
            val importer = RepositoryStateImporter(components.repositoryStateStore)

            assertFailsWith<CancellationException> {
                importer.import(context, "cancelled.json", "error")
            }
        }

    @Test
    fun importWithUnknownKeys() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val assetManager = mockk<AssetManager>()
            every { context.assets } returns assetManager

            val jsonWithUnknownKey =
                """
                {
                    "version": 1,
                    "unknown_key": "some value",
                    "settings": null,
                    "sets": [],
                    "collections": [],
                    "elements": [],
                    "images": [],
                    "locked": [],
                    "plays": [],
                    "collectionSets": []
                }
                """.trimIndent()

            every { assetManager.open("valid.json") } returns jsonWithUnknownKey.byteInputStream()

            val components = RepositoryFactory.buildPreview()
            val importer = RepositoryStateImporter(components.repositoryStateStore)

            importer.import(context, "valid.json", AppErrors.Log.LOAD_SQL_STATE_FAILED.toString())
        }

    @Test
    fun importIfEmptyRestoresWhenNotDone() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val assetManager = mockk<AssetManager>()
            every { context.assets } returns assetManager
            every { assetManager.open("valid.json") } returns
                """
                {
                    "version": 1,
                    "settings": null,
                    "sets": [],
                    "collections": [],
                    "elements": [],
                    "images": [],
                    "locked": [],
                    "plays": [],
                    "collectionSets": []
                }
                """.trimIndent().byteInputStream()

            val components = RepositoryFactory.buildPreview()
            val importer = RepositoryStateImporter(components.repositoryStateStore)

            importer.importIfEmpty(context, "valid.json", "error")
        }

    @Test
    fun importIfEmptyFailsWhenStoreCheckFails() =
        runTest {
            val context = mockk<Context>(relaxed = true)
            val store = mockk<RepositoryStateStore>()
            coEvery { store.hasInitialImportDone() } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(ChanceError.dataOperation(RuntimeException("database read failed"))),
                )

            val importer = RepositoryStateImporter(store)

            assertFailsWith<RuntimeException> {
                importer.importIfEmpty(context, "valid.json", "error")
            }
        }
}
