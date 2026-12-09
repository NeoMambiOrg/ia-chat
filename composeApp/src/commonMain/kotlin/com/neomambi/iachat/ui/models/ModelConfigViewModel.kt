// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neomambi.iachat.domain.analytics.AnalyticsEvents
import com.neomambi.iachat.domain.analytics.AnalyticsParams
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.CrashReporter
import com.neomambi.freedom.offlineai.inference.InferenceEngine
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.iachat.domain.repo.ModelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ModelConfigState(
    val model: ModelInfo? = null,
    val isLoading: Boolean = true,
    val isApplying: Boolean = false,
    val applied: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Backs the per-model configuration screen. Keeps the loaded [ModelInfo] in a
 * StateFlow so the form re-hydrates after rotation, and exposes
 * [isApplying] so the screen can render a blocking overlay while we save +
 * unload the engine. When [applied] flips true the screen pops itself.
 */
class ModelConfigViewModel(
    private val repo: ModelRepository,
    private val engine: InferenceEngine,
    private val analytics: AnalyticsService,
    private val crash: CrashReporter,
) : ViewModel() {

    private val _state = MutableStateFlow(ModelConfigState())
    val state: StateFlow<ModelConfigState> = _state.asStateFlow()

    private var loadedFor: String? = null

    fun load(modelId: String) {
        if (loadedFor == modelId) return
        loadedFor = modelId
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val model = repo.getById(modelId)
            _state.update {
                if (model == null) it.copy(
                    isLoading = false,
                    errorMessage = "Modelo no encontrado en la base de datos.",
                )
                else it.copy(isLoading = false, model = model)
            }
        }
    }

    /**
     * Persists the new config and, when this model is currently in memory,
     * unloads the engine so the next inference uses the updated parameters.
     * Surfaces the work via [isApplying] → callers render a blocking overlay
     * for the brief moment this takes, then close the screen on [applied].
     */
    fun save(updated: ModelInfo) {
        viewModelScope.launch {
            _state.update { it.copy(isApplying = true, errorMessage = null) }
            runCatching {
                repo.upsert(updated)
                if (engine.activeModelId() == updated.id) {
                    engine.unload()
                }
            }.onSuccess {
                analytics.logEvent(
                    name = AnalyticsEvents.MODEL_CONFIG_SAVED,
                    params = mapOf(
                        AnalyticsParams.MODEL_NAME to updated.name,
                        AnalyticsParams.BACKEND to updated.backend.name,
                        AnalyticsParams.CURRENT_MAX_TOKENS to updated.maxNumTokens,
                    ),
                )
                _state.update { it.copy(isApplying = false, applied = true, model = updated) }
            }.onFailure { t ->
                crash.recordException(t)
                _state.update {
                    it.copy(
                        isApplying = false,
                        errorMessage = "No se pudo aplicar la configuración: ${t.message ?: "error desconocido"}",
                    )
                }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun consumeApplied() {
        _state.update { it.copy(applied = false) }
    }
}
