package com.github.jameshnsears.chance.ui.screens.play

import android.content.Context
import android.speech.tts.TextToSpeech
import timber.log.Timber

interface PlayScoreSpeaker {
    fun speak(score: Long)

    fun stop()

    fun shutdown()
}

@Suppress("TooGenericExceptionCaught")
class AndroidPlayScoreSpeaker(
    context: Context,
) : PlayScoreSpeaker {
    private var isReady = false
    private var isReleased = false
    private var pendingScore: Long? = null
    private var textToSpeech: TextToSpeech? = null

    init {
        try {
            if (isTextToSpeechAvailable()) {
                textToSpeech =
                    TextToSpeech(context.applicationContext) { status ->
                        if (isReleased) {
                            textToSpeech?.shutdown()
                            textToSpeech = null
                            return@TextToSpeech
                        }
                        if (status == TextToSpeech.SUCCESS) {
                            isReady = true
                            pendingScore?.let(::speakNow)
                            pendingScore = null
                        } else {
                            pendingScore = null
                            Timber.e("Failed to initialize text-to-speech: $status")
                        }
                    }
            }
        } catch (e: Throwable) {
            Timber.e(e, "Failed to initialize TextToSpeech")
        }
    }

    override fun speak(score: Long) {
        if (isReleased) return
        if (isReady) {
            speakNow(score)
        } else {
            pendingScore = score
        }
    }

    override fun stop() {
        pendingScore = null
        try {
            if (isReady && (textToSpeech?.stop() == TextToSpeech.ERROR)) {
                Timber.e("Failed to stop text-to-speech")
            }
        } catch (e: Throwable) {
            Timber.e(e, "Failed to stop text-to-speech")
        }
    }

    override fun shutdown() {
        if (isReleased) return
        isReleased = true
        isReady = false
        pendingScore = null
        try {
            textToSpeech?.shutdown()
        } catch (e: Throwable) {
            Timber.e(e, "Failed to shutdown text-to-speech")
        }
        textToSpeech = null
    }

    private fun speakNow(score: Long) {
        try {
            if (textToSpeech?.speak(score.toString(), TextToSpeech.QUEUE_FLUSH, null, score.toString()) ==
                TextToSpeech.ERROR
            ) {
                Timber.e("Failed to speak play score")
            }
        } catch (e: Throwable) {
            Timber.e(e, "Failed to speak play score")
        }
    }

    companion object {
        private fun isTextToSpeechAvailable(): Boolean =
            try {
                Class.forName("android.speech.tts.TextToSpeech")
                true
            } catch (exception: Throwable) {
                Timber.w(exception, "TextToSpeech is unavailable")
                false
            }
    }
}
