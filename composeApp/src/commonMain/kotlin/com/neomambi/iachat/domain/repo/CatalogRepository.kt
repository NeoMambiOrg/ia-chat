// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.repo

import com.neomambi.iachat.data.remote.dto.CatalogModelDto
import com.neomambi.iachat.data.remote.dto.ModelManifestDto
import kotlinx.coroutines.flow.Flow

/**
 * Source of truth for the catalog of "models the user can pick to download".
 * The catalog lives in the local DB; the underlying manifest can be re-synced
 * from a bundled asset (first launch) or from the remote endpoint (every
 * subsequent start). Installed models are tracked separately via
 * [ModelRepository] — removing an entry here does NOT touch downloaded files.
 */
interface CatalogRepository {
    fun observeAll(): Flow<List<CatalogModelDto>>
    suspend fun count(): Int

    /**
     * Replaces the catalog wholesale with the contents of [manifest]: adds
     * any new entries, updates the metadata of existing ones, and removes
     * those absent from the manifest. Atomic — observers won't see a half
     * state mid-sync.
     */
    suspend fun syncFromManifest(manifest: ModelManifestDto)
}
