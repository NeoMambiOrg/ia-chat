// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.speech

import com.neomambi.iachat.domain.speech.DictationState
import com.neomambi.iachat.domain.speech.SpeechRecognizer
import com.neomambi.iachat.domain.speech.SpeechVoices
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.AVFAudio.AVAudioApplication
import platform.AVFAudio.AVAudioApplicationRecordPermissionGranted
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryRecord
import platform.AVFAudio.AVAudioSessionModeMeasurement
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time
import platform.darwin.DISPATCH_TIME_NOW
import kotlin.math.sqrt

/**
 * Dictado con SFSpeechRecognizer y el micrófono vía AVAudioEngine. Si el dispositivo
 * reconoce español sin conexión, se obliga a hacerlo en el dispositivo (el audio no sale
 * del iPhone); si no, iOS usa su servicio de dictado.
 *
 * Todo el estado se toca en el hilo principal; el tap del micrófono solo añade audio a la
 * petición y calcula el volumen.
 */
@OptIn(ExperimentalForeignApi::class)
class IosSpeechRecognizer : SpeechRecognizer {

    private val _state = MutableStateFlow<DictationState>(DictationState.Idle)
    override val state: StateFlow<DictationState> = _state

    private val recognizer: SFSpeechRecognizer? by lazy {
        val tag = SpeechVoices.spanishTag(NSLocale.currentLocale.localeIdentifier)
        val supported = SFSpeechRecognizer.supportedLocales()
            .mapNotNull { (it as? NSLocale)?.localeIdentifier }
        val best = SpeechVoices.bestMatch(tag, supported) ?: tag
        SFSpeechRecognizer(locale = NSLocale(localeIdentifier = best.replace('-', '_')))
    }

    private var audioEngine: AVAudioEngine? = null
    private var request: SFSpeechAudioBufferRecognitionRequest? = null
    private var task: SFSpeechRecognitionTask? = null
    private var partial = ""
    /** Cada dictado lleva su número: los avisos tardíos de uno anterior se ignoran. */
    private var session = 0

    override val isAvailable: Boolean
        get() = recognizer?.isAvailable() == true

    override fun start() {
        onMain {
            teardown()
            val r = recognizer
            when {
                r == null || !r.isAvailable() ->
                    fail("El reconocimiento de voz no está disponible en este dispositivo.")
                SFSpeechRecognizer.authorizationStatus() !=
                    SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized ->
                    fail("Permite el reconocimiento de voz en Ajustes para dictar.")
                AVAudioApplication.sharedInstance.recordPermission != AVAudioApplicationRecordPermissionGranted ->
                    fail("Permite el acceso al micrófono en Ajustes para dictar.")
                else -> begin(r)
            }
        }
    }

    private fun begin(r: SFSpeechRecognizer) {
        val id = ++session
        partial = ""
        val audioSession = AVAudioSession.sharedInstance()
        audioSession.setCategory(
            AVAudioSessionCategoryRecord,
            mode = AVAudioSessionModeMeasurement,
            options = AVAudioSessionCategoryOptionDuckOthers,
            error = null,
        )
        if (!audioSession.setActive(true, error = null)) {
            fail("No se pudo usar el micrófono.")
            return
        }

        val req = SFSpeechAudioBufferRecognitionRequest()
        req.shouldReportPartialResults = true
        if (r.supportsOnDeviceRecognition) req.requiresOnDeviceRecognition = true
        request = req

        val engine = AVAudioEngine()
        audioEngine = engine
        val input = engine.inputNode
        val format = input.outputFormatForBus(0u)
        if (format.sampleRate <= 0.0 || format.channelCount == 0u) {
            fail("No hay micrófono disponible.")
            return
        }
        input.installTapOnBus(0u, bufferSize = 1024u, format = format) { buffer, _ ->
            if (buffer == null) return@installTapOnBus
            req.appendAudioPCMBuffer(buffer)
            val level = buffer.level()
            onMain {
                val s = _state.value as? DictationState.Listening ?: return@onMain
                if (id == session) _state.value = s.copy(level = level)
            }
        }
        engine.prepare()
        if (!engine.startAndReturnError(null)) {
            fail("No se pudo empezar a escuchar.")
            return
        }
        _state.value = DictationState.Listening()

        task = r.recognitionTaskWithRequest(req) { result, error ->
            val text = result?.bestTranscription?.formattedString
            val isFinal = result?.isFinal() == true
            onMain {
                if (id != session) return@onMain
                if (text != null) {
                    partial = text
                    (_state.value as? DictationState.Listening)?.let { _state.value = it.copy(partialText = text) }
                }
                when {
                    isFinal -> finish(partial)
                    // Tras stop() iOS cierra la tarea con un error de "sin voz": se da lo oído.
                    error != null && _state.value is DictationState.Listening ->
                        if (partial.isNotBlank() || stopping) finish(partial)
                        else fail(
                            if (r.supportsOnDeviceRecognition) "No se pudo reconocer la voz."
                            else "El dictado necesita conexión en este dispositivo.",
                        )
                }
            }
        }
    }

    private var stopping = false

    override fun stop() {
        onMain {
            if (_state.value !is DictationState.Listening) return@onMain
            stopping = true
            stopAudio()
            request?.endAudio()
            val id = session
            // Si iOS no llega a dar el resultado final, se entrega lo parcial.
            dispatch_after(dispatch_time(DISPATCH_TIME_NOW, FINAL_RESULT_TIMEOUT_NS), dispatch_get_main_queue()) {
                if (id == session && _state.value is DictationState.Listening) finish(partial)
            }
        }
    }

    override fun cancel() {
        onMain {
            teardown()
            _state.value = DictationState.Idle
        }
    }

    override fun consumeResult() {
        onMain {
            val s = _state.value
            if (s is DictationState.Result || s is DictationState.Error) _state.value = DictationState.Idle
        }
    }

    private fun finish(text: String) {
        teardown()
        _state.value = DictationState.Result(text.trim())
    }

    private fun fail(message: String) {
        teardown()
        _state.value = DictationState.Error(message)
    }

    private fun stopAudio() {
        audioEngine?.let {
            it.inputNode.removeTapOnBus(0u)
            if (it.running) it.stop()
        }
        audioEngine = null
    }

    private fun teardown() {
        session++
        stopping = false
        stopAudio()
        request?.endAudio()
        request = null
        task?.cancel()
        task = null
        AVAudioSession.sharedInstance().setActive(
            false,
            withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
            error = null,
        )
    }

    /** Volumen RMS del primer canal, llevado a 0..1. */
    private fun AVAudioPCMBuffer.level(): Float {
        val channels = floatChannelData ?: return 0f
        val samples = channels[0] ?: return 0f
        val n = frameLength.toInt()
        if (n == 0) return 0f
        var sum = 0.0
        for (i in 0 until n) {
            val v = samples[i]
            sum += v * v
        }
        val rms = sqrt(sum / n)
        return (rms * 12.0).toFloat().coerceIn(0f, 1f)
    }

    private fun onMain(block: () -> Unit) {
        dispatch_async(dispatch_get_main_queue(), block)
    }

    private companion object {
        const val FINAL_RESULT_TIMEOUT_NS = 1_500_000_000L
    }
}
