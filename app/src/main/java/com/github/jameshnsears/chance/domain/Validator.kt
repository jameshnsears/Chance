package com.github.jameshnsears.chance.domain

import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ValidationError
import com.github.jameshnsears.chance.domain.error.toValidationFailure
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.model.SvgConverter
import timber.log.Timber

object Validator {
    private val uuidRegex =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    fun isValidUuid(uuid: String): Boolean = uuidRegex.matches(uuid)

    fun validate(state: RepositoryStateSnapshot): List<ValidationError> = RepositoryStateSnapshotValidator.validate(state)

    fun validate(set: ChanceSet): List<ValidationError> =
        buildList {
            if (!isValidUuid(set.uuid)) {
                add(AppErrors.Set.INVALID_UUID_FORMAT.format(set.uuid))
            }
            if (set.title.isBlank()) {
                add(AppErrors.Set.BLANK_TITLE.format(set.uuid))
            }
            val isDecommissioned = set.discard && !set.recycle && set.turns == 0
            if (!isDecommissioned && set.turns !in AppConfig.MIN_SET_TURNS..AppConfig.MAX_SET_TURNS) {
                add(AppErrors.Set.ELEMENT_COUNT_RANGE.format(set.uuid))
            }
            if (
                set.modifyScoreValue != null &&
                set.modifyScoreValue !in AppConfig.MIN_MODIFY_SCORE_VALUE..AppConfig.MAX_MODIFY_SCORE_VALUE
            ) {
                add(AppErrors.Set.MODIFY_SCORE_VALUE_RANGE.format(set.uuid))
            }
            if (set.displayIndex < 0) add(AppErrors.Set.DISPLAY_INDEX_GE_ZERO.format(set.uuid))
        }

    fun validate(
        set: ChanceSet,
        elements: List<Element>,
    ): Result<Unit>? {
        val setErrors = validate(set)
        return setErrors.toValidationFailure("Set validation failed for uuid=${set.uuid}")
            ?: elements
                .asSequence()
                .map { element ->
                    validate(element)
                        .toValidationFailure<Unit>("Element validation failed for uuid=${element.uuid}")
                }.firstOrNull { it != null }
    }

    fun validate(
        collection: ChanceCollection,
        collectionSets: List<CollectionSet>,
    ): Result<Unit>? {
        val collectionErrors = validate(collection)
        return collectionErrors.toValidationFailure("Collection validation failed for uuid=${collection.uuid}")
            ?: collectionSets
                .asSequence()
                .map { collectionSet ->
                    validate(collectionSet)
                        .toValidationFailure<Unit>("CollectionSet validation failed for collectionUuid=${collectionSet.collectionUuid}")
                }.firstOrNull { it != null }
    }

    fun validate(element: Element): List<ValidationError> =
        buildList {
            if (!isValidUuid(element.uuid)) {
                add(AppErrors.Element.INVALID_UUID_FORMAT.format(element.uuid))
            }
            if (!isValidUuid(element.setUuid)) {
                add(AppErrors.Element.INVALID_SET_UUID_FORMAT.format(element.uuid))
            }
            element.imageUuid?.let {
                if (!isValidUuid(it)) {
                    add(AppErrors.Element.INVALID_IMAGE_UUID_FORMAT.format(element.uuid))
                }
            }
            if (element.setUuid.isBlank()) {
                add(AppErrors.Element.BLANK_SET_UUID.format(element.uuid))
            }
            if (element.value <= 0) add(AppErrors.Element.VALUE_GT_ZERO.format(element.uuid))
            if (element.valueOverride !in AppConfig.MIN_ELEMENT_VALUE_OVERRIDE..AppConfig.MAX_ELEMENT_VALUE_OVERRIDE) {
                add(AppErrors.Element.VALUE_OVERRIDE_RANGE.format(element.uuid))
            }
        }

    fun validate(settings: Settings): List<ValidationError> =
        buildList {
            if (settings.resize <= AppConfig.MIN_RESIZE) {
                add(AppErrors.Setting.RESIZE_GT_ZERO)
            }
        }

    fun validate(collection: ChanceCollection): List<ValidationError> =
        buildList {
            if (!isValidUuid(collection.uuid)) {
                add(AppErrors.Collection.INVALID_UUID_FORMAT.format(collection.uuid))
            }
            if (collection.name.isBlank()) {
                add(AppErrors.Collection.BLANK_NAME.format(collection.uuid))
            }
            if (collection.displayIndex < 0) add(AppErrors.Collection.DISPLAY_INDEX_GE_ZERO.format(collection.uuid))
        }

    fun validate(collectionSet: CollectionSet): List<ValidationError> =
        buildList {
            if (!isValidUuid(collectionSet.collectionUuid)) {
                add(AppErrors.Collection.SET_INVALID_COLLECTION_UUID.format(collectionSet.collectionUuid))
            }
            if (!isValidUuid(collectionSet.setUuid)) {
                add(AppErrors.Collection.SET_INVALID_SET_UUID_FORMAT.format(collectionSet.setUuid))
            }
            if (collectionSet.instances !in AppConfig.MIN_COLLECTION_SET_INSTANCES..AppConfig.MAX_COLLECTION_SET_INSTANCES) {
                add(AppErrors.Collection.SET_INSTANCES_RANGE.format(collectionSet.collectionUuid))
            }
        }

    fun validate(
        play: Play,
        epoch: Long = System.currentTimeMillis(),
    ): List<ValidationError> =
        buildList {
            if (!isValidUuid(play.uuid)) {
                add(AppErrors.Play.INVALID_UUID_FORMAT.format(play.uuid))
            }
            if (!isValidUuid(play.elementUuid)) {
                add(AppErrors.Play.INVALID_ELEMENT_UUID_FORMAT.format(play.uuid))
            }
            play.collectionUuid?.let {
                if (!isValidUuid(it)) {
                    add(AppErrors.Play.INVALID_COLLECTION_UUID_FORMAT.format(play.uuid))
                }
            }
            if (play.elementUuid.isBlank()) {
                add(AppErrors.Play.BLANK_ELEMENT_UUID.format(play.uuid))
            }

            val maxFutureEpoch = epoch + AppConfig.MAX_FUTURE_PLAY_EPOCH_SKEW_MS
            if (play.epoch <= 0) {
                add(AppErrors.Play.INVALID_EPOCH.format(play.uuid, play.epoch))
            } else if (play.epoch > maxFutureEpoch) {
                add(AppErrors.Play.FUTURE_EPOCH.format(play.uuid, play.epoch))
            }
            if (play.turnIndex < 0) add(AppErrors.Play.TURN_INDEX_GE_ZERO.format(play.uuid))
            if (play.explodeIndex < 0) add(AppErrors.Play.EXPLODE_INDEX_GE_ZERO.format(play.uuid))
        }

    fun validate(plays: List<Play>): List<ValidationError> = plays.flatMap { validate(it) }

    fun validateLocked(playUuid: String): List<ValidationError> =
        buildList {
            if (!isValidUuid(playUuid)) {
                add(AppErrors.LockedPlay.INVALID_UUID_FORMAT.format(playUuid))
            }
            if (playUuid.isBlank()) {
                add(AppErrors.LockedPlay.BLANK_ENTRY)
            }
        }

    fun validate(lockedPlay: LockedPlay): List<ValidationError> =
        buildList {
            addAll(validateLocked(lockedPlay.playUuid))
            if (lockedPlay.displayIndex != null && lockedPlay.displayIndex < 0) {
                add(AppErrors.LockedPlay.DISPLAY_INDEX_GE_ZERO.format(lockedPlay.playUuid))
            }
        }

    fun validate(image: Image): List<ValidationError> =
        buildList {
            if (!isValidUuid(image.uuid)) {
                add(AppErrors.Image.INVALID_UUID_FORMAT.format(image.uuid))
            }
            image.svg?.let { svg ->
                if (!SvgConverter.isSvg(svg) || svg.length > SvgConverter.MAX_SVG_LENGTH) {
                    add(AppErrors.Image.INVALID_SVG_FORMAT.format(image.uuid))
                }
            }
        }

    private object RepositoryStateSnapshotValidator {
        fun validate(state: RepositoryStateSnapshot): List<ValidationError> {
            val setUuids = state.sets.map { it.uuid }.toSet()
            val elementUuids = state.elements.map { it.uuid }.toSet()
            val imageUuids = state.images.map { it.uuid }.toSet()
            val collectionUuids = state.collections.map { it.uuid }.toSet()
            val playUuids = state.plays.map { it.uuid }.toSet()

            val errors =
                buildList {
                    state.settings?.let { addAll(validate(it)) }
                    addAll(validateSets(state.sets, setUuids, state.elements.groupBy { it.setUuid }))
                    addAll(validateElements(state.elements, elementUuids, setUuids, imageUuids))
                    addAll(validateImages(state.images, imageUuids))
                    addAll(validateCollections(state.collections, state.collectionSets, collectionUuids, setUuids))
                    addAll(validatePlays(state.plays, playUuids, elementUuids, collectionUuids, state.epoch))
                    addAll(validateLockedPlays(state.lockedPlays, playUuids))
                }

            if (errors.isEmpty()) {
                Timber.d("Import validation passed")
            } else {
                Timber.e("Import validation failed: %s", errors)
            }
            return errors
        }

        private fun validateSets(
            sets: List<ChanceSet>,
            setUuids: Set<String>,
            elementsBySetUuid: Map<String, List<Element>>,
        ): List<ValidationError> =
            buildList {
                if (setUuids.size != sets.size) add(AppErrors.Set.DUPLICATE_UUID)
                sets.forEach { set ->
                    addAll(validate(set))
                    set.explodeValue?.let { explodeValue ->
                        if (elementsBySetUuid[set.uuid].orEmpty().none { it.valueOverride == explodeValue }) {
                            add(AppErrors.Set.EXPLODE_VALUE_NOT_ELEMENT_SCORE_VALUE.format(set.uuid, explodeValue))
                        }
                    }
                }
            }

        private fun validateElements(
            elements: List<Element>,
            elementUuids: Set<String>,
            setUuids: Set<String>,
            imageUuids: Set<String>,
        ): List<ValidationError> =
            buildList {
                if (elementUuids.size != elements.size) add(AppErrors.Element.DUPLICATE_UUID)
                elements.forEach { element ->
                    addAll(validate(element))
                    if (element.setUuid !in setUuids) {
                        add(AppErrors.Element.REF_NONEXISTENT_SET.format(element.uuid, element.setUuid))
                    }
                    element.imageUuid?.let {
                        if (it !in imageUuids) {
                            add(AppErrors.Element.REF_NONEXISTENT_IMAGE.format(element.uuid, it))
                        }
                    }
                }
            }

        private fun validateImages(
            images: List<Image>,
            imageUuids: Set<String>,
        ): List<ValidationError> =
            buildList {
                if (imageUuids.size != images.size) add(AppErrors.Image.DUPLICATE_UUID)
                images.forEach { addAll(validate(it)) }
            }

        private fun validateCollections(
            collections: List<ChanceCollection>,
            collectionSets: List<CollectionSet>,
            collectionUuids: Set<String>,
            setUuids: Set<String>,
        ): List<ValidationError> =
            buildList {
                if (collectionUuids.size != collections.size) add(AppErrors.Collection.DUPLICATE_UUID)
                val collectionSetCollectionUuids = collectionSets.map { it.collectionUuid }.toSet()
                collections.forEach { collection ->
                    if (collection.uuid !in collectionSetCollectionUuids) {
                        add(AppErrors.Collection.REF_ZERO_SETS.format(collection.uuid))
                    }
                }
                val seenCompositeKeys = mutableSetOf<Pair<String, String>>()
                collectionSets.forEach { collectionSet ->
                    val key = collectionSet.collectionUuid to collectionSet.setUuid
                    if (!seenCompositeKeys.add(key)) {
                        add(AppErrors.Collection.SET_DUPLICATE_COMPOSITE_KEY.format(key.first, key.second))
                    }

                    if (collectionSet.collectionUuid !in collectionUuids) {
                        add(AppErrors.Collection.SET_REF_NONEXISTENT_COLLECTION.format(collectionSet.collectionUuid))
                    }
                    if (collectionSet.setUuid !in setUuids) {
                        add(AppErrors.Collection.SET_REF_NONEXISTENT_SET.format(collectionSet.setUuid))
                    }
                }
                collections.forEach { addAll(validate(it)) }
                collectionSets.forEach { addAll(validate(it)) }
            }

        private fun validatePlays(
            plays: List<Play>,
            playUuids: Set<String>,
            elementUuids: Set<String>,
            collectionUuids: Set<String>,
            epoch: Long?,
        ): List<ValidationError> =
            buildList {
                if (playUuids.size != plays.size) add(AppErrors.Play.DUPLICATE_UUID)
                plays.forEach { play ->
                    addAll(validate(play, epoch ?: System.currentTimeMillis()))
                    if (play.elementUuid !in elementUuids) {
                        add(AppErrors.Play.REF_NONEXISTENT_ELEMENT.format(play.uuid, play.elementUuid))
                    }
                    play.collectionUuid?.let {
                        if (it !in collectionUuids) {
                            add(AppErrors.Play.REF_NONEXISTENT_COLLECTION.format(play.uuid, it))
                        }
                    }
                }
            }

        private fun validateLockedPlays(
            lockedPlays: List<LockedPlay>,
            playUuids: Set<String>,
        ): List<ValidationError> =
            buildList {
                lockedPlays.forEach { lockedPlay ->
                    addAll(validate(lockedPlay))
                    if (lockedPlay.playUuid !in playUuids) {
                        add(AppErrors.LockedPlay.PLAY_NOT_EXIST.format(lockedPlay.playUuid))
                    }
                }
            }
    }
}
