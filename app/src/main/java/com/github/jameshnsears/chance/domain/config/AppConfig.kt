package com.github.jameshnsears.chance.domain.config

object AppConfig {
    const val STATE_FLOW_SUBSCRIBE_TIMEOUT_MS = 5_000L
    const val REPOSITORY_INITIALIZATION_TIMEOUT_MS = 10_000L
    const val MAX_SIZE = 100L * 1024L * 1024L // 100 MB

    const val MIN_SET_TURNS = 1
    const val MAX_SET_TURNS = 1000
    const val MIN_SET_ELEMENT_COUNT = 1
    const val MAX_SET_ELEMENT_COUNT = 1000

    const val MIN_ELEMENT_VALUE_OVERRIDE = -1000
    const val MAX_ELEMENT_VALUE_OVERRIDE = 1000
    const val MIN_MODIFY_SCORE_VALUE = -1000
    const val MAX_MODIFY_SCORE_VALUE = 1000

    const val MAX_FUTURE_PLAY_EPOCH_SKEW_MS = 24L * 60L * 60L * 1000L

    const val MIN_COLLECTION_SET_INSTANCES = 1
    const val MAX_COLLECTION_SET_INSTANCES = 9

    const val MIN_RESIZE = 0f

    const val MAX_SNAPSHOT_SETS = 1000
    const val MAX_SNAPSHOT_COLLECTIONS = 1000
    const val MAX_SNAPSHOT_ELEMENTS = 10000
    const val MAX_SNAPSHOT_IMAGES = 1000
    const val MAX_SNAPSHOT_LOCKED_PLAYS = 10000
    const val MAX_SNAPSHOT_PLAYS = 10000
    const val MAX_SNAPSHOT_COLLECTION_SETS = 1000
}
