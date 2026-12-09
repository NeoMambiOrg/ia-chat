// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.neomambi.iachat.domain.speech.SpeechChunks
import com.neomambi.iachat.domain.speech.SpeechSynthesizer
import com.neomambi.iachat.domain.speech.SpeechText
import com.neomambi.iachat.domain.speech.SpeechVoices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Lectura en voz alta con el TextToSpeech del sistema, en español y con una voz instalada
 * en el dispositivo (sin red). El motor se crea la primera vez que se lee algo; hasta que
 * termina de iniciarse, lo pedido queda en espera.
 *
 * Todo lo que toca el motor corre en el hilo principal; los avisos de progreso llegan en
 * un hilo del sistema y solo actualizan [speakingId].
 */
class AndroidSpeechSynthesizer(private val context: Context) : SpeechSynthesizer {

    private val main = Handler(Looper.getMainLooper())
    private val _speakingId = MutableStateFlow<String?>(null)
    override val speakingId: StateFlow<String?> = _speakingId

    private var tts: TextToSpeech? = null
    private var ready = false
    private var failed = false
    private var pending: Pair<String, String>? = null

    /** Último trozo del enunciado que suena: al terminarlo, la respuesta terminó. */
    @Volatile private var lastUtterance: String? = null

    override val isAvailable: Boolean
        get() = !failed

    override fun speak(id: String, text: String) {
        main.post {
            stopNow()
            val spoken = SpeechText.fromMarkdown(text)
            if (spoken.isBlank()) return@post
            _speakingId.value = id
            if (ready) say(id, spoken) else {
                pending = id to spoken
                ensureEngine()
            }
        }
    }

    override fun stop() {
        main.post { stopNow() }
    }

    private fun stopNow() {
        pending = null
        lastUtterance = null
        tts?.stop()
        _speakingId.value = null
    }

    private fun ensureEngine() {
        if (tts != null || failed) {
            if (failed) _speakingId.value = null
            return
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            main.post { onInit(status) }
        }.apply { setOnUtteranceProgressListener(progress) }
    }

    private fun onInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS || !configure(engine)) {
            failed = true
            pending = null
            _speakingId.value = null
            engine.shutdown()
            tts = null
            return
        }
        ready = true
        pending?.let { (id, text) ->
            pending = null
            say(id, text)
        }
    }

    /** Elige la mejor voz en español instalada; false si no hay ninguna. */
    private fun configure(engine: TextToSpeech): Boolean {
        val wanted = SpeechVoices.spanishTag(Locale.getDefault().toLanguageTag())
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
            .filter { it.isSelectable() }
        val tag = SpeechVoices.bestMatch(wanted, voices.mapNotNull { it.locale?.toLanguageTag() }.distinct())
        if (tag != null) {
            val voice = voices
                .filter { it.locale?.toLanguageTag()?.replace('_', '-').equals(tag, ignoreCase = true) }
                .maxByOrNull { it.quality }
            if (voice != null && engine.setVoice(voice) == TextToSpeech.SUCCESS) return true
        }
        // Sin lista de voces (motores antiguos): se pide el idioma y que no use la red.
        val result = engine.setLanguage(Locale.forLanguageTag(tag ?: wanted))
        return result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
    }

    private fun Voice.isSelectable(): Boolean = SpeechVoices.isSelectable(
        name = name.orEmpty(),
        localeTag = locale?.toLanguageTag(),
        notInstalled = features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true,
        requiresNetwork = isNetworkConnectionRequired,
    )

    private fun say(id: String, text: String) {
        val engine = tts ?: return
        val max = runCatching { TextToSpeech.getMaxSpeechInputLength() }.getOrDefault(4000)
        val chunks = SpeechChunks.split(text, maxChars = (max - 100).coerceAtLeast(500))
        if (chunks.isEmpty()) {
            _speakingId.value = null
            return
        }
        lastUtterance = "$id#${chunks.lastIndex}"
        chunks.forEachIndexed { i, chunk ->
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (engine.speak(chunk, mode, null, "$id#$i") != TextToSpeech.SUCCESS) {
                stopNow()
                return
            }
        }
    }

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit

        override fun onDone(utteranceId: String?) {
            if (utteranceId != null && utteranceId == lastUtterance) finished(utteranceId)
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            if (utteranceId != null) finished(utteranceId)
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            if (utteranceId != null) finished(utteranceId)
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) = Unit
    }

    /** Solo cierra si el aviso es de la respuesta que suena (no de una ya cortada). */
    private fun finished(utteranceId: String) {
        val id = utteranceId.substringBeforeLast('#')
        main.post {
            if (_speakingId.value == id && lastUtterance?.substringBeforeLast('#') == id) {
                lastUtterance = null
                _speakingId.value = null
            }
        }
    }
}
