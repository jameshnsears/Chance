package com.github.jameshnsears.chance.domain

import com.github.jameshnsears.chance.domain.model.Settings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsDefaultsTest {
    @Test
    fun defaultSettingsValuesMatchCanonicalConfiguration() {
        val defaultSettings = Settings()

        assertTrue(
            defaultSettings.elementScore,
            "elementScore must default to true (SQL: DEFAULT 1)",
        )
        assertTrue(
            defaultSettings.elementSVG,
            "elementSVG must default to true (SQL: DEFAULT 1)",
        )

        assertEquals(false, defaultSettings.playIndexTime, "playIndexTime must default to false")
        assertTrue(
            defaultSettings.total,
            "total must default to true (SQL: DEFAULT 1)",
        )
        assertEquals(false, defaultSettings.setTitle, "setTitle must default to false")
        assertEquals(false, defaultSettings.rules, "rules must default to false")
        assertEquals(
            false,
            defaultSettings.elementDescription,
            "elementDescription must default to false",
        )
        assertEquals(false, defaultSettings.shuffleSets, "shuffleSets must default to false")
        assertEquals(false, defaultSettings.totalTTS, "totalTTS must default to false")
        assertEquals(false, defaultSettings.collectionTitle, "collectionTitle must default to false")
        assertEquals(false, defaultSettings.history, "history must default to false")

        assertEquals(2.0f, defaultSettings.resize, "resize must default to 2.0f (SQL: DEFAULT 2.0)")

        assertEquals(1, defaultSettings.id, "id must default to 1")
    }
}
