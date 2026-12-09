// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

import kotlinx.coroutines.flow.StateFlow

sealed interface DictationState {
    data object Idle : DictationState

    /** Escuchando: [partialText] es lo reconocido hasta ahora y [level] el volumen (0..1). */
    data class Listening(val partialText: String = "", val level: Float = 0f) : DictationState

    /**
     * El dictado terminó con [text] (sin espacios sobrantes; puede ser vacío si no se oyó
     * nada). Se queda así hasta que la UI lo recoge con [SpeechRecognizer.consumeResult]
     * o empieza otro dictado.
     */
    data class Result(val text: String) : DictationState

    data class Error(val message: String) : DictationState
}

/**
 * Dictado: convierte la voz en texto para la caja de mensajes. Usa el reconocimiento del
 * sistema y, cuando el dispositivo lo permite, en el propio dispositivo (sin enviar audio).
 *
 * Antes de [start] la UI tiene que haber pedido los permisos con
 * `rememberSpeechPermissionLauncher` (micrófono y, en iOS, reconocimiento de voz).
 */
interface SpeechRecognizer {
    val state: StateFlow<DictationState>

    /** false si el dispositivo no tiene reconocimiento de voz. */
    val isAvailable: Boolean

    fun start()

    /** Deja de escuchar y entrega lo reconocido como [DictationState.Result]. */
    fun stop()

    /** Deja de escuchar descartando lo reconocido (vuelve a [DictationState.Idle]). */
    fun cancel()

    /** Vuelve a [DictationState.Idle] tras leer un [DictationState.Result] o un error. */
    fun consumeResult()
}
