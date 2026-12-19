package com.github.jameshnsears.chance.ui.screens.play

import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowTextToSpeech
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlayScoreSpeakerTest {
    @After
    fun resetTextToSpeechShadows() {
        ShadowTextToSpeech.reset()
    }

    @Test
    fun speaksScoreUsingDefaultLocale() {
        val speaker = AndroidPlayScoreSpeaker(ApplicationProvider.getApplicationContext())
        try {
            speaker.speak(42)
            val textToSpeech = ShadowTextToSpeech.getLastTextToSpeechInstance()
            assertNotNull(textToSpeech)
            Shadows.shadowOf(textToSpeech).onInitListener.onInit(TextToSpeech.SUCCESS)
            Shadows.shadowOf(Looper.getMainLooper()).idle()

            assertEquals("42", Shadows.shadowOf(textToSpeech).lastSpokenText)
            assertEquals(Locale.getDefault(), Shadows.shadowOf(textToSpeech).currentLanguage)
        } finally {
            speaker.shutdown()
        }
    }

    @Test
    fun speakingAfterShutdownDoesNothing() {
        val speaker = AndroidPlayScoreSpeaker(ApplicationProvider.getApplicationContext())
        speaker.shutdown()
        ShadowTextToSpeech.reset()

        speaker.speak(99)

        assertEquals(null, ShadowTextToSpeech.getLastTextToSpeechInstance())
    }
}
