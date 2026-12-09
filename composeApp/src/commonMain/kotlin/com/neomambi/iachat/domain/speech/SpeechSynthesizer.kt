// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

import kotlinx.coroutines.flow.StateFlow

/**
 * Lee en voz alta las respuestas del asistente con el motor de voz del sistema
 * (TextToSpeech en Android, AVSpeechSynthesizer en iOS), sin descargar nada.
 *
 * Solo suena una respuesta a la vez: [speak] corta la que estuviera sonando.
 */
interface SpeechSynthesizer {
    /** Id de la respuesta que se está leyendo, o null si no suena nada. */
    val speakingId: StateFlow<String?>

    /** false si el dispositivo no tiene motor de voz o ninguna voz utilizable. */
    val isAvailable: Boolean

    /** Lee [text] (markdown incluido: se limpia antes) identificándolo con [id]. */
    fun speak(id: String, text: String)

    fun stop()
}

/** Pulsar el altavoz de una respuesta: la lee, o la para si ya es la que suena. */
fun SpeechSynthesizer.toggle(id: String, text: String) {
    if (speakingId.value == id) stop() else speak(id, text)
}
