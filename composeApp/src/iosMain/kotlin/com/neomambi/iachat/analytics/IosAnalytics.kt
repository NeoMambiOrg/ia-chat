// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

@file:OptIn(ExperimentalNativeApi::class)

package com.neomambi.iachat.analytics

import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.CrashReporter
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook

/**
 * Firebase is linked into the Xcode target through SPM, not into the static
 * Kotlin framework, so the actual calls happen in Swift (`FirebaseBridge`
 * in iosApp). Param values are already coerced to String / Long / Double /
 * Boolean, the only types Firebase accepts.
 */
interface NativeAnalyticsBridge {
    fun logEvent(name: String, params: Map<String, Any>)
    fun setUserProperty(name: String, value: String?)
    fun setUserId(userId: String?)
    fun setCustomKey(key: String, value: Any)
    fun log(message: String)
    fun recordException(name: String, reason: String, stackTrace: String)
}

class IosAnalyticsService(
    private val bridge: NativeAnalyticsBridge,
) : AnalyticsService {

    override fun logEvent(name: String, params: Map<String, Any?>) {
        bridge.logEvent(name, params.coerced())
    }

    override fun logScreenView(screenName: String, screenClass: String?) {
        bridge.logEvent(
            "screen_view",
            buildMap {
                put("screen_name", screenName)
                if (screenClass != null) put("screen_class", screenClass)
            },
        )
    }

    override fun setUserProperty(name: String, value: String?) = bridge.setUserProperty(name, value)

    private fun Map<String, Any?>.coerced(): Map<String, Any> = buildMap {
        for ((key, raw) in this@coerced) {
            when (raw) {
                null -> Unit
                is String, is Boolean, is Long, is Double -> put(key, raw)
                is Int -> put(key, raw.toLong())
                is Float -> put(key, raw.toDouble())
                else -> put(key, raw.toString())
            }
        }
    }
}

class IosCrashReporter(
    private val bridge: NativeAnalyticsBridge,
) : CrashReporter {

    init {
        // Report uncaught Kotlin exceptions before the process goes down.
        setUnhandledExceptionHook { throwable -> record(throwable) }
    }

    override fun setUserId(userId: String?) = bridge.setUserId(userId)
    override fun setKey(key: String, value: String) = bridge.setCustomKey(key, value)
    override fun setKey(key: String, value: Long) = bridge.setCustomKey(key, value)
    override fun setKey(key: String, value: Boolean) = bridge.setCustomKey(key, value)
    override fun log(message: String) = bridge.log(message)
    override fun recordException(throwable: Throwable) = record(throwable)

    private fun record(throwable: Throwable) {
        bridge.recordException(
            name = throwable::class.qualifiedName ?: throwable::class.simpleName ?: "kotlin.Throwable",
            reason = throwable.message ?: "",
            stackTrace = throwable.stackTraceToString(),
        )
    }
}
