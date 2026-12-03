package com.github.jameshnsears.chance.data.importexport

import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import org.junit.Assert
import org.junit.Test
import java.util.UUID

class ImportValidatorConstraintsTest {
    private fun validUuid() = UUID.randomUUID().toString()

    private fun baseState() =
        RepositoryStateSnapshot(
            version = 1,
            epoch = 1724650000000L,
            settings = null,
            sets = emptyList(),
            collections = emptyList(),
            elements = emptyList(),
            images = emptyList(),
            lockedPlays = emptyList(),
            plays = emptyList(),
            collectionSets = emptyList(),
        )

    @Test
    fun validateSettingsResize() =
        runTest {
            val state =
                baseState().copy(
                    settings = Settings(resize = 0f),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Setting.RESIZE_GT_ZERO))
        }

    @Test
    fun validateSetDisplayIndex() =
        runTest {
            val uuid = validUuid()
            val state =
                baseState().copy(
                    sets =
                        listOf(
                            ChanceSet(uuid = uuid, title = "S1", displayIndex = -1),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Set.DISPLAY_INDEX_GE_ZERO.format(uuid)))
        }

    @Test
    fun validateSetModifyScoreValueRange() =
        runTest {
            val uuid = validUuid()
            val outOfRangeValues =
                listOf(
                    AppConfig.MIN_MODIFY_SCORE_VALUE - 1,
                    AppConfig.MAX_MODIFY_SCORE_VALUE + 1,
                )

            outOfRangeValues.forEach { value ->
                val state =
                    baseState().copy(
                        sets = listOf(ChanceSet(uuid = uuid, title = "S1", modifyScoreValue = value)),
                    )

                Assert.assertTrue(
                    Validator.validate(state).contains(AppErrors.Set.MODIFY_SCORE_VALUE_RANGE.format(uuid)),
                )
            }
        }

    @Test
    fun validateElementValueOverrideRange() =
        runTest {
            val setUuid = validUuid()
            val elementUuid = validUuid()
            val outOfRangeValues =
                listOf(
                    AppConfig.MIN_ELEMENT_VALUE_OVERRIDE - 1,
                    AppConfig.MAX_ELEMENT_VALUE_OVERRIDE + 1,
                )

            outOfRangeValues.forEach { value ->
                val state =
                    baseState().copy(
                        sets = listOf(ChanceSet(uuid = setUuid, title = "S1")),
                        elements =
                            listOf(
                                Element(
                                    uuid = elementUuid,
                                    setUuid = setUuid,
                                    value = 1,
                                    valueOverride = value,
                                ),
                            ),
                    )

                Assert.assertTrue(
                    Validator.validate(state).contains(
                        AppErrors.Element.VALUE_OVERRIDE_RANGE.format(elementUuid),
                    ),
                )
            }
        }

    @Test
    fun validateScoreValueRangesAcceptBoundaryValues() =
        runTest {
            val setUuids = listOf(validUuid(), validUuid())
            val state =
                baseState().copy(
                    sets =
                        listOf(
                            ChanceSet(
                                uuid = setUuids[0],
                                title = "Minimum",
                                modifyScoreValue = AppConfig.MIN_MODIFY_SCORE_VALUE,
                            ),
                            ChanceSet(
                                uuid = setUuids[1],
                                title = "Maximum",
                                modifyScoreValue = AppConfig.MAX_MODIFY_SCORE_VALUE,
                            ),
                        ),
                    elements =
                        listOf(
                            Element(
                                uuid = validUuid(),
                                setUuid = setUuids[0],
                                value = 1,
                                valueOverride = AppConfig.MIN_ELEMENT_VALUE_OVERRIDE,
                            ),
                            Element(
                                uuid = validUuid(),
                                setUuid = setUuids[1],
                                value = 1,
                                valueOverride = AppConfig.MAX_ELEMENT_VALUE_OVERRIDE,
                            ),
                        ),
                )

            Assert.assertTrue(Validator.validate(state).isEmpty())
        }

    @Test
    fun validateSetExplodeValueMustMatchElementScoreValue() =
        runTest {
            val setUuid = validUuid()
            val otherSetUuid = validUuid()
            val state =
                baseState().copy(
                    sets =
                        listOf(
                            ChanceSet(uuid = setUuid, title = "S1", explodeValue = 0),
                            ChanceSet(uuid = otherSetUuid, title = "S2"),
                        ),
                    elements =
                        listOf(
                            Element(
                                uuid = validUuid(),
                                setUuid = setUuid,
                                value = 1,
                                valueOverride = 5,
                            ),
                            Element(
                                uuid = validUuid(),
                                setUuid = otherSetUuid,
                                value = 1,
                                valueOverride = 0,
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Set.EXPLODE_VALUE_NOT_ELEMENT_SCORE_VALUE.format(setUuid, 0)))
        }

    @Test
    fun validateSetExplodeValueAcceptsAnElementScoreValue() =
        runTest {
            val setUuid = validUuid()
            val state =
                baseState().copy(
                    sets =
                        listOf(
                            ChanceSet(uuid = setUuid, title = "S1", explodeValue = 5),
                        ),
                    elements =
                        listOf(
                            Element(
                                uuid = validUuid(),
                                setUuid = setUuid,
                                value = 1,
                                valueOverride = 5,
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertFalse(errors.contains(AppErrors.Set.EXPLODE_VALUE_NOT_ELEMENT_SCORE_VALUE.format(setUuid, 5)))
        }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun exampleRepositoryStateHasValidExplodeTargetValues() =
        runTest {
            val input =
                checkNotNull(javaClass.classLoader?.getResourceAsStream("sql-repository-state.json"))
            val snapshot = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(input)

            Assert.assertFalse(
                Validator
                    .validate(snapshot)
                    .any { it.key == AppErrors.Set.EXPLODE_VALUE_NOT_ELEMENT_SCORE_VALUE.key },
            )
        }

    @Test
    fun validateCollectionDisplayIndex() =
        runTest {
            val uuid = validUuid()
            val state =
                baseState().copy(
                    collections =
                        listOf(
                            ChanceCollection(uuid = uuid, name = "C1", displayIndex = -1),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Collection.DISPLAY_INDEX_GE_ZERO.format(uuid)))
        }

    @Test
    fun validatePlayIndexes() =
        runTest {
            val uuid = validUuid()
            val state =
                baseState().copy(
                    plays =
                        listOf(
                            Play(
                                uuid = uuid,
                                epoch = 1L,
                                turnIndex = -1,
                                explodeIndex = -1,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = validUuid(),
                            ),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(errors.contains(AppErrors.Play.TURN_INDEX_GE_ZERO.format(uuid)))
            Assert.assertTrue(errors.contains(AppErrors.Play.EXPLODE_INDEX_GE_ZERO.format(uuid)))
        }

    @Test
    fun validateCollectionSetDuplicateCompositeKey() =
        runTest {
            val collectionUuid = validUuid()
            val setUuid = validUuid()
            val state =
                baseState().copy(
                    collectionSets =
                        listOf(
                            CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 1),
                            CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 2),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(
                errors.contains(
                    AppErrors.Collection.SET_DUPLICATE_COMPOSITE_KEY.format(collectionUuid, setUuid),
                ),
            )
        }

    @Test
    fun validateCollectionRefZeroSets() =
        runTest {
            val collectionUuid = validUuid()
            val state =
                baseState().copy(
                    collections =
                        listOf(
                            ChanceCollection(uuid = collectionUuid, name = "C1"),
                        ),
                )

            val errors = Validator.validate(state)
            Assert.assertTrue(
                errors.contains(
                    AppErrors.Collection.REF_ZERO_SETS.format(collectionUuid),
                ),
            )
        }
}
