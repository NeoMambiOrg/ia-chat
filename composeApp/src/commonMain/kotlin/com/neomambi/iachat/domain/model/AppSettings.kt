// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.model

import com.neomambi.iachat.app.ThemeMode

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val serverUrl: String = "",
    val authToken: String = "",
    val downloadDirUri: String = "",
    val activeModelId: String? = null,
    val contextWindowMessages: Int = 16,
    val defaultTemperature: Float = 0.8f,
    val defaultTopK: Int = 40,
    val defaultTopP: Float = 0.95f,
    val defaultMaxTokens: Int = 1024,
    /** Lets models that support it (Gemma 4) reason before answering. */
    val enableThinking: Boolean = false,
    /** Multi-token prediction (speculative decoding) for model files that ship it. */
    val enableSpeculativeDecoding: Boolean = false,
    /** Rebuild the chat from recent history before it fills the model's context, without asking. */
    val autoCompactContext: Boolean = true,
    /** Live inference metrics bar in the chat (speed, context, memory). */
    val showLiveMetrics: Boolean = false,
    /** The one-time "Nuevo: métricas en vivo" pill has been shown. */
    val liveMetricsHintShown: Boolean = false,
)
