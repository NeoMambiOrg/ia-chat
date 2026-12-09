// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer as PlatformRecognizer
import com.neomambi.iachat.domain.speech.DictationState
import com.neomambi.iachat.domain.speech.SpeechRecognizer
import com.neomambi.iachat.domain.speech.SpeechVoices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Dictado con el reconocedor del sistema. En Android 12+ usa el reconocedor en el
 * dispositivo si existe (el audio no sale del teléfono); si no, el predeterminado
 * pidiendo que prefiera el modo sin conexión.
 *
 * `android.speech.SpeechRecognizer` solo se puede usar desde el hilo principal: todas
 * las llamadas pasan por [main].
 */
class AndroidSpeechRecognizer(private val context: Context) : SpeechRecognizer {

    private val main = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<DictationState>(DictationState.Idle)
    override val state: StateFlow<DictationState> = _state

    private var recognizer: PlatformRecognizer? = null
    private var onDevice = false
    /** Lo reconocido hasta ahora; [stop] lo entrega si el sistema no llega a dar el final. */
    private var partial = ""
    private var stopping = false

    override val isAvailable: Boolean
        get() = onDeviceAvailable() || PlatformRecognizer.isRecognitionAvailable(context)

    private fun onDeviceAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            PlatformRecognizer.isOnDeviceRecognitionAvailable(context)

    override fun start() {
        main.post {
            release()
            partial = ""
            stopping = false
            val r = runCatching {
                if (onDeviceAvailable()) {
                    onDevice = true
                    PlatformRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    onDevice = false
                    PlatformRecognizer.createSpeechRecognizer(context)
                }
            }.getOrNull()
            if (r == null || !isAvailable) {
                _state.value = DictationState.Error("El reconocimiento de voz no está disponible en este dispositivo.")
                return@post
            }
            recognizer = r
            r.setRecognitionListener(listener)
            _state.value = DictationState.Listening()
            runCatching { r.startListening(intent()) }.onFailure {
                release()
                _state.value = DictationState.Error("No se pudo empezar a escuchar.")
            }
        }
    }

    override fun stop() {
        main.post {
            val r = recognizer ?: return@post
            if (_state.value !is DictationState.Listening) return@post
            stopping = true
            // El resultado final llega por onResults; si el reconocedor no responde, se
            // entrega lo parcial pasado un momento.
            runCatching { r.stopListening() }
            main.postDelayed({
                if (stopping && recognizer === r) finish(partial)
            }, FINAL_RESULT_TIMEOUT_MS)
        }
    }

    override fun cancel() {
        main.post {
            stopping = false
            runCatching { recognizer?.cancel() }
            release()
            _state.value = DictationState.Idle
        }
    }

    override fun consumeResult() {
        main.post {
            val s = _state.value
            if (s is DictationState.Result || s is DictationState.Error) _state.value = DictationState.Idle
        }
    }

    private fun intent(): Intent {
        val tag = SpeechVoices.spanishTag(Locale.getDefault().toLanguageTag())
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            // Pausas largas: se dicta un mensaje entero, no una orden.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
    }

    private fun restartWithSystemRecognizer() {
        release()
        onDevice = false
        if (!PlatformRecognizer.isRecognitionAvailable(context)) {
            _state.value = DictationState.Error("El dictado en español no está instalado en este dispositivo.")
            return
        }
        val r = PlatformRecognizer.createSpeechRecognizer(context)
        recognizer = r
        r.setRecognitionListener(listener)
        runCatching { r.startListening(intent()) }.onFailure {
            release()
            _state.value = DictationState.Error("No se pudo empezar a escuchar.")
        }
    }

    private fun finish(text: String) {
        stopping = false
        release()
        _state.value = DictationState.Result(text.trim())
    }

    private fun release() {
        recognizer?.let { runCatching { it.destroy() } }
        recognizer = null
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onRmsChanged(rmsdB: Float) {
            val s = _state.value as? DictationState.Listening ?: return
            // rmsdB va de unos -2 (silencio) a 10 (voz alta).
            val level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = s.copy(level = level)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults.firstResult() ?: return
            partial = text
            val s = _state.value as? DictationState.Listening ?: return
            _state.value = s.copy(partialText = text)
        }

        override fun onResults(results: Bundle?) {
            finish(results.firstResult() ?: partial)
        }

        override fun onError(error: Int) {
            if (_state.value !is DictationState.Listening) return
            when (error) {
                // Sin voz o sin coincidencias: se entrega lo que hubiera (o nada).
                PlatformRecognizer.ERROR_NO_MATCH,
                PlatformRecognizer.ERROR_SPEECH_TIMEOUT -> finish(partial)
                // El reconocedor en el dispositivo no tiene el español: se reintenta con el
                // del sistema (que prefiere igualmente el modo sin conexión).
                PlatformRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                PlatformRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                PlatformRecognizer.ERROR_CLIENT -> if (onDevice && partial.isEmpty() && !stopping) {
                    restartWithSystemRecognizer()
                } else {
                    stopping = false
                    release()
                    _state.value = DictationState.Error(errorMessage(error))
                }
                else -> {
                    stopping = false
                    release()
                    _state.value = DictationState.Error(errorMessage(error))
                }
            }
        }
    }

    private fun Bundle?.firstResult(): String? =
        this?.getStringArrayList(PlatformRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    private fun errorMessage(error: Int): String = when (error) {
        PlatformRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permite el acceso al micrófono para dictar."
        PlatformRecognizer.ERROR_AUDIO -> "No se pudo usar el micrófono."
        PlatformRecognizer.ERROR_NETWORK,
        PlatformRecognizer.ERROR_NETWORK_TIMEOUT,
        PlatformRecognizer.ERROR_SERVER,
        PlatformRecognizer.ERROR_SERVER_DISCONNECTED ->
            "El dictado necesita conexión en este dispositivo. Instala el idioma español para usarlo sin conexión."
        PlatformRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        PlatformRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            "El dictado en español no está instalado en este dispositivo."
        PlatformRecognizer.ERROR_RECOGNIZER_BUSY -> "El reconocimiento de voz está ocupado. Inténtalo de nuevo."
        PlatformRecognizer.ERROR_TOO_MANY_REQUESTS -> "Demasiadas solicitudes de dictado. Espera un momento."
        else -> "No se pudo reconocer la voz."
    }

    private companion object {
        const val FINAL_RESULT_TIMEOUT_MS = 1500L
    }
}
