package com.github.jameshnsears.chance.ui.screens.play

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import timber.log.Timber
import java.util.Locale

interface PlayScoreSpeaker {
    fun speak(score: Long)

    fun stop()

    fun shutdown()
}

@Suppress("TooGenericExceptionCaught")
class AndroidPlayScoreSpeaker(
    context: Context,
) : PlayScoreSpeaker {
    private val appContext = context.applicationContext
    private var isReady = false
    private var isReleased = false
    private var isInitializing = false
    private var pendingScore: Long? = null
    private var pendingInitStatus: Int? = null
    private var generation = 0
    private var textToSpeech: TextToSpeech? = null

    init {
        initialize()
    }

    private fun initialize() {
        if (isReleased || isInitializing || textToSpeech != null) return

        isInitializing = true
        val currentGeneration = ++generation
        try {
            textToSpeech =
                TextToSpeech(appContext) { status ->
                    if (currentGeneration != generation) {
                        return@TextToSpeech
                    }
                    if (textToSpeech == null) {
                        pendingInitStatus = status
                    } else {
                        onInit(status, currentGeneration)
                    }
                }
            val deferredStatus = pendingInitStatus
            pendingInitStatus = null
            if (deferredStatus != null) {
                onInit(deferredStatus, currentGeneration)
            }
        } catch (exception: Throwable) {
            isInitializing = false
            isReady = false
            pendingInitStatus = null
            textToSpeech = null
            Timber.e(exception, "Failed to initialize TextToSpeech")
        }
    }

    private fun onInit(
        status: Int,
        callbackGeneration: Int,
    ) {
        if (callbackGeneration != generation) return
        isInitializing = false
        when {
            isReleased -> resetTts()
            status != TextToSpeech.SUCCESS -> {
                pendingScore = null
                Timber.e("Failed to initialize text-to-speech: %d", status)
                resetTts()
            }

            else -> finishInit()
        }
    }

    private fun finishInit() {
        val tts = textToSpeech
        if (tts == null) {
            isReady = false
        } else {
            configureLanguage(tts)
            try {
                tts.setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
            } catch (exception: Throwable) {
                Timber.w(exception, "Failed to configure TTS audio attributes")
            }
            isReady = true
            val score = pendingScore
            pendingScore = null
            if (score != null && !speakNow(score)) {
                resetTts()
            }
        }
    }

    private fun configureLanguage(tts: TextToSpeech) {
        val localeResult =
            try {
                tts.setLanguage(Locale.getDefault())
            } catch (exception: Throwable) {
                Timber.w(exception, "Failed to set TTS language to default locale")
                TextToSpeech.LANG_NOT_SUPPORTED
            }
        if (localeResult == TextToSpeech.LANG_MISSING_DATA || localeResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackResult =
                try {
                    tts.setLanguage(Locale.US)
                } catch (exception: Throwable) {
                    Timber.w(exception, "Failed to set TTS language to fallback locale")
                    TextToSpeech.LANG_NOT_SUPPORTED
                }
            if (
                fallbackResult == TextToSpeech.LANG_MISSING_DATA ||
                fallbackResult == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                Timber.w("TTS language is not supported: %d", localeResult)
            }
        }
    }

    override fun speak(score: Long) {
        if (isReleased) return
        if (isReady) {
            if (!speakNow(score)) {
                resetTts()
                pendingScore = score
                initialize()
            }
        } else {
            pendingScore = score
            initialize()
        }
    }

    override fun stop() {
        pendingScore = null
        try {
            if (isReady && (textToSpeech?.stop() == TextToSpeech.ERROR)) {
                Timber.e("Failed to stop text-to-speech")
            }
        } catch (exception: Throwable) {
            Timber.e(exception, "Failed to stop text-to-speech")
        }
    }

    override fun shutdown() {
        if (isReleased) return
        isReleased = true
        pendingScore = null
        resetTts()
    }

    private fun resetTts() {
        generation++
        isInitializing = false
        isReady = false
        pendingInitStatus = null
        try {
            textToSpeech?.shutdown()
        } catch (exception: Throwable) {
            Timber.e(exception, "Failed to shutdown text-to-speech")
        }
        textToSpeech = null
    }

    private fun speakNow(score: Long): Boolean =
        try {
            if (textToSpeech?.speak(score.toString(), TextToSpeech.QUEUE_FLUSH, null, score.toString()) ==
                TextToSpeech.ERROR
            ) {
                Timber.e("Failed to speak play score")
                false
            } else {
                true
            }
        } catch (exception: Throwable) {
            Timber.e(exception, "Failed to speak play score")
            false
        }
}
