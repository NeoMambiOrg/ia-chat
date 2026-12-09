// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.koin.compose.koinInject

/**
 * Logs a `screen_view` event the first time this composable enters the
 * composition (or whenever [screenName] changes). Drop a single call at
 * the top of each screen-level composable and Firebase will start
 * populating its retention / funnel reports.
 *
 * No-args fetch of [AnalyticsService] via Koin so screens don't have to
 * thread it through their state.
 */
@Composable
fun TrackScreen(
    screenName: String,
    screenClass: String? = null,
) {
    val analytics: AnalyticsService = koinInject()
    LaunchedEffect(screenName, screenClass) {
        analytics.logScreenView(screenName = screenName, screenClass = screenClass)
    }
}
