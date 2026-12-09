// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.analytics

/**
 * Platform-agnostic crash reporter. The Android implementation pipes into
 * Firebase Crashlytics. Crashlytics catches uncaught exceptions
 * automatically — this interface is for the cases where we catch the
 * exception ourselves (engine errors, network failures, parse failures)
 * but still want them surfaced as non-fatals in the dashboard.
 *
 * NEVER log raw conversation content / user input via [log] or [recordException]
 * — Crashlytics persists those payloads, and they'd leak PII.
 */
interface CrashReporter {
    /** Identifies the current user/session for tying crashes together. */
    fun setUserId(userId: String?)

    /** Sticky key-value attached to every subsequent crash report. */
    fun setKey(key: String, value: String)
    fun setKey(key: String, value: Long)
    fun setKey(key: String, value: Boolean)

    /** Breadcrumb shown in the next crash's "Logs" tab. */
    fun log(message: String)

    /** Records a non-fatal exception (a crash that didn't kill the app). */
    fun recordException(throwable: Throwable)
}

/** Canonical crashlytics key names so different surfaces stay consistent. */
object CrashKeys {
    const val ACTIVE_MODEL_ID = "active_model_id"
    const val ACTIVE_MODEL_NAME = "active_model_name"
    const val ACTIVE_CONVERSATION_ID = "active_conversation_id"
    const val LAST_ACTION = "last_action"
}
