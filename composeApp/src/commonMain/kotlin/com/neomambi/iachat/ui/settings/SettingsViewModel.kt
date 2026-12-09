// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neomambi.iachat.app.ThemeMode
import com.neomambi.iachat.domain.analytics.AnalyticsEvents
import com.neomambi.iachat.domain.analytics.AnalyticsParams
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.AnalyticsUserProperties
import com.neomambi.iachat.domain.model.AppSettings
import com.neomambi.iachat.domain.repo.SettingsRepository
import com.neomambi.freedom.offlineai.storage.StorageLocator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repo: SettingsRepository,
    private val analytics: AnalyticsService,
    private val storage: StorageLocator,
) : ViewModel() {

    val state: StateFlow<AppSettings> = repo.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    /**
     * Displayable path of the active models folder, reactive to settings
     * changes. Default → absolute filesystem path; custom SAF folder →
     * decoded document id like `primary:Documents/MyModels`.
     */
    val modelsDisplayPath: StateFlow<String> = repo.settings
        .map { storage.modelsDisplayPath(it.downloadDirUri.takeIf { uri -> uri.isNotBlank() }) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = storage.modelsDisplayPath(null),
        )

    fun setThemeMode(mode: ThemeMode) = launch {
        repo.setThemeMode(mode)
        analytics.logEvent(
            name = AnalyticsEvents.THEME_CHANGED,
            params = mapOf(AnalyticsParams.THEME_MODE to mode.name),
        )
        analytics.setUserProperty(AnalyticsUserProperties.THEME_MODE, mode.name)
    }
    fun setServerUrl(url: String) = launch { repo.setServerUrl(url.trim()) }
    fun setAuthToken(token: String) = launch { repo.setAuthToken(token.trim()) }
    fun setDownloadDirUri(uri: String) = launch { repo.setDownloadDirUri(uri) }
    fun setContextWindowMessages(value: Int) = launch { repo.setContextWindowMessages(value) }
    fun setDefaultTemperature(value: Float) = launch { repo.setDefaultTemperature(value) }
    fun setDefaultTopK(value: Int) = launch { repo.setDefaultTopK(value) }
    fun setDefaultTopP(value: Float) = launch { repo.setDefaultTopP(value) }
    fun setDefaultMaxTokens(value: Int) = launch { repo.setDefaultMaxTokens(value) }
    fun setEnableThinking(value: Boolean) = launch { repo.setEnableThinking(value) }
    fun setEnableSpeculativeDecoding(value: Boolean) = launch { repo.setEnableSpeculativeDecoding(value) }
    fun setAutoCompactContext(value: Boolean) = launch { repo.setAutoCompactContext(value) }
    fun setShowLiveMetrics(value: Boolean) = launch {
        repo.setShowLiveMetrics(value)
        repo.setLiveMetricsHintShown(true)
    }

    private inline fun launch(crossinline block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
