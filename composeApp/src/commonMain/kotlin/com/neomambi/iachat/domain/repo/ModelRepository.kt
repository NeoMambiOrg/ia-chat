// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.repo

import com.neomambi.freedom.offlineai.model.ModelInfo
import kotlinx.coroutines.flow.Flow

interface ModelRepository {
    fun observeAll(): Flow<List<ModelInfo>>
    suspend fun getById(id: String): ModelInfo?
    suspend fun upsert(model: ModelInfo)
    suspend fun delete(model: ModelInfo): Result<Unit>

    /** Swaps the underlying file of an existing model entry, keeping its id and config. */
    suspend fun replaceLocalFile(
        model: ModelInfo,
        newPath: String,
        fileName: String,
        sizeBytes: Long,
    ): Result<ModelInfo>
}
