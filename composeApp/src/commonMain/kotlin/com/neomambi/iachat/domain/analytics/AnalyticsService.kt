// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.analytics

/**
 * Platform-agnostic event sink. The Android implementation pipes events into
 * Firebase Analytics; other targets get a no-op stub (or a different backend
 * later). Keeping it as an interface lets ViewModels — which live in
 * commonMain — stay free of Firebase types.
 *
 * Conventions:
 *  - Event names use [AnalyticsEvents] constants (snake_case, ≤ 40 chars).
 *  - Param names use [AnalyticsParams] (snake_case, ≤ 40 chars). Firebase
 *    accepts String / Long / Double / Boolean — anything else gets coerced
 *    or dropped in the platform impl.
 *  - NEVER log conversation content, user input or other PII. Only
 *    metadata (counts, model names, durations, error categories).
 */
interface AnalyticsService {
    /**
     * Emit a custom event. Params may be empty; pass null values to skip a
     * key entirely (the impl filters nulls before forwarding).
     */
    fun logEvent(name: String, params: Map<String, Any?> = emptyMap())

    /**
     * Tracks a screen transition. Firebase Analytics has a dedicated
     * `screen_view` event for this so the funnel reports look right.
     */
    fun logScreenView(screenName: String, screenClass: String? = null)

    /**
     * Sets a sticky user property (e.g. preferred theme, active model id).
     * Useful for segmenting users in Firebase. Pass null to clear.
     */
    fun setUserProperty(name: String, value: String?)
}

/** Canonical event names. Keep names in snake_case and ≤ 40 chars. */
object AnalyticsEvents {
    const val CONVERSATION_CREATED = "conversation_created"
    const val CONVERSATION_DELETED = "conversation_deleted"
    const val CONVERSATION_SHARED = "conversation_shared"
    const val CONVERSATION_IMPORTED = "conversation_imported"

    const val MESSAGE_SENT = "message_sent"
    const val MESSAGE_REGENERATED = "message_regenerated"

    const val INFERENCE_COMPLETED = "inference_completed"
    const val INFERENCE_FAILED = "inference_failed"

    const val DOCUMENT_TOO_LARGE = "document_too_large"

    const val MODEL_PICKED = "model_picked"
    const val MODEL_LOAD_STARTED = "model_load_started"
    const val MODEL_LOAD_COMPLETED = "model_load_completed"
    const val MODEL_LOAD_FAILED = "model_load_failed"
    const val MODEL_LOAD_CANCELLED = "model_load_cancelled"
    const val MODEL_IMPORTED = "model_imported"
    const val MODEL_DOWNLOADED = "model_downloaded"
    const val MODEL_DOWNLOAD_FAILED = "model_download_failed"
    const val MODEL_DOWNLOAD_COMPLETED = "model_download_completed"
    const val MODEL_DOWNLOAD_CANCELLED = "model_download_cancelled"
    const val MODEL_DOWNLOAD_PAUSED = "model_download_paused"
    const val MODEL_LOAD_BACKEND_FALLBACK = "model_load_backend_fallback"
    const val MODEL_DELETED = "model_deleted"
    const val MODEL_CONFIG_SAVED = "model_config_saved"

    const val THEME_CHANGED = "theme_changed"

    const val LIVE_METRICS_TOGGLED = "live_metrics_toggled"
    const val CONTEXT_COMPACTED = "context_compacted"
    const val SUGGESTION_TAPPED = "suggestion_tapped"
}

/** Canonical event param names. Keep names in snake_case and ≤ 40 chars. */
object AnalyticsParams {
    const val MODEL_ID = "model_id"
    const val MODEL_NAME = "model_name"
    const val BACKEND = "backend"

    const val HAS_ATTACHMENT = "has_attachment"
    const val ATTACHMENT_COUNT = "attachment_count"
    const val ATTACHMENT_TYPES = "attachment_types"     // comma-separated

    const val DURATION_MS = "duration_ms"
    const val FIRST_TOKEN_LATENCY_MS = "first_token_latency_ms"
    const val TOKENS_GENERATED = "tokens_generated"
    const val TOKENS_PER_SECOND = "tokens_per_second"

    const val IS_REASONING = "is_reasoning"
    const val IS_REGENERATE = "is_regenerate"
    const val IS_RAG = "is_rag"
    const val MESSAGE_COUNT = "message_count"

    const val SOURCE = "source"                          // e.g. "drawer", "catalog"

    /** Extensión del archivo ("pdf", "txt"…). Nunca el nombre: puede llevar datos personales. */
    const val DOCUMENT_EXTENSION = "document_ext"
    const val DOCUMENT_SIZE_CHARS = "document_size_chars"
    const val CURRENT_MAX_TOKENS = "current_max_tokens"
    const val RECOMMENDED_MAX_TOKENS = "recommended_max_tokens"

    const val ERROR = "error"                            // short error category / message
    const val ERROR_CLASS = "error_class"                // exception simpleName

    const val THEME_MODE = "theme_mode"                  // LIGHT / DARK / SYSTEM

    const val MESSAGES_IMPORTED = "messages_imported"
    const val ATTACHMENTS_RESTORED = "attachments_restored"

    const val ENABLED = "enabled"
}

/** Canonical user-property names. */
object AnalyticsUserProperties {
    const val ACTIVE_MODEL_NAME = "active_model_name"
    const val THEME_MODE = "theme_mode"
}
