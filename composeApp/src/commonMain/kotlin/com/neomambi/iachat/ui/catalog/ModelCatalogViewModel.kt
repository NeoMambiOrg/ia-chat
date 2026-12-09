// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.catalog

import com.neomambi.iachat.data.download.toDownloadRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neomambi.iachat.data.remote.RemoteCatalogApi
import com.neomambi.iachat.data.remote.dto.CatalogModelDto
import com.neomambi.iachat.data.remote.dto.ModelDto
import com.neomambi.iachat.data.remote.dto.toDownloadDto
import com.neomambi.iachat.domain.analytics.AnalyticsEvents
import com.neomambi.iachat.domain.analytics.AnalyticsParams
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.freedom.offlineai.download.DownloadOrchestrator
import com.neomambi.freedom.offlineai.download.DownloadStatus
import com.neomambi.iachat.domain.repo.CatalogRepository
import com.neomambi.iachat.domain.repo.ModelRepository
import com.neomambi.iachat.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CatalogEntry(
    val dto: ModelDto,
    val model: CatalogModelDto,
    val status: DownloadStatus,
    val installed: Boolean,
    /** Installed from the catalog, but the catalog now pins a different file. */
    val updateAvailable: Boolean = false,
)

data class CatalogScreenState(
    val entries: List<CatalogEntry> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class ModelCatalogViewModel(
    private val catalogRepo: CatalogRepository,
    private val remoteApi: RemoteCatalogApi,
    private val orchestrator: DownloadOrchestrator,
    private val modelRepo: ModelRepository,
    private val settings: SettingsRepository,
    private val analytics: AnalyticsService,
) : ViewModel() {

    private val transient = MutableStateFlow(Transient())

    val state: StateFlow<CatalogScreenState> = combine(
        catalogRepo.observeAll(),
        modelRepo.observeAll(),
        orchestrator.observeAll(),
        transient,
    ) { catalogModels, locals, downloads, t ->
        val installedIds = locals.map { it.id }.toSet()
        val localsById = locals.associateBy { it.id }
        val installedFileNames = locals.map { it.fileName }.toSet()
        // Index every local by its normalized name AND its normalized file name —
        // an imported model often has `name = <file-name>` but the user can also
        // rename it, so we accept either side matching either side of the catalog.
        val installedNormNames = locals
            .flatMap { listOf(it.name, it.fileName) }
            .map { it.normalizeModelName() }
            .filter { it.isNotEmpty() }
            .toSet()
        val allEntries = catalogModels.map { model ->
            val dto = model.toDownloadDto()
            val catalogNameNorm = dto.name.normalizeModelName()
            val catalogFileNorm = dto.fileName.normalizeModelName()
            val isInstalled = dto.id in installedIds ||
                dto.fileName in installedFileNames ||
                catalogNameNorm in installedNormNames ||
                catalogFileNorm in installedNormNames
            CatalogEntry(
                dto = dto,
                model = model,
                status = downloads[dto.id] ?: DownloadStatus.Idle(dto.id),
                installed = isInstalled,
                updateAvailable = localsById[dto.id]?.let { isUpdateAvailable(it, dto) } == true,
            )
        }
        val filtered = allEntries.filter { it.matches(t.query) }
        CatalogScreenState(
            entries = filtered,
            totalCount = allEntries.size,
            query = t.query,
            isLoading = t.isLoading,
            errorMessage = t.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogScreenState(),
    )

    /**
     * Manually re-fetch the catalog from the backend. The app-start path
     * already does this via [com.neomambi.iachat.domain.catalog.CatalogBootstrap];
     * this hook lets the user trigger an explicit refresh from the UI.
     */
    fun refresh() {
        viewModelScope.launch {
            transient.update { it.copy(isLoading = true, errorMessage = null) }
            remoteApi.fetch()
                .onSuccess { manifest -> catalogRepo.syncFromManifest(manifest) }
                .onFailure { t ->
                    transient.update {
                        it.copy(errorMessage = "No se pudo actualizar el catálogo: ${t.message}")
                    }
                }
            transient.update { it.copy(isLoading = false) }
        }
    }

    fun setQuery(q: String) {
        transient.update { it.copy(query = q) }
    }

    fun download(dto: ModelDto) {
        viewModelScope.launch {
            val s = settings.settings.first()
            orchestrator.enqueue(dto.toDownloadRequest(s.serverUrl), s.authToken)
            analytics.logEvent(
                name = AnalyticsEvents.MODEL_DOWNLOADED,
                params = mapOf(
                    AnalyticsParams.MODEL_NAME to dto.name,
                    AnalyticsParams.MODEL_ID to dto.id,
                    AnalyticsParams.BACKEND to dto.backend,
                ),
            )
        }
    }

    fun cancel(modelId: String) = orchestrator.cancel(modelId)

    fun clearError() {
        transient.update { it.copy(errorMessage = null) }
    }

    private fun CatalogEntry.matches(q: String): Boolean {
        if (q.isBlank()) return true
        val needle = q.trim().lowercase()
        return model.name.lowercase().contains(needle) ||
            model.modelId.lowercase().contains(needle) ||
            model.modelFile.lowercase().contains(needle) ||
            (model.description?.lowercase()?.contains(needle) == true) ||
            model.taskTypes.any { it.lowercase().contains(needle) } ||
            model.bestForTaskTypes.any { it.lowercase().contains(needle) } ||
            model.defaultConfig.accelerators.lowercase().contains(needle)
    }

    private data class Transient(
        val query: String = "",
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
    )
}

/**
 * Canonicalizes a model name for "same model" comparisons. Drops the trailing
 * file extension when present (e.g. `.litertlm`, `.task`, `.tflite`, `.gguf`),
 * lowercases, trims whitespace and collapses internal whitespace runs to a
 * single space. With this we can tell that "Gemma 3n 2B IT", "gemma 3n 2b it"
 * and "gemma-3n-2b-it.litertlm" likely refer to the same model.
 *
 * Note: we intentionally do NOT strip punctuation like `-` or `_`, because
 * those often distinguish variants (e.g. `qwen3-1.7b` vs `qwen3-4b`).
 */
private fun String.normalizeModelName(): String {
    val withoutExt = run {
        val dot = lastIndexOf('.')
        if (dot > 0 && dot < lastIndex) {
            val ext = substring(dot + 1)
            if (ext.length in 1..8 && ext.all { it.isLetterOrDigit() }) {
                substring(0, dot)
            } else this
        } else this
    }
    return withoutExt.trim().lowercase().replace(Regex("\\s+"), " ")
}
