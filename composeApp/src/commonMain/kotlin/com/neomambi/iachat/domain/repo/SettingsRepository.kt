// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.repo

import com.neomambi.iachat.app.ThemeMode
import com.neomambi.iachat.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setServerUrl(url: String)
    suspend fun setAuthToken(token: String)
    suspend fun setDownloadDirUri(uri: String)
    suspend fun setActiveModelId(id: String?)
    suspend fun setContextWindowMessages(value: Int)
    suspend fun setDefaultTemperature(value: Float)
    suspend fun setDefaultTopK(value: Int)
    suspend fun setDefaultTopP(value: Float)
    suspend fun setDefaultMaxTokens(value: Int)
    suspend fun setEnableThinking(value: Boolean)
    suspend fun setEnableSpeculativeDecoding(value: Boolean)
    suspend fun setAutoCompactContext(value: Boolean)
    suspend fun setShowLiveMetrics(value: Boolean)
    suspend fun setLiveMetricsHintShown(value: Boolean)
}
