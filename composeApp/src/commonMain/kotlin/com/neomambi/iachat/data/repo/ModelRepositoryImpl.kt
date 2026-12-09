// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.repo

import com.neomambi.iachat.data.db.dao.ModelDao
import com.neomambi.iachat.data.db.entities.ModelEntity
import com.neomambi.freedom.offlineai.model.ModelBackend
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.ModelSource
import com.neomambi.freedom.offlineai.model.SamplerDefaults
import com.neomambi.iachat.domain.repo.ModelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ModelRepositoryImpl(
    private val dao: ModelDao,
    private val json: Json,
    private val fileDeleter: (String) -> Boolean,
) : ModelRepository {

    override fun observeAll(): Flow<List<ModelInfo>> = dao.observeAll().map { rows ->
        rows.map { it.toDomain(json) }
    }

    override suspend fun getById(id: String): ModelInfo? = dao.getById(id)?.toDomain(json)

    override suspend fun upsert(model: ModelInfo) {
        dao.upsert(model.toEntity(json))
    }

    override suspend fun delete(model: ModelInfo): Result<Unit> = runCatching {
        fileDeleter(model.localPath)
        dao.deleteById(model.id)
    }

    override suspend fun replaceLocalFile(
        model: ModelInfo,
        newPath: String,
        fileName: String,
        sizeBytes: Long,
    ): Result<ModelInfo> = runCatching {
        if (model.localPath.isNotBlank() && model.localPath != newPath) {
            fileDeleter(model.localPath)
        }
        val updated = model.copy(
            localPath = newPath,
            fileName = fileName,
            sizeBytes = sizeBytes,
        )
        dao.upsert(updated.toEntity(json))
        updated
    }
}

internal fun ModelEntity.toDomain(json: Json): ModelInfo = ModelInfo(
    id = id,
    name = name,
    version = version,
    fileName = fileName,
    localPath = localPath,
    sizeBytes = sizeBytes,
    source = runCatching { ModelSource.valueOf(source) }.getOrDefault(ModelSource.IMPORT),
    sha256 = sha256,
    backend = runCatching { ModelBackend.valueOf(backend) }.getOrDefault(ModelBackend.CPU),
    maxNumTokens = maxNumTokens,
    sampler = runCatching { json.decodeFromString<SamplerDefaults>(samplerDefaultsJson) }.getOrDefault(SamplerDefaults()),
    supportImage = supportImage,
    supportAudio = supportAudio,
    description = description,
    license = license,
    createdAt = createdAt,
)

internal fun ModelInfo.toEntity(json: Json): ModelEntity = ModelEntity(
    id = id,
    name = name,
    version = version,
    fileName = fileName,
    localPath = localPath,
    sizeBytes = sizeBytes,
    source = source.name,
    sha256 = sha256,
    backend = backend.name,
    maxNumTokens = maxNumTokens,
    samplerDefaultsJson = json.encodeToString(sampler),
    supportImage = supportImage,
    supportAudio = supportAudio,
    description = description,
    license = license,
    createdAt = createdAt,
)
