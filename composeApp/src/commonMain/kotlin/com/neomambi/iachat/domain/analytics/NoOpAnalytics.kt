// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.analytics

/**
 * Used when the build has no Firebase configuration (every build made from
 * the public repository): nothing is collected or sent.
 */
object NoOpAnalyticsService : AnalyticsService {
    override fun logEvent(name: String, params: Map<String, Any?>) = Unit
    override fun logScreenView(screenName: String, screenClass: String?) = Unit
    override fun setUserProperty(name: String, value: String?) = Unit
}

object NoOpCrashReporter : CrashReporter {
    override fun setUserId(userId: String?) = Unit
    override fun setKey(key: String, value: String) = Unit
    override fun setKey(key: String, value: Long) = Unit
    override fun setKey(key: String, value: Boolean) = Unit
    override fun log(message: String) = Unit
    override fun recordException(throwable: Throwable) = Unit
}
