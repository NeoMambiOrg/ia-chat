// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.speech

import com.neomambi.iachat.domain.speech.SpeechChunks
import com.neomambi.iachat.domain.speech.SpeechSynthesizer
import com.neomambi.iachat.domain.speech.SpeechText
import com.neomambi.iachat.domain.speech.SpeechVoices
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeSpokenAudio
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.AVFAudio.setActive
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Lectura en voz alta con AVSpeechSynthesizer, en español y con la voz de mejor calidad
 * instalada (las "novedad" de Apple, como Bad News o Bubbles, se descartan). Funciona sin
 * conexión. Mientras suena baja el volumen del resto del audio.
 */
@OptIn(ExperimentalForeignApi::class)
class IosSpeechSynthesizer : SpeechSynthesizer {

    private val synthesizer = AVSpeechSynthesizer()
    private val _speakingId = MutableStateFlow<String?>(null)
    override val speakingId: StateFlow<String?> = _speakingId

    /** Último enunciado de la respuesta que suena: al terminarlo, la respuesta terminó. */
    private var lastUtterance: AVSpeechUtterance? = null

    private val delegate = object : NSObject(), AVSpeechSynthesizerDelegateProtocol {
        override fun speechSynthesizer(synthesizer: AVSpeechSynthesizer, didFinishSpeechUtterance: AVSpeechUtterance) {
            onMain {
                if (didFinishSpeechUtterance === lastUtterance) done()
            }
        }
    }

    init {
        synthesizer.delegate = delegate
    }

    override val isAvailable: Boolean
        get() = voice() != null

    override fun speak(id: String, text: String) {
        onMain {
            stopNow()
            val spoken = SpeechText.fromMarkdown(text)
            val voice = voice()
            if (spoken.isBlank() || voice == null) return@onMain
            activateSession()
            _speakingId.value = id
            val chunks = SpeechChunks.split(spoken)
            chunks.forEachIndexed { i, chunk ->
                val utterance = AVSpeechUtterance(string = chunk)
                utterance.voice = voice
                utterance.rate = AVSpeechUtteranceDefaultSpeechRate
                utterance.postUtteranceDelay = 0.15
                if (i == chunks.lastIndex) lastUtterance = utterance
                synthesizer.speakUtterance(utterance)
            }
        }
    }

    override fun stop() {
        onMain { stopNow() }
    }

    private fun stopNow() {
        lastUtterance = null
        if (synthesizer.speaking) synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        if (_speakingId.value != null) done()
    }

    private fun done() {
        lastUtterance = null
        _speakingId.value = null
        AVAudioSession.sharedInstance().setActive(
            false,
            withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
            error = null,
        )
    }

    private fun activateSession() {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(
            AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeSpokenAudio,
            options = AVAudioSessionCategoryOptionDuckOthers,
            error = null,
        )
        session.setActive(true, error = null)
    }

    private var cachedVoice: AVSpeechSynthesisVoice? = null

    /** La mejor voz en español instalada, o null si no hay ninguna. */
    private fun voice(): AVSpeechSynthesisVoice? {
        cachedVoice?.let { return it }
        val voices = AVSpeechSynthesisVoice.speechVoices()
            .filterIsInstance<AVSpeechSynthesisVoice>()
            .filter { !it.isNovelty() }
        val wanted = SpeechVoices.spanishTag(NSLocale.currentLocale.localeIdentifier)
        val tag = SpeechVoices.bestMatch(wanted, voices.map { it.language }.distinct())
        val picked = if (tag != null) {
            voices.filter { it.language.equals(tag, ignoreCase = true) }.maxByOrNull { it.quality }
        } else {
            null
        } ?: AVSpeechSynthesisVoice.voiceWithLanguage(wanted)
        cachedVoice = picked
        return picked
    }

    /** Las voces de efectos (Albert, Bad News, Bubbles…) no sirven para leer respuestas. */
    private fun AVSpeechSynthesisVoice.isNovelty(): Boolean =
        identifier.contains("speech.synthesis.voice", ignoreCase = true) ||
            identifier.contains(".eloquence.", ignoreCase = true)

    private fun onMain(block: () -> Unit) {
        dispatch_async(dispatch_get_main_queue(), block)
    }
}
