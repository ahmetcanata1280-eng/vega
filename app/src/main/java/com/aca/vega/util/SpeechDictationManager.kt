package com.aca.vega.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class SpeechDictationState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val lastFinalText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val isAvailable: Boolean = true
)

class SpeechDictationManager(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onPartialResultCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    private val _state = MutableStateFlow(
        SpeechDictationState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<SpeechDictationState> = _state.asStateFlow()

    val isListening: Boolean
        get() = _state.value.isListening

    fun startListening(
        languageTag: String = resolvePreferredLanguageTag(),
        preferOffline: Boolean = false,
        onPartialResult: ((String) -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
        onFinalResult: (String) -> Unit
    ) {
        runOnMain {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                val msg = "Bu cihazda sistem ses tanima servisi bulunamadi."
                _state.value = _state.value.copy(
                    isListening = false,
                    isAvailable = false,
                    errorMessage = msg
                )
                onError?.invoke(msg)
                return@runOnMain
            }

            stopInternal(clearCallbacks = false)

            onFinalResultCallback = onFinalResult
            onPartialResultCallback = onPartialResult
            onErrorCallback = onError

            val recognizer = ensureRecognizer()
            if (recognizer == null) {
                val msg = "Ses tanima motoru baslatilamadi."
                _state.value = _state.value.copy(
                    isListening = false,
                    errorMessage = msg
                )
                onError?.invoke(msg)
                return@runOnMain
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                if (preferOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }

            try {
                _state.value = _state.value.copy(
                    isListening = true,
                    partialText = "",
                    rmsDb = 0f,
                    errorMessage = null,
                    isAvailable = true
                )
                recognizer.startListening(intent)
            } catch (e: Exception) {
                val msg = "Sesli dikte baslatilamadi: ${e.localizedMessage ?: "Bilinmeyen hata"}"
                _state.value = _state.value.copy(
                    isListening = false,
                    partialText = "",
                    rmsDb = 0f,
                    errorMessage = msg
                )
                onErrorCallback?.invoke(msg)
            }
        }
    }

    fun toggleListening(
        languageTag: String = resolvePreferredLanguageTag(),
        onPartialResult: ((String) -> Unit)? = null,
        onError: ((String) -> Unit)? = null,
        onFinalResult: (String) -> Unit
    ) {
        if (_state.value.isListening) {
            stopListening()
        } else {
            startListening(
                languageTag = languageTag,
                onPartialResult = onPartialResult,
                onError = onError,
                onFinalResult = onFinalResult
            )
        }
    }

    fun stopListening() {
        runOnMain {
            stopInternal(clearCallbacks = false)
        }
    }

    fun cancelListening() {
        runOnMain {
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _state.value = _state.value.copy(
                isListening = false,
                partialText = "",
                rmsDb = 0f
            )
            clearCallbacks()
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun release() {
        runOnMain {
            clearCallbacks()
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            } finally {
                speechRecognizer = null
                _state.value = _state.value.copy(
                    isListening = false,
                    partialText = "",
                    rmsDb = 0f
                )
            }
        }
    }

    private fun stopInternal(clearCallbacks: Boolean) {
        try {
            if (_state.value.isListening) {
                speechRecognizer?.stopListening()
            }
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(
            isListening = false,
            rmsDb = 0f
        )
        if (clearCallbacks) {
            clearCallbacks()
        }
    }

    private fun clearCallbacks() {
        onFinalResultCallback = null
        onPartialResultCallback = null
        onErrorCallback = null
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        speechRecognizer?.let { return it }
        return try {
            SpeechRecognizer.createSpeechRecognizer(context.applicationContext).also { recognizer ->
                recognizer.setRecognitionListener(recognitionListener)
                speechRecognizer = recognizer
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolvePreferredLanguageTag(): String {
        val defaultLocale = Locale.getDefault()
        val tag = defaultLocale.toLanguageTag()
        return if (tag.isBlank() || tag == "und") {
            "tr-TR"
        } else if (defaultLocale.language.equals("tr", ignoreCase = true)) {
            "tr-TR"
        } else {
            tag
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(
                isListening = true,
                errorMessage = null
            )
        }

        override fun onBeginningOfSpeech() {
            _state.value = _state.value.copy(
                isListening = true,
                partialText = ""
            )
        }

        override fun onRmsChanged(rmsdB: Float) {
            _state.value = _state.value.copy(rmsDb = rmsdB.coerceIn(0f, 15f))
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(
                isListening = false,
                rmsDb = 0f
            )
        }

        override fun onError(error: Int) {
            val currentPartial = _state.value.partialText.trim()
            if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                currentPartial.isNotEmpty()
            ) {
                _state.value = _state.value.copy(
                    isListening = false,
                    partialText = "",
                    lastFinalText = currentPartial,
                    rmsDb = 0f,
                    errorMessage = null
                )
                onFinalResultCallback?.invoke(currentPartial)
                clearCallbacks()
                return
            }

            val message = mapSpeechErrorToTurkish(error)
            _state.value = _state.value.copy(
                isListening = false,
                partialText = "",
                rmsDb = 0f,
                errorMessage = message
            )
            if (error != SpeechRecognizer.ERROR_CLIENT) {
                onErrorCallback?.invoke(message)
            }
            clearCallbacks()
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val bestText = matches?.firstOrNull()?.trim().orEmpty()
                .ifEmpty { _state.value.partialText.trim() }

            _state.value = _state.value.copy(
                isListening = false,
                partialText = "",
                lastFinalText = bestText,
                rmsDb = 0f,
                errorMessage = null
            )

            if (bestText.isNotEmpty()) {
                onFinalResultCallback?.invoke(bestText)
            }
            clearCallbacks()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                _state.value = _state.value.copy(partialText = partial)
                onPartialResultCallback?.invoke(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun mapSpeechErrorToTurkish(errorCode: Int): String {
        return when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Ses kaydi alinamadi. Mikrofonu kontrol edin."
            SpeechRecognizer.ERROR_CLIENT -> "Sesli dikte durduruldu."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni verilmedi."
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sistem ses tanima servisi ag/cevrimdisi dil paketi hatasi verdi."
            SpeechRecognizer.ERROR_NO_MATCH -> "Konusma anlasilamadi, lutfen tekrar deneyin."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Ses tanima servisi su an mesgul."
            SpeechRecognizer.ERROR_SERVER -> "Cihaz ses tanima servisi yanit vermedi."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Herhangi bir konusma algilanmadi."
            else -> "Sesli dikte sirasinda bir hata olustu (Kod: $errorCode)."
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}