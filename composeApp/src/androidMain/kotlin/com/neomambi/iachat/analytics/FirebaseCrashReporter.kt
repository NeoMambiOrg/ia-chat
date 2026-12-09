// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.analytics

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.neomambi.iachat.domain.analytics.CrashReporter

/**
 * Firebase Crashlytics-backed [CrashReporter]. Crashlytics auto-initializes
 * via its ContentProvider, so we can fetch the singleton at construction
 * time without touching Firebase init.
 *
 * Uncaught exceptions are captured automatically by the SDK. The methods
 * here are for caught exceptions we want to surface as non-fatals,
 * breadcrumbs that ride along with the next crash, and sticky keys that
 * narrow down repro steps (active model, current conversation, etc).
 */
class FirebaseCrashReporter : CrashReporter {

    private val crashlytics: FirebaseCrashlytics = FirebaseCrashlytics.getInstance()

    override fun setUserId(userId: String?) {
        // Crashlytics doesn't accept null; pass empty string to "clear".
        crashlytics.setUserId(userId ?: "")
    }

    override fun setKey(key: String, value: String) {
        crashlytics.setCustomKey(key, value)
    }

    override fun setKey(key: String, value: Long) {
        crashlytics.setCustomKey(key, value)
    }

    override fun setKey(key: String, value: Boolean) {
        crashlytics.setCustomKey(key, value)
    }

    override fun log(message: String) {
        crashlytics.log(message)
    }

    override fun recordException(throwable: Throwable) {
        crashlytics.recordException(throwable)
    }
}
