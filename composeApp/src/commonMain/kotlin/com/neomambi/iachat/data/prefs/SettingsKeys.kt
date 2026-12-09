// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.prefs

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

internal object SettingsKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SERVER_URL = stringPreferencesKey("server_url")
    val AUTH_TOKEN = stringPreferencesKey("auth_token")
    val DOWNLOAD_DIR_URI = stringPreferencesKey("download_dir_uri")
    val ACTIVE_MODEL_ID = stringPreferencesKey("active_model_id")
    val CONTEXT_WINDOW_MESSAGES = intPreferencesKey("context_window_messages")
    val DEFAULT_TEMPERATURE = floatPreferencesKey("default_temperature")
    val DEFAULT_TOP_K = intPreferencesKey("default_top_k")
    val DEFAULT_TOP_P = floatPreferencesKey("default_top_p")
    val DEFAULT_MAX_TOKENS = intPreferencesKey("default_max_tokens")
    val ENABLE_THINKING = booleanPreferencesKey("enable_thinking")
    val ENABLE_SPECULATIVE_DECODING = booleanPreferencesKey("enable_speculative_decoding")
    val AUTO_COMPACT_CONTEXT = booleanPreferencesKey("auto_compact_context")
    val SHOW_LIVE_METRICS = booleanPreferencesKey("show_live_metrics")
    val LIVE_METRICS_HINT_SHOWN = booleanPreferencesKey("live_metrics_hint_shown")
}
