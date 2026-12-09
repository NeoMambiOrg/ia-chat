// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.Conversation
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.freedom.offlineai.model.ModelInfo

data class ChatUiState(
    val conversations: List<Conversation> = emptyList(),
    val activeConversation: Conversation? = null,
    val messages: List<ChatMessage> = emptyList(),
    val streamingText: String = "",
    val streamingThinking: String = "",
    /** ID of the assistant message currently being streamed; null when idle. */
    val streamingMessageId: String? = null,
    val isGenerating: Boolean = false,
    val isPreparing: Boolean = false,
    val models: List<ModelInfo> = emptyList(),
    val activeModel: ModelInfo? = null,
    val pendingAttachments: List<MediaAttachment> = emptyList(),
    val isRecordingAudio: Boolean = false,
    val isIndexingDocument: Boolean = false,
    /** Inline status text shown inside the assistant placeholder while it's preparing. */
    val pendingAssistantStatus: String? = null,
    val errorMessage: String? = null,
    /**
     * True when the inference engine itself failed to load the active model
     * (vs. a transient input/validation error). Surfaces the in-chat recovery
     * panel with Reintentar / Cambiar modelo so the user isn't stuck behind a
     * dismissable banner with no follow-up — that "looks broken" pattern is
     * what triggered Google Play's Broken Functionality rejection on v1.
     */
    val engineLoadFailed: Boolean = false,
    /** Id of the assistant message whose report sheet is currently open, or null. */
    val reportingMessageId: String? = null,
    /** Transient toast-like text shown after a report finishes (success/failure). */
    val reportFlash: String? = null,
    val showLiveMetrics: Boolean = false,
    /** Muestra una vez la pastilla «Nuevo: métricas en vivo». */
    val showLiveMetricsHint: Boolean = false,
    val autoCompactContext: Boolean = true,
    /** El contexto del modelo está casi lleno y la compactación automática está apagada. */
    val contextNearlyFull: Boolean = false,
    /** Ids de los mensajes tras los que se compactó el contexto (raya en el chat). */
    val compactedAfter: Set<String> = emptySet(),
)
