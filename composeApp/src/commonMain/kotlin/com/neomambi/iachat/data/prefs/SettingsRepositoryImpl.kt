// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.neomambi.iachat.app.ThemeMode
import com.neomambi.iachat.domain.model.AppSettings
import com.neomambi.iachat.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val defaults = AppSettings()

    override val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromName(prefs[SettingsKeys.THEME_MODE]),
            serverUrl = prefs[SettingsKeys.SERVER_URL] ?: defaults.serverUrl,
            authToken = prefs[SettingsKeys.AUTH_TOKEN] ?: defaults.authToken,
            downloadDirUri = prefs[SettingsKeys.DOWNLOAD_DIR_URI] ?: defaults.downloadDirUri,
            activeModelId = prefs[SettingsKeys.ACTIVE_MODEL_ID]?.takeIf { it.isNotBlank() },
            contextWindowMessages = prefs[SettingsKeys.CONTEXT_WINDOW_MESSAGES] ?: defaults.contextWindowMessages,
            defaultTemperature = prefs[SettingsKeys.DEFAULT_TEMPERATURE] ?: defaults.defaultTemperature,
            defaultTopK = prefs[SettingsKeys.DEFAULT_TOP_K] ?: defaults.defaultTopK,
            defaultTopP = prefs[SettingsKeys.DEFAULT_TOP_P] ?: defaults.defaultTopP,
            defaultMaxTokens = prefs[SettingsKeys.DEFAULT_MAX_TOKENS] ?: defaults.defaultMaxTokens,
            enableThinking = prefs[SettingsKeys.ENABLE_THINKING] ?: defaults.enableThinking,
            enableSpeculativeDecoding = prefs[SettingsKeys.ENABLE_SPECULATIVE_DECODING] ?: defaults.enableSpeculativeDecoding,
            autoCompactContext = prefs[SettingsKeys.AUTO_COMPACT_CONTEXT] ?: defaults.autoCompactContext,
            showLiveMetrics = prefs[SettingsKeys.SHOW_LIVE_METRICS] ?: defaults.showLiveMetrics,
            liveMetricsHintShown = prefs[SettingsKeys.LIVE_METRICS_HINT_SHOWN] ?: defaults.liveMetricsHintShown,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) = edit { it[SettingsKeys.THEME_MODE] = mode.name }
    override suspend fun setServerUrl(url: String) = edit { it[SettingsKeys.SERVER_URL] = url }
    override suspend fun setAuthToken(token: String) = edit { it[SettingsKeys.AUTH_TOKEN] = token }
    override suspend fun setDownloadDirUri(uri: String) = edit { it[SettingsKeys.DOWNLOAD_DIR_URI] = uri }
    override suspend fun setActiveModelId(id: String?) = edit {
        if (id == null) it.remove(SettingsKeys.ACTIVE_MODEL_ID) else it[SettingsKeys.ACTIVE_MODEL_ID] = id
    }
    override suspend fun setContextWindowMessages(value: Int) = edit { it[SettingsKeys.CONTEXT_WINDOW_MESSAGES] = value }
    override suspend fun setDefaultTemperature(value: Float) = edit { it[SettingsKeys.DEFAULT_TEMPERATURE] = value }
    override suspend fun setDefaultTopK(value: Int) = edit { it[SettingsKeys.DEFAULT_TOP_K] = value }
    override suspend fun setDefaultTopP(value: Float) = edit { it[SettingsKeys.DEFAULT_TOP_P] = value }
    override suspend fun setDefaultMaxTokens(value: Int) = edit { it[SettingsKeys.DEFAULT_MAX_TOKENS] = value }
    override suspend fun setEnableThinking(value: Boolean) = edit { it[SettingsKeys.ENABLE_THINKING] = value }
    override suspend fun setEnableSpeculativeDecoding(value: Boolean) = edit { it[SettingsKeys.ENABLE_SPECULATIVE_DECODING] = value }
    override suspend fun setAutoCompactContext(value: Boolean) = edit { it[SettingsKeys.AUTO_COMPACT_CONTEXT] = value }
    override suspend fun setShowLiveMetrics(value: Boolean) = edit { it[SettingsKeys.SHOW_LIVE_METRICS] = value }
    override suspend fun setLiveMetricsHintShown(value: Boolean) = edit { it[SettingsKeys.LIVE_METRICS_HINT_SHOWN] = value }

    private suspend inline fun edit(crossinline block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit { block(it) }
    }
}
