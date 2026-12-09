// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote

import com.neomambi.iachat.data.remote.dto.ModelManifestDto
import kotlinx.serialization.json.Json
import neomambiiachat.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Reads the bundled `models.json` shipped under
 * `composeApp/src/commonMain/composeResources/files/models.json`.
 */
class AssetCatalogProvider(
    private val json: Json,
) : LocalCatalogProvider {

    @OptIn(ExperimentalResourceApi::class)
    override suspend fun load(): Result<ModelManifestDto> {
        return try {
            val bytes = Res.readBytes("files/models.json")
            val text = bytes.decodeToString()
            println("[Catalog] models.json read OK, ${bytes.size} bytes")
            val parsed = json.decodeFromString<ModelManifestDto>(text)
            println("[Catalog] parsed ${parsed.models.size} models")
            Result.success(parsed)
        } catch (t: Throwable) {
            println("[Catalog] FAILED to load: ${t::class.simpleName} ${t.message}")
            t.printStackTrace()
            Result.failure(t)
        }
    }
}
