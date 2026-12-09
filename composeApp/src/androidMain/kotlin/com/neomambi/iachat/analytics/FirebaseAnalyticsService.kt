// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.neomambi.iachat.domain.analytics.AnalyticsService

/**
 * Firebase Analytics-backed implementation of [AnalyticsService].
 *
 * Firebase auto-initializes through the `google-services` gradle plugin's
 * generated ContentProvider, so this class can grab the singleton instance
 * eagerly at construction. Param coercion: Firebase only accepts
 * String / Long / Double / Boolean values in Bundle — we coerce other
 * numerics, stringify the rest, and drop nulls.
 */
class FirebaseAnalyticsService(
    context: Context,
) : AnalyticsService {

    // Eager singleton — Firebase guarantees thread-safe getInstance.
    private val analytics: FirebaseAnalytics = FirebaseAnalytics.getInstance(context)

    override fun logEvent(name: String, params: Map<String, Any?>) {
        val bundle = params.toBundle()
        analytics.logEvent(name, bundle)
    }

    override fun logScreenView(screenName: String, screenClass: String?) {
        analytics.logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                if (screenClass != null) {
                    putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
                }
            },
        )
    }

    override fun setUserProperty(name: String, value: String?) {
        analytics.setUserProperty(name, value)
    }

    private fun Map<String, Any?>.toBundle(): Bundle = Bundle().also { bundle ->
        for ((key, raw) in this) {
            when (val v = raw) {
                null -> { /* drop */ }
                is String -> bundle.putString(key, v)
                is Boolean -> bundle.putBoolean(key, v)
                is Int -> bundle.putLong(key, v.toLong())
                is Long -> bundle.putLong(key, v)
                is Float -> bundle.putDouble(key, v.toDouble())
                is Double -> bundle.putDouble(key, v)
                else -> bundle.putString(key, v.toString())
            }
        }
    }
}
