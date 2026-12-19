package com.github.jameshnsears.chance.domain.importexport

import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

class SnapshotLimitExceededException(
    val collectionName: String,
    val actualCount: Int,
    val maximumCount: Int,
) : IllegalArgumentException("$collectionName count $actualCount exceeds maximum $maximumCount")

@Suppress("MagicNumber")
@Serializable
data class RepositoryStateSnapshot(
    val version: Int = CURRENT_VERSION,
    @Transient
    val epoch: Long? = null,
    val settings: Settings? = null,
    val sets: List<ChanceSet> = emptyList(),
    val elements: List<Element> = emptyList(),
    val images: List<Image> = emptyList(),
    val collections: List<ChanceCollection> = emptyList(),
    val collectionSets: List<CollectionSet> = emptyList(),
    val plays: List<Play> = emptyList(),
    @SerialName("locked")
    val lockedPlays: List<LockedPlay> = emptyList(),
) {
    init {
        val counts =
            listOf(
                Triple("sets", sets.size, MAX_SETS),
                Triple("collections", collections.size, MAX_COLLECTIONS),
                Triple("elements", elements.size, MAX_ELEMENTS),
                Triple("images", images.size, MAX_IMAGES),
                Triple("locked plays", lockedPlays.size, MAX_LOCKED),
                Triple("plays", plays.size, MAX_PLAYS),
                Triple("collection sets", collectionSets.size, MAX_COLLECTION_SETS),
            )
        counts.firstOrNull { (_, size, max) -> size > max }?.let { (name, size, max) ->
            throw SnapshotLimitExceededException(name, size, max)
        }
    }

    companion object {
        const val CURRENT_VERSION = 1
        const val MAX_SETS = AppConfig.MAX_SNAPSHOT_SETS
        const val MAX_COLLECTIONS = AppConfig.MAX_SNAPSHOT_COLLECTIONS
        const val MAX_ELEMENTS = AppConfig.MAX_SNAPSHOT_ELEMENTS
        const val MAX_IMAGES = AppConfig.MAX_SNAPSHOT_IMAGES
        const val MAX_LOCKED = AppConfig.MAX_SNAPSHOT_LOCKED_PLAYS
        const val MAX_PLAYS = AppConfig.MAX_SNAPSHOT_PLAYS
        const val MAX_COLLECTION_SETS = AppConfig.MAX_SNAPSHOT_COLLECTION_SETS
    }
}
