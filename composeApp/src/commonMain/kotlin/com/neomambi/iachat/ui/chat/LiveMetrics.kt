// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.ui.chat

import kotlin.math.roundToInt

/** Fase del turno que mide la barra de métricas en vivo. */
enum class TurnPhase { Idle, Prefill, Decode, Done }

/**
 * Lo que enseña la barra de métricas en vivo (como el «Live metrics HUD» de AI Edge Gallery):
 * velocidad del turno en curso, cuánto del contexto del modelo está ocupado y la memoria.
 * Todo es aproximado: los tokens de salida se cuentan por caracteres, como en las estadísticas
 * de cada mensaje.
 */
data class LiveMetrics(
    val phase: TurnPhase = TurnPhase.Idle,
    /** Desde que se envía el turno hasta el primer token visible. */
    val firstTokenMs: Long? = null,
    /** Tokens de salida por segundo, contando desde el primer token. */
    val decodeTokensPerSecond: Double? = null,
    val generatedTokens: Int = 0,
    val contextTokens: Int? = null,
    val contextMax: Int? = null,
    val appMemoryBytes: Long? = null,
    val deviceMemoryBytes: Long? = null,
    val deviceAvailableBytes: Long? = null,
    /** CPU / GPU con el que se cargó el modelo, si el motor lo sabe. */
    val backend: String? = null,
) {
    /** Porcentaje entero del contexto ocupado (0–100), o null si no se conoce. */
    val contextPercent: Int? get() = percent(contextTokens, contextMax)

    /** Porcentaje entero de la memoria del dispositivo en uso (0–100). */
    val memoryPercent: Int?
        get() {
            val total = deviceMemoryBytes ?: return null
            val free = deviceAvailableBytes ?: return null
            if (total <= 0) return null
            return percent((total - free).coerceAtLeast(0), total)
        }

    companion object {
        fun percent(part: Number?, total: Number?): Int? {
            val p = part?.toDouble() ?: return null
            val t = total?.toDouble() ?: return null
            if (t <= 0.0 || p < 0.0) return null
            return (p * 100.0 / t).roundToInt().coerceIn(0, 100)
        }

        /** «1,2 GB», «850 MB»: corto para caber en una pastilla. */
        fun formatBytes(bytes: Long): String {
            val mb = bytes / (1024.0 * 1024.0)
            if (mb < 1000) return "${mb.roundToInt()} MB"
            val gb = mb / 1024.0
            val tenths = (gb * 10).roundToInt()
            return "${tenths / 10},${tenths % 10} GB"
        }

        /** «0,8 s» o «950 ms». */
        fun formatMillis(ms: Long): String {
            if (ms < 1000) return "$ms ms"
            val tenths = (ms / 100.0).roundToInt()
            return "${tenths / 10},${tenths % 10} s"
        }

        /** Una cifra decimal con coma: «12,4». */
        fun formatRate(value: Double): String {
            val tenths = (value * 10).roundToInt()
            return "${tenths / 10},${tenths % 10}"
        }
    }
}
