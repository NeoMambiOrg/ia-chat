// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote

import com.neomambi.iachat.data.remote.dto.ModelManifestDto

/**
 * Loads the catalog of available models bundled with the app (typically a JSON
 * shipped under Android's res/raw or its KMP equivalent).
 */
interface LocalCatalogProvider {
    suspend fun load(): Result<ModelManifestDto>
}
