package com.example.ime

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Self-contained, leak-free Text-to-Speech helper built on Android's offline
 * [TextToSpeech] engine (no internet permission required).
 *
 * Uses lazy initialization so IME startup is never delayed or crashed on
 * devices without a TTS engine. Always call [shutdown] when the owning
 * service is destroyed.
 */
class KeyboardTtsHelper(context: Context) {

    private val appContext: Context = context.applicationContext
    private val lock = Any()
    private val utteranceCounter = AtomicLong(0L)

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isInitializing: Boolean = false
    private var isShutdown: Boolean = false
    private var pendingInitStatus: Int? = null
    private var pendingSpeech: PendingSpeech? = null
    private var currentUtteranceId: String? = null

    private data class PendingSpeech(
        val text: String,
        val speechRate: Float,
    )

    private val utteranceListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            synchronized(lock) {
                if (isShutdown) return
                if (utteranceId == null || utteranceId == currentUtteranceId) {
                    _isSpeaking.value = true
                }
            }
        }

        override fun onDone(utteranceId: String?) {
            markFinishedIfCurrent(utteranceId)
        }

        @Deprecated("Deprecated in API 21; kept for compatibility with older TTS engines.")
        override fun onError(utteranceId: String?) {
            markFinishedIfCurrent(utteranceId)
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            markFinishedIfCurrent(utteranceId)
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) {
            markFinishedIfCurrent(utteranceId)
        }
    }

    /**
     * Speaks [text] immediately using [TextToSpeech.QUEUE_FLUSH], stopping any
     * ongoing utterance. Automatically selects Arabic or English locale based
     * on the characters present in [text] with graceful fallback.
     *
     * Returns `true` if the utterance was queued (or deferred while lazy
     * initialization completes), or `false` if [text] is blank or TTS is
     * unavailable/shut down.
     */
    fun speak(text: String, speechRate: Float = 1.0f): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false

        val clampedRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)

        synchronized(lock) {
            if (isShutdown) return false

            val engine = tts
            if (engine != null && _isReady.value) {
                return speakInternalLocked(engine, trimmed, clampedRate)
            }

            // Defer the latest request while lazy initialization runs.
            pendingSpeech = PendingSpeech(trimmed, clampedRate)
            if (!isInitializing) {
                return startInitializationLocked()
            }
            return true
        }
    }

    /**
     * Stops any ongoing or queued speech immediately.
     */
    fun stop() {
        val engine: TextToSpeech?
        synchronized(lock) {
            pendingSpeech = null
            currentUtteranceId = null
            _isSpeaking.value = false
            engine = tts
        }
        try {
            engine?.stop()
        } catch (_: Exception) {
            // Ignore remote TTS service errors during stop.
        }
    }

    /**
     * Releases the underlying [TextToSpeech] engine and clears all callbacks.
     * Safe to call multiple times.
     */
    fun shutdown() {
        val engine: TextToSpeech?
        synchronized(lock) {
            if (isShutdown) return
            isShutdown = true
            isInitializing = false
            pendingInitStatus = null
            pendingSpeech = null
            currentUtteranceId = null
            engine = tts
            tts = null
            _isReady.value = false
            _isSpeaking.value = false
        }
        releaseEngineSafely(engine)
    }

    private fun startInitializationLocked(): Boolean {
        isInitializing = true
        pendingInitStatus = null

        val created = try {
            TextToSpeech(appContext) { status ->
                handleInitCallback(status)
            }
        } catch (_: Exception) {
            isInitializing = false
            pendingSpeech = null
            _isReady.value = false
            _isSpeaking.value = false
            return false
        }

        if (isShutdown) {
            isInitializing = false
            releaseEngineSafely(created)
            return false
        }

        tts = created

        // Handle rare synchronous onInit invocation before constructor returned.
        val syncStatus = pendingInitStatus
        pendingInitStatus = null
        if (syncStatus != null) {
            completeInitializationLocked(created, syncStatus)
            return _isReady.value
        }

        return true
    }

    private fun handleInitCallback(status: Int) {
        val orphanEngine: TextToSpeech?
        synchronized(lock) {
            if (isShutdown) {
                orphanEngine = tts
                tts = null
                isInitializing = false
                pendingSpeech = null
                _isReady.value = false
                _isSpeaking.value = false
            } else {
                val engine = tts
                if (engine == null) {
                    // onInit fired synchronously inside the TextToSpeech constructor.
                    pendingInitStatus = status
                    return
                }
                completeInitializationLocked(engine, status)
                return
            }
        }
        releaseEngineSafely(orphanEngine)
    }

    private fun completeInitializationLocked(engine: TextToSpeech, status: Int) {
        isInitializing = false

        if (status != TextToSpeech.SUCCESS) {
            tts = null
            pendingSpeech = null
            _isReady.value = false
            _isSpeaking.value = false
            releaseEngineSafely(engine)
            return
        }

        try {
            engine.setOnUtteranceProgressListener(utteranceListener)
        } catch (_: Exception) {
            tts = null
            pendingSpeech = null
            _isReady.value = false
            _isSpeaking.value = false
            releaseEngineSafely(engine)
            return
        }

        _isReady.value = true

        val pending = pendingSpeech
        pendingSpeech = null
        if (pending != null) {
            speakInternalLocked(engine, pending.text, pending.speechRate)
        }
    }

    private fun speakInternalLocked(
        engine: TextToSpeech,
        text: String,
        speechRate: Float,
    ): Boolean {
        return try {
            // Stop any ongoing speech before queueing the new utterance.
            engine.stop()

            applyBestLocale(engine, detectPreferredLocale(text))
            engine.setSpeechRate(speechRate)

            val utteranceId = "$UTTERANCE_PREFIX${utteranceCounter.incrementAndGet()}"
            currentUtteranceId = utteranceId

            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.SUCCESS) {
                true
            } else {
                currentUtteranceId = null
                _isSpeaking.value = false
                false
            }
        } catch (_: Exception) {
            currentUtteranceId = null
            _isSpeaking.value = false
            false
        }
    }

    private fun applyBestLocale(engine: TextToSpeech, preferred: Locale) {
        val candidates =
            when (preferred.language) {
                ARABIC_LOCALE.language -> listOf(ARABIC_LOCALE, Locale.getDefault(), Locale.US)
                TURKISH_LOCALE.language -> listOf(TURKISH_LOCALE, Locale.getDefault(), Locale.US)
                else -> listOf(Locale.US, Locale.getDefault())
            }

        for (candidate in candidates) {
            val availability = try {
                engine.setLanguage(candidate)
            } catch (_: Exception) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            if (availability != TextToSpeech.LANG_MISSING_DATA &&
                availability != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return
            }
        }
    }

    private fun detectPreferredLocale(text: String): Locale {
        var arabicCount = 0
        var turkishCount = 0
        var latinCount = 0
        for (ch in text) {
            when {
                isArabicChar(ch) -> arabicCount++
                ch in TURKISH_SPECIFIC_CHARS -> turkishCount++
                (ch in 'A'..'Z') || (ch in 'a'..'z') -> latinCount++
            }
        }
        // Turkish-specific letters (ğ ü ş ı ö ç and Turkish dotted capital İ)
        // are a decisive Turkish signal even when mixed with other Latin text.
        if (arabicCount > 0 && arabicCount >= latinCount + turkishCount) {
            return ARABIC_LOCALE
        }
        return if (turkishCount > 0) TURKISH_LOCALE else Locale.US
    }

    private fun isArabicChar(ch: Char): Boolean =
        ch in '\u0600'..'\u06FF' ||
            ch in '\u0750'..'\u077F' ||
            ch in '\u08A0'..'\u08FF' ||
            ch in '\uFB50'..'\uFDFF' ||
            ch in '\uFE70'..'\uFEFF'

    private fun markFinishedIfCurrent(utteranceId: String?) {
        synchronized(lock) {
            if (utteranceId == null || utteranceId == currentUtteranceId) {
                currentUtteranceId = null
                _isSpeaking.value = false
            }
        }
    }

    private fun releaseEngineSafely(engine: TextToSpeech?) {
        if (engine == null) return
        try {
            engine.setOnUtteranceProgressListener(null)
        } catch (_: Exception) {
            // Ignore errors during teardown.
        }
        try {
            engine.stop()
        } catch (_: Exception) {
            // Ignore errors during teardown.
        }
        try {
            engine.shutdown()
        } catch (_: Exception) {
            // Ignore errors during teardown.
        }
    }

    companion object {
        private val ARABIC_LOCALE: Locale = Locale.forLanguageTag("ar")
        private val TURKISH_LOCALE: Locale = Locale.forLanguageTag("tr")

        // Lowercase includes dotted i's uppercase counterpart İ and dotted/circleless I
        private val TURKISH_SPECIFIC_CHARS = "ğüşöçİı".toCharArray()
        private const val UTTERANCE_PREFIX = "alamna_tts_"
        private const val MIN_SPEECH_RATE = 0.25f
        private const val MAX_SPEECH_RATE = 3.0f
    }
}
