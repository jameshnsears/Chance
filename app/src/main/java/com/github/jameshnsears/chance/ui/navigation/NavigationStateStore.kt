package com.github.jameshnsears.chance.ui.navigation

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

private const val NAVIGATION_STATE_VERSION = 1

private val navigationStateJson =
    Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

private val navigationStatePreferenceKey = stringPreferencesKey("navigation_state")

private val Context.navigationDataStore by
    preferencesDataStore(
        name = "navigation_state",
        corruptionHandler =
            ReplaceFileCorruptionHandler { exception ->
                Timber.e(exception, "Navigation DataStore is corrupt; resetting its contents")
                emptyPreferences()
            },
    )

class NavigationStateStore internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.applicationContext.navigationDataStore)

    suspend fun restore(topLevelRoutes: Set<NavKey>): NavigationStateSnapshot? {
        val persisted = dataStore.data.first()[navigationStatePreferenceKey] ?: return null
        val restored = NavigationStateSnapshotCodec.decode(persisted, topLevelRoutes)

        if (restored == null) {
            Timber.w("Discarding invalid or outdated persisted navigation state")
            dataStore.edit { preferences -> preferences.remove(navigationStatePreferenceKey) }
        }
        return restored
    }

    suspend fun save(snapshot: NavigationStateSnapshot) {
        val serialized = NavigationStateSnapshotCodec.encode(snapshot)
        dataStore.edit { preferences ->
            if (preferences[navigationStatePreferenceKey] != serialized) {
                preferences[navigationStatePreferenceKey] = serialized
            }
        }
    }
}

internal object NavigationStateSnapshotCodec {
    fun encode(snapshot: NavigationStateSnapshot): String {
        val serializedStacks =
            snapshot.backStacks
                .entries
                .sortedBy { keySortValue(it.key) }
                .map { (topLevelRoute, routes) ->
                    require(routes.firstOrNull() == topLevelRoute) {
                        "A navigation back stack must begin with its top-level route"
                    }
                    PersistedNavigationStack(
                        topLevelRoute = asChanceNavKey(topLevelRoute),
                        routes = routes.map(::asChanceNavKey),
                    )
                }

        return navigationStateJson.encodeToString(
            PersistedNavigationState(
                version = NAVIGATION_STATE_VERSION,
                topLevelRoute = asChanceNavKey(snapshot.topLevelRoute),
                backStacks = serializedStacks,
            ),
        )
    }

    fun decode(
        value: String,
        topLevelRoutes: Set<NavKey>,
    ): NavigationStateSnapshot? =
        try {
            decodeModern(value, topLevelRoutes)
                ?: decodeLegacy(value, topLevelRoutes)
        } catch (exception: SerializationException) {
            Timber.w(exception, "Unable to decode persisted navigation state")
            null
        }

    private fun decodeModern(
        value: String,
        topLevelRoutes: Set<NavKey>,
    ): NavigationStateSnapshot? =
        try {
            val persisted = navigationStateJson.decodeFromString<PersistedNavigationState>(value)
            if (persisted.version != NAVIGATION_STATE_VERSION) return null

            val decodedStacks = decodeStacks(persisted.backStacks, topLevelRoutes)
            val selectedTopLevelRoute = persisted.topLevelRoute

            if (decodedStacks == null || selectedTopLevelRoute !in topLevelRoutes) return null

            val completeStacks =
                topLevelRoutes.associateWith { topLevelRoute ->
                    decodedStacks[topLevelRoute] ?: listOf(topLevelRoute)
                }
            NavigationStateSnapshot(selectedTopLevelRoute, completeStacks)
        } catch (exception: SerializationException) {
            Timber.w(exception, "Unable to decode persisted navigation state")
            null
        }

    private fun decodeLegacy(
        value: String,
        topLevelRoutes: Set<NavKey>,
    ): NavigationStateSnapshot? {
        val persisted =
            try {
                navigationStateJson.decodeFromString<LegacyPersistedNavigationState>(value)
            } catch (exception: SerializationException) {
                Timber.w(exception, "Unable to decode legacy navigation state")
                return null
            }

        if (persisted.version != NAVIGATION_STATE_VERSION) return null

        val decodedStacks = decodeLegacyStacks(persisted.backStacks, topLevelRoutes)
        val selectedTopLevelRoute =
            try {
                deserializeKey(persisted.topLevelRoute)
            } catch (exception: SerializationException) {
                Timber.w(exception, "Unable to decode legacy navigation route")
                null
            }

        if (decodedStacks == null || selectedTopLevelRoute == null || selectedTopLevelRoute !in topLevelRoutes) return null

        val completeStacks =
            topLevelRoutes.associateWith { topLevelRoute ->
                decodedStacks[topLevelRoute] ?: listOf(topLevelRoute)
            }
        return NavigationStateSnapshot(selectedTopLevelRoute, completeStacks)
    }

    private fun decodeLegacyStacks(
        backStacks: List<LegacyPersistedNavigationStack>,
        topLevelRoutes: Set<NavKey>,
    ): Map<NavKey, List<NavKey>>? {
        val decodedStacks = mutableMapOf<NavKey, List<NavKey>>()
        for ((persistedTopLevelRoute, persistedRoutes) in backStacks) {
            val topLevelRoute = deserializeKey(persistedTopLevelRoute)
            if (topLevelRoute !in topLevelRoutes) continue

            val routes = persistedRoutes.map(::deserializeKey)
            if (routes.firstOrNull() != topLevelRoute || decodedStacks.put(topLevelRoute, routes) != null) {
                return null
            }
        }
        return decodedStacks
    }

    private fun decodeStacks(
        stacks: List<PersistedNavigationStack>,
        topLevelRoutes: Set<NavKey>,
    ): Map<NavKey, List<NavKey>>? {
        val decodedStacks = mutableMapOf<NavKey, List<NavKey>>()
        stacks.forEach { stack ->
            val topLevelRoute = stack.topLevelRoute
            if (topLevelRoute !in topLevelRoutes) return@forEach

            val routes = stack.routes
            if (routes.firstOrNull() != topLevelRoute || decodedStacks.put(topLevelRoute, routes) != null) {
                return null
            }
        }
        return decodedStacks
    }

    private fun asChanceNavKey(key: NavKey): ChanceNavKey =
        key as? ChanceNavKey ?: throw IllegalArgumentException("Navigation state routes must implement ChanceNavKey")

    private fun keySortValue(key: NavKey): String = navigationStateJson.encodeToString(asChanceNavKey(key))

    private fun deserializeKey(value: String): NavKey = navigationStateJson.decodeFromString(NavKeySerializer(), value)
}

@Serializable
private data class PersistedNavigationState(
    val version: Int,
    val topLevelRoute: ChanceNavKey,
    val backStacks: List<PersistedNavigationStack>,
)

@Serializable
private data class PersistedNavigationStack(
    val topLevelRoute: ChanceNavKey,
    val routes: List<ChanceNavKey>,
)

@Serializable
private data class LegacyPersistedNavigationState(
    val version: Int,
    val topLevelRoute: String,
    val backStacks: List<LegacyPersistedNavigationStack>,
)

@Serializable
private data class LegacyPersistedNavigationStack(
    val topLevelRoute: String,
    val routes: List<String>,
)
