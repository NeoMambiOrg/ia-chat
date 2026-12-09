// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.download

import com.neomambi.freedom.offlineai.download.CavsSource
import com.neomambi.freedom.offlineai.download.DownloadEvent
import com.neomambi.freedom.offlineai.download.DownloadEventListener
import com.neomambi.freedom.offlineai.download.DownloadedModelStore
import com.neomambi.freedom.offlineai.download.DownloadedModels
import com.neomambi.freedom.offlineai.download.ModelDownloadRequest
import com.neomambi.freedom.offlineai.model.ModelBackend
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.SamplerDefaults
import com.neomambi.iachat.data.db.dao.ModelDao
import com.neomambi.iachat.data.remote.dto.ModelDto
import com.neomambi.iachat.data.repo.toEntity
import com.neomambi.iachat.domain.analytics.AnalyticsEvents
import com.neomambi.iachat.domain.analytics.AnalyticsParams
import com.neomambi.iachat.domain.analytics.AnalyticsService
import kotlinx.serialization.json.Json

/** Catalogue entry → SDK download request; relative URLs are joined to [serverUrl]. */
fun ModelDto.toDownloadRequest(serverUrl: String): ModelDownloadRequest = ModelDownloadRequest(
    id = id,
    name = name,
    fileName = fileName,
    url = DownloadedModels.resolveUrl(serverUrl, url),
    version = version,
    sizeBytes = sizeBytes,
    sha256 = sha256,
    backend = runCatching { ModelBackend.valueOf(backend) }.getOrDefault(ModelBackend.CPU),
    maxNumTokens = maxNumTokens,
    sampler = SamplerDefaults(sampler.topK, sampler.topP, sampler.temperature),
    supportImage = supportImage,
    supportAudio = supportAudio,
    description = description,
    license = license,
    cavs = cavs?.let { CavsSource(hub = it.hub, namespace = it.namespace, key = it.key, version = it.version) },
    mirrors = mirrors.map { DownloadedModels.resolveUrl(serverUrl, it) },
)

/** Registers finished downloads in the app database. */
class RoomDownloadedModelStore(
    private val dao: ModelDao,
    private val json: Json,
) : DownloadedModelStore {
    override suspend fun onModelDownloaded(model: ModelInfo) {
        dao.upsert(model.toEntity(json))
    }
}

/** Forwards SDK download events to the app's analytics, with the same event names as before. */
class AnalyticsDownloadEvents(
    private val analytics: AnalyticsService,
) : DownloadEventListener {
    override fun onEvent(event: DownloadEvent) {
        val name = when (event.type) {
            DownloadEvent.Type.COMPLETED -> AnalyticsEvents.MODEL_DOWNLOAD_COMPLETED
            DownloadEvent.Type.PAUSED -> AnalyticsEvents.MODEL_DOWNLOAD_PAUSED
            DownloadEvent.Type.CANCELLED -> AnalyticsEvents.MODEL_DOWNLOAD_CANCELLED
            DownloadEvent.Type.FAILED -> AnalyticsEvents.MODEL_DOWNLOAD_FAILED
        }
        analytics.logEvent(
            name = name,
            params = mapOf(
                AnalyticsParams.MODEL_ID to event.modelId,
                AnalyticsParams.MODEL_NAME to event.modelName,
                AnalyticsParams.ERROR to event.reason,
            ),
        )
    }
}
