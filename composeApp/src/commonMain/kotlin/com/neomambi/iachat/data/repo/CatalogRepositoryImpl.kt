// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.repo

import com.neomambi.iachat.data.db.dao.CatalogModelDao
import com.neomambi.iachat.data.db.entities.CatalogModelEntity
import com.neomambi.iachat.data.remote.dto.CatalogCavsDto
import com.neomambi.iachat.data.remote.dto.CatalogModelDto
import com.neomambi.iachat.data.remote.dto.DefaultConfigDto
import com.neomambi.iachat.data.remote.dto.ModelManifestDto
import com.neomambi.iachat.domain.repo.CatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class CatalogRepositoryImpl(
    private val dao: CatalogModelDao,
    private val json: Json,
) : CatalogRepository {

    override fun observeAll(): Flow<List<CatalogModelDto>> =
        dao.observeAll().map { rows -> rows.map { it.toDto(json) } }

    override suspend fun count(): Int = dao.count()

    @OptIn(ExperimentalTime::class)
    override suspend fun syncFromManifest(manifest: ModelManifestDto) {
        // Treat an empty manifest as "no update" rather than "delete everything".
        // The backend might 200-with-empty when something is wrong upstream
        // (auth, version skew, partial outage). Wiping the local catalog in
        // that case would leave the user with a blank "Añadir modelo" screen
        // — keep the last known good rows instead.
        if (manifest.models.isEmpty()) {
            println("[CatalogRepository] empty manifest received — preserving existing catalog")
            return
        }
        val now = Clock.System.now().toEpochMilliseconds()
        val entities = manifest.models.map { it.toEntity(json, lastSyncedAt = now) }
        dao.replaceAll(entities)
    }
}

/**
 * Stable identifier for a catalog entry. Mirrors the convention used by
 * [com.neomambi.iachat.data.remote.dto.toDownloadDto] so the same catalog
 * model and its corresponding installed [com.neomambi.freedom.offlineai.model.ModelInfo]
 * share an id when downloaded.
 */
private fun catalogId(modelId: String, modelFile: String): String =
    "${modelId.replace('/', '_').replace(' ', '_')}__${modelFile.substringBeforeLast('.')}"

private fun CatalogModelDto.toEntity(json: Json, lastSyncedAt: Long): CatalogModelEntity =
    CatalogModelEntity(
        id = catalogId(modelId, modelFile),
        name = name,
        modelId = modelId,
        modelFile = modelFile,
        description = description,
        sizeInBytes = sizeInBytes,
        minDeviceMemoryInGb = minDeviceMemoryInGb,
        commitHash = commitHash,
        llmSupportImage = llmSupportImage,
        llmSupportAudio = llmSupportAudio,
        configTopK = defaultConfig.topK,
        configTopP = defaultConfig.topP,
        configTemperature = defaultConfig.temperature,
        configMaxTokens = defaultConfig.maxTokens,
        configAccelerators = defaultConfig.accelerators,
        taskTypesJson = json.encodeToString(taskTypes),
        bestForTaskTypesJson = json.encodeToString(bestForTaskTypes),
        lastSyncedAt = lastSyncedAt,
        sha256 = sha256,
        directUrl = directUrl,
        cavsJson = cavs?.let { json.encodeToString(CatalogCavsDto.serializer(), it) },
    )

private fun CatalogModelEntity.toDto(json: Json): CatalogModelDto =
    CatalogModelDto(
        name = name,
        modelId = modelId,
        modelFile = modelFile,
        description = description,
        sizeInBytes = sizeInBytes,
        minDeviceMemoryInGb = minDeviceMemoryInGb,
        commitHash = commitHash,
        llmSupportImage = llmSupportImage,
        llmSupportAudio = llmSupportAudio,
        defaultConfig = DefaultConfigDto(
            topK = configTopK,
            topP = configTopP,
            temperature = configTemperature,
            maxTokens = configMaxTokens,
            accelerators = configAccelerators,
        ),
        taskTypes = runCatching {
            json.decodeFromString<List<String>>(taskTypesJson)
        }.getOrDefault(emptyList()),
        bestForTaskTypes = runCatching {
            json.decodeFromString<List<String>>(bestForTaskTypesJson)
        }.getOrDefault(emptyList()),
        sha256 = sha256,
        directUrl = directUrl,
        cavs = cavsJson?.let { runCatching { json.decodeFromString(CatalogCavsDto.serializer(), it) }.getOrNull() },
    )
