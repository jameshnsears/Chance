package com.github.jameshnsears.chance.data.importexport

import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test
import java.util.UUID

class ImportValidatorTest {
    private val fixedTime = 1724650000000L // 2024-08-26

    private fun validUuid() = UUID.randomUUID().toString()

    private fun emptyState(
        sets: List<ChanceSet> = emptyList(),
        elements: List<Element> = emptyList(),
        collections: List<ChanceCollection> = emptyList(),
        images: List<Image> = emptyList(),
        collectionSets: List<CollectionSet> = emptyList(),
        plays: List<Play> = emptyList(),
        lockedPlays: List<LockedPlay> = emptyList(),
    ) = RepositoryStateSnapshot(
        version = 1,
        epoch = fixedTime,
        settings = null,
        sets = sets,
        collections = collections,
        elements = elements,
        images = images,
        lockedPlays = lockedPlays,
        plays = plays,
        collectionSets = collectionSets,
    )

    @Test
    fun validateDuplicateUuids() =
        runTest {
            val uuid = validUuid()
            val state =
                emptyState(
                    sets =
                        listOf(
                            ChanceSet(uuid = uuid, title = "S1"),
                            ChanceSet(uuid = uuid, title = "S2"),
                        ),
                    elements =
                        listOf(
                            Element(
                                uuid = uuid,
                                setUuid = validUuid(),
                                value = 1,
                                valueOverride = 0,
                            ),
                            Element(
                                uuid = uuid,
                                setUuid = validUuid(),
                                value = 2,
                                valueOverride = 0,
                            ),
                        ),
                    collections =
                        listOf(
                            ChanceCollection(uuid = uuid, name = "C1"),
                            ChanceCollection(uuid = uuid, name = "C2"),
                        ),
                    images =
                        listOf(
                            Image(uuid = uuid, svg = null),
                            Image(uuid = uuid, svg = null),
                        ),
                    plays =
                        listOf(
                            Play(
                                uuid = uuid,
                                epoch = 1L,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = validUuid(),
                            ),
                            Play(
                                uuid = uuid,
                                epoch = 2L,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = validUuid(),
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Set.DUPLICATE_UUID))
            Assert.assertTrue(errors.contains(AppErrors.Element.DUPLICATE_UUID))
            Assert.assertTrue(errors.contains(AppErrors.Collection.DUPLICATE_UUID))
            Assert.assertTrue(errors.contains(AppErrors.Image.DUPLICATE_UUID))
            Assert.assertTrue(errors.contains(AppErrors.Play.DUPLICATE_UUID))
        }

    @Test
    fun validateSets() =
        runTest {
            val state =
                emptyState(
                    sets =
                        listOf(
                            ChanceSet(uuid = "invalid-uuid", title = "", turns = 0),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Set.INVALID_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Set.BLANK_TITLE.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Set.ELEMENT_COUNT_RANGE.format("invalid-uuid")))
        }

    @Test
    fun validateDecommissionedSetAllowsZeroTurns() {
        val set =
            ChanceSet(
                uuid = validUuid(),
                title = "Decommissioned",
                turns = 0,
                discard = true,
                recycle = false,
            )

        Assert.assertFalse(Validator.validate(set).contains(AppErrors.Set.ELEMENT_COUNT_RANGE.format(set.uuid)))
        Assert.assertTrue(
            Validator.validate(set.copy(recycle = true)).contains(AppErrors.Set.ELEMENT_COUNT_RANGE.format(set.uuid)),
        )
    }

    @Test
    fun validateElements() =
        runTest {
            val state =
                emptyState(
                    elements =
                        listOf(
                            Element(
                                uuid = "invalid-uuid",
                                setUuid = " ",
                                value = 0,
                                imageUuid = "invalid-image-uuid",
                                valueOverride = 0,
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Element.INVALID_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Element.BLANK_SET_UUID.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Element.INVALID_SET_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Element.VALUE_GT_ZERO.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Element.INVALID_IMAGE_UUID_FORMAT.format("invalid-uuid")))
        }

    @Test
    fun validateImages() =
        runTest {
            val state =
                emptyState(
                    images =
                        listOf(
                            Image(uuid = "invalid-uuid", svg = "not-an-svg"),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Image.INVALID_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Image.INVALID_SVG_FORMAT.format("invalid-uuid")))
        }

    @Test
    fun validateCollections() =
        runTest {
            val state =
                emptyState(
                    collections =
                        listOf(
                            ChanceCollection(uuid = "invalid-uuid", name = ""),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Collection.INVALID_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Collection.BLANK_NAME.format("invalid-uuid")))
        }

    @Test
    fun validatePlays() =
        runTest {
            val state =
                emptyState(
                    plays =
                        listOf(
                            Play(
                                uuid = "invalid-uuid",
                                epoch = 1L,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = " ",
                                collectionUuid = "invalid-collection-uuid",
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Play.INVALID_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Play.BLANK_ELEMENT_UUID.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Play.INVALID_ELEMENT_UUID_FORMAT.format("invalid-uuid")))
            Assert.assertTrue(errors.contains(AppErrors.Play.INVALID_COLLECTION_UUID_FORMAT.format("invalid-uuid")))
        }

    @Test
    fun validateReferentialIntegrity() =
        runTest {
            val setUuid = validUuid()
            val elementUuid = validUuid()
            val missingSetUuid = validUuid()
            val missingImageUuid = validUuid()
            val collectionUuid = validUuid()
            val missingCsCollectionUuid = validUuid()
            val missingCsSetUuid = validUuid()
            val playUuid = validUuid()
            val missingPlayElementUuid = validUuid()
            val missingPlayCollectionUuid = validUuid()

            val state =
                emptyState(
                    sets = listOf(ChanceSet(uuid = setUuid, title = "S1")),
                    elements =
                        listOf(
                            Element(
                                uuid = elementUuid,
                                setUuid = missingSetUuid,
                                value = 1,
                                imageUuid = missingImageUuid,
                                valueOverride = 0,
                            ),
                        ),
                    collections = listOf(ChanceCollection(uuid = collectionUuid, name = "C1")),
                    collectionSets =
                        listOf(
                            CollectionSet(
                                collectionUuid = missingCsCollectionUuid,
                                instances = 0,
                                setUuid = missingCsSetUuid,
                            ),
                        ),
                    plays =
                        listOf(
                            Play(
                                uuid = playUuid,
                                epoch = fixedTime,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = missingPlayElementUuid,
                                collectionUuid = missingPlayCollectionUuid,
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertEquals(
                listOf(
                    AppErrors.Element.REF_NONEXISTENT_SET.format(elementUuid, missingSetUuid),
                    AppErrors.Element.REF_NONEXISTENT_IMAGE.format(elementUuid, missingImageUuid),
                    AppErrors.Collection.REF_ZERO_SETS.format(collectionUuid),
                    AppErrors.Collection.SET_REF_NONEXISTENT_COLLECTION.format(missingCsCollectionUuid),
                    AppErrors.Collection.SET_REF_NONEXISTENT_SET.format(missingCsSetUuid),
                    AppErrors.Collection.SET_INSTANCES_RANGE.format(missingCsCollectionUuid),
                    AppErrors.Play.REF_NONEXISTENT_ELEMENT.format(playUuid, missingPlayElementUuid),
                    AppErrors.Play.REF_NONEXISTENT_COLLECTION.format(playUuid, missingPlayCollectionUuid),
                ),
                errors,
            )
        }

    @Test
    fun validateReferentialIntegrityElementImage() =
        runTest {
            val setUuid = validUuid()
            val imageUuid = validUuid()
            val elementUuid = validUuid()
            val missingImageUuid = validUuid()
            val state =
                emptyState(
                    sets = listOf(ChanceSet(uuid = setUuid, title = "S1")),
                    images = listOf(Image(uuid = imageUuid, svg = null)),
                    elements =
                        listOf(
                            Element(
                                uuid = elementUuid,
                                setUuid = setUuid,
                                value = 1,
                                imageUuid = missingImageUuid,
                                valueOverride = 0,
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(
                errors.contains(
                    AppErrors.Element.REF_NONEXISTENT_IMAGE.format(elementUuid, missingImageUuid),
                ),
            )
        }

    @Test
    fun validateCollectionSets() =
        runTest {
            val collectionUuid = validUuid()
            val state =
                emptyState(
                    collectionSets =
                        listOf(
                            CollectionSet(
                                collectionUuid = "invalid-collection-uuid",
                                setUuid = "invalid-set-uuid",
                                instances = 0,
                            ),
                            CollectionSet(
                                collectionUuid = collectionUuid,
                                setUuid = validUuid(),
                                instances = 10,
                            ),
                        ),
                )

            val errors = Validator.validate(state)

            Assert.assertTrue(
                errors.contains(AppErrors.Collection.SET_INVALID_COLLECTION_UUID.format("invalid-collection-uuid")),
            )
            Assert.assertTrue(
                errors.contains(AppErrors.Collection.SET_INVALID_SET_UUID_FORMAT.format("invalid-set-uuid")),
            )
            Assert.assertTrue(
                errors.contains(AppErrors.Collection.SET_INSTANCES_RANGE.format("invalid-collection-uuid")),
            )
            Assert.assertTrue(
                errors.contains(AppErrors.Collection.SET_INSTANCES_RANGE.format(collectionUuid)),
            )
        }

    @Test
    fun validatePlayEpochs() =
        runTest {
            val playUuid1 = validUuid()
            val playUuid2 = validUuid()
            val futureEpoch = fixedTime + (48 * 60 * 60 * 1000)
            val state =
                emptyState(
                    plays =
                        listOf(
                            Play(
                                uuid = playUuid1,
                                epoch = 0,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = validUuid(),
                            ),
                            Play(
                                uuid = playUuid2,
                                epoch = futureEpoch,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = validUuid(),
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Play.INVALID_EPOCH.format(playUuid1, 0L)))
            Assert.assertTrue(errors.contains(AppErrors.Play.FUTURE_EPOCH.format(playUuid2, futureEpoch)))
        }

    @Test
    fun validateLockedReferentialIntegrity() =
        runTest {
            val playUuid = validUuid()
            val missingPlayUuid = validUuid()
            val state =
                emptyState(
                    plays =
                        listOf(
                            Play(
                                uuid = playUuid,
                                epoch = fixedTime,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = validUuid(),
                            ),
                        ),
                    lockedPlays =
                        listOf(
                            LockedPlay(playUuid = missingPlayUuid),
                            LockedPlay(playUuid = playUuid, displayIndex = -1),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.LockedPlay.PLAY_NOT_EXIST.format(missingPlayUuid)))
            Assert.assertTrue(errors.contains(AppErrors.LockedPlay.DISPLAY_INDEX_GE_ZERO.format(playUuid)))
        }
}
