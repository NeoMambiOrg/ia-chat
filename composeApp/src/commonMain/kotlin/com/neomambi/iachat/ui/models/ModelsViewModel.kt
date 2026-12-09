// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.models

import com.neomambi.iachat.data.download.toDownloadRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neomambi.iachat.data.remote.ManifestApi
import com.neomambi.iachat.data.remote.dto.ModelDto
import com.neomambi.iachat.domain.analytics.AnalyticsEvents
import com.neomambi.iachat.domain.analytics.AnalyticsParams
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.CrashReporter
import com.neomambi.freedom.offlineai.download.DownloadOrchestrator
import com.neomambi.freedom.offlineai.download.DownloadStatus
import com.neomambi.freedom.offlineai.inference.InferenceEngine
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.ModelSource
import com.neomambi.iachat.domain.repo.ModelRepository
import com.neomambi.iachat.domain.repo.SettingsRepository
import com.neomambi.freedom.offlineai.storage.ImportProgress
import com.neomambi.freedom.offlineai.storage.ModelImporter
import com.neomambi.iachat.domain.storage.ModelSharer
import com.neomambi.freedom.offlineai.storage.StorageLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

data class AvailableModel(
    val dto: ModelDto,
    val status: DownloadStatus,
)

data class ModelsScreenState(
    val locals: List<ModelInfo> = emptyList(),
    val available: List<AvailableModel> = emptyList(),
    val isFetchingManifest: Boolean = false,
    val isImporting: Boolean = false,
    val importProgress: Float? = null,
    val errorMessage: String? = null,
    val serverConfigured: Boolean = false,
)

class ModelsViewModel(
    private val repo: ModelRepository,
    private val importer: ModelImporter,
    private val sharer: ModelSharer,
    @Suppress("unused") private val storage: StorageLocator,
    private val settings: SettingsRepository,
    private val manifestApi: ManifestApi,
    private val orchestrator: DownloadOrchestrator,
    private val engine: InferenceEngine,
    private val analytics: AnalyticsService,
    private val crash: CrashReporter,
) : ViewModel() {

    private val manifestModels = MutableStateFlow<List<ModelDto>>(emptyList())
    private val transient = MutableStateFlow(TransientUi())

    val state: StateFlow<ModelsScreenState> = combine(
        repo.observeAll(),
        manifestModels,
        orchestrator.observeAll(),
        transient,
        settings.settings,
    ) { locals, manifest, downloads, t, s ->
        val localIds = locals.map { it.id }.toSet()
        val available = manifest
            .filter { it.id !in localIds }
            .map { dto -> AvailableModel(dto, downloads[dto.id] ?: DownloadStatus.Idle(dto.id)) }
        ModelsScreenState(
            locals = locals,
            available = available,
            isFetchingManifest = t.isFetching,
            isImporting = t.isImporting,
            importProgress = t.importProgress,
            errorMessage = t.errorMessage,
            serverConfigured = s.serverUrl.isNotBlank(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ModelsScreenState(),
    )

    fun refreshManifest() {
        // Remote manifest fetching is now handled by the dedicated catalog screen,
        // which reads the bundled `models.json` (and can be extended to merge with
        // a remote source). This entry point is kept as a no-op stub for backward
        // compatibility with any old call sites.
    }

    fun import(uri: String, displayName: String) {
        viewModelScope.launch {
            transient.update { it.copy(isImporting = true, importProgress = null, errorMessage = null) }
            importer.importFromUri(uri, displayName).collect { p: ImportProgress ->
                if (p.error != null) {
                    transient.update { it.copy(isImporting = false, importProgress = null, errorMessage = p.error) }
                    return@collect
                }
                if (p.totalBytes > 0) {
                    transient.update {
                        it.copy(importProgress = (p.bytesCopied.toDouble() / p.totalBytes).toFloat().coerceIn(0f, 1f))
                    }
                }
                val resultPath = p.resultPath
                if (p.done && resultPath != null) {
                    val name = displayName.ifBlank { resultPath.substringAfterLast('/') }
                    val model = ModelInfo(
                        id = "imp_${Random.nextLong().toString(16)}",
                        name = name,
                        version = "local",
                        fileName = resultPath.substringAfterLast('/'),
                        localPath = resultPath,
                        sizeBytes = p.bytesCopied,
                        source = ModelSource.IMPORT,
                        // 20k tokens covers most chat use cases without spiking
                        // memory pressure during engine load. Power users can
                        // bump it from the per-model config screen.
                        maxNumTokens = 20_000,
                        createdAt = nowMs(),
                    )
                    repo.upsert(model)
                    analytics.logEvent(
                        name = AnalyticsEvents.MODEL_IMPORTED,
                        params = mapOf(
                            AnalyticsParams.MODEL_NAME to model.name,
                            AnalyticsParams.SOURCE to "user_file",
                        ),
                    )
                    transient.update { it.copy(isImporting = false, importProgress = null) }
                }
            }
        }
    }

    fun download(dto: ModelDto) {
        viewModelScope.launch {
            val s = settings.settings.first()
            if (s.serverUrl.isBlank()) {
                transient.update { it.copy(errorMessage = "Configura la URL del servidor en Ajustes.") }
                return@launch
            }
            orchestrator.enqueue(dto.toDownloadRequest(s.serverUrl), s.authToken)
        }
    }

    fun cancelDownload(modelId: String) = orchestrator.cancel(modelId)

    fun saveModelConfig(updated: ModelInfo) {
        viewModelScope.launch {
            repo.upsert(updated)
            // If this model is currently loaded in the engine, drop it so the next chat
            // send re-loads it with the new parameters.
            if (engine.activeModelId() == updated.id) {
                engine.unload()
            }
        }
    }

    fun reimport(model: ModelInfo, uri: String, displayName: String) {
        viewModelScope.launch {
            transient.update { it.copy(isImporting = true, importProgress = null, errorMessage = null) }
            importer.importFromUri(uri, displayName).collect { p: ImportProgress ->
                if (p.error != null) {
                    transient.update { it.copy(isImporting = false, importProgress = null, errorMessage = p.error) }
                    return@collect
                }
                if (p.totalBytes > 0) {
                    transient.update {
                        it.copy(importProgress = (p.bytesCopied.toDouble() / p.totalBytes).toFloat().coerceIn(0f, 1f))
                    }
                }
                val resultPath = p.resultPath
                if (p.done && resultPath != null) {
                    val newName = resultPath.substringAfterLast('/')
                    repo.replaceLocalFile(
                        model = model,
                        newPath = resultPath,
                        fileName = newName,
                        sizeBytes = p.bytesCopied,
                    ).onSuccess { updated ->
                        if (engine.activeModelId() == updated.id) {
                            engine.unload()
                        }
                    }.onFailure { t ->
                        transient.update { it.copy(errorMessage = "No se pudo reemplazar el archivo: ${t.message}") }
                    }
                    transient.update { it.copy(isImporting = false, importProgress = null) }
                }
            }
        }
    }

    fun share(model: ModelInfo) {
        viewModelScope.launch {
            sharer.share(model.localPath, model.name).onFailure { t ->
                transient.update { it.copy(errorMessage = t.message) }
            }
        }
    }

    fun delete(model: ModelInfo) {
        viewModelScope.launch {
            repo.delete(model).onSuccess {
                analytics.logEvent(
                    name = AnalyticsEvents.MODEL_DELETED,
                    params = mapOf(
                        AnalyticsParams.MODEL_NAME to model.name,
                        AnalyticsParams.SOURCE to model.source.name,
                    ),
                )
            }.onFailure { t ->
                crash.recordException(t)
                transient.update { it.copy(errorMessage = t.message) }
            }
        }
    }

    fun clearError() {
        transient.update { it.copy(errorMessage = null) }
    }

    @OptIn(ExperimentalTime::class)
    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    private data class TransientUi(
        val isFetching: Boolean = false,
        val isImporting: Boolean = false,
        val importProgress: Float? = null,
        val errorMessage: String? = null,
    )
}
