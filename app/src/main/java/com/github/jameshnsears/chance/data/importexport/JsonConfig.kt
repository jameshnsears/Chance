package com.github.jameshnsears.chance.data.importexport

import kotlinx.serialization.json.Json

object JsonConfig {
    val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
            coerceInputValues = false
        }
}
