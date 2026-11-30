package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaySettingsScreenTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var settingsRepository: SettingsRepository

    @Test
    fun updatesSettingsAndRetainsThemAcrossDismissal() {
        val repository =
            RepositoryFactory.buildPreview(
                initialSettings = Settings(total = true, totalTTS = true),
            )
        settingsRepository = repository.settingsRepository
        val viewModel =
            ViewModelProvider(
                composeTestRule.activity,
                PlaySettingsViewModel.Factory(settingsRepository),
            )[PlaySettingsViewModel::class.java]

        composeTestRule.setContent {
            ChanceTheme {
                var isSettingsVisible by remember { mutableStateOf(true) }
                if (isSettingsVisible) {
                    PlaySettings(
                        settingsRepository = settingsRepository,
                        playSettingsViewModel = viewModel,
                        onDismiss = { isSettingsVisible = false },
                    )
                } else {
                    Button(onClick = { isSettingsVisible = true }) {
                        Text(OPEN_SETTINGS)
                    }
                }
            }
        }

        waitForSettings()
        scoreSwitch().assertIsOn()
        scoreTtsSwitch().assertIsOn().assertIsEnabled()

        scoreSwitch().performClick()
        waitForSettings { !it.total && it.totalTTS }
        scoreSwitch().assertIsOff()
        scoreTtsSwitch().assertIsNotEnabled().assertIsOn()

        scoreTtsSwitch().performTouchInput { click() }
        scoreTtsSwitch().assertIsOn()
        assertTrue(readSettings().totalTTS)

        scoreSwitch().performClick()
        waitForSettings { it.total && it.totalTTS }
        scoreSwitch().assertIsOn()
        scoreTtsSwitch().assertIsEnabled().assertIsOn()

        historySwitch().performClick()
        waitForSettings { it.history }
        historySwitch().assertIsOn()

        shuffleSwitch().performClick()
        waitForSettings { it.shuffleSets }
        shuffleSwitch().assertIsOn()

        closeSettings()
        composeTestRule.onAllNodes(scoreMatcher()).assertCountEquals(0)

        composeTestRule.onNodeWithText(OPEN_SETTINGS).performClick()
        waitForSettings()
        scoreSwitch().assertIsOn()
        scoreTtsSwitch().assertIsOn().assertIsEnabled()
        historySwitch().assertIsOn()
        shuffleSwitch().assertIsOn()

        historySwitch().performClick()
        waitForSettings { !it.history && it.shuffleSets }
        closeSettings()
        composeTestRule.onAllNodes(scoreMatcher()).assertCountEquals(0)
        assertFalse(readSettings().history)
        assertTrue(readSettings().shuffleSets)
    }

    private fun closeSettings() {
        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.plays_settings_close))
            .performClick()
        composeTestRule.onAllNodesWithText(OPEN_SETTINGS).assertCountEquals(1)
    }

    private fun waitForSettings(predicate: (Settings) -> Boolean = { true }) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            predicate(readSettings()) &&
                composeTestRule.onAllNodes(scoreMatcher()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun readSettings(): Settings =
        runBlocking {
            requireNotNull(settingsRepository.getSettings().first().getOrThrow())
        }

    private fun scoreSwitch() = composeTestRule.onNode(scoreMatcher())

    private fun scoreMatcher() = switchMatcher(composeTestRule.activity.getString(R.string.plays_settings_score))

    private fun scoreTtsSwitch() = switchFor(R.string.plays_settings_score_tts)

    private fun historySwitch() = switchFor(R.string.plays_settings_history)

    private fun shuffleSwitch() = switchFor(R.string.plays_settings_shuffle)

    private fun switchFor(labelRes: Int): SemanticsNodeInteraction {
        val label = composeTestRule.activity.getString(labelRes)
        return composeTestRule.onNode(switchMatcher(label))
    }

    private fun switchMatcher(label: String) = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch) and hasText(label)

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 10_000L
        const val OPEN_SETTINGS = "Open settings"
    }
}
