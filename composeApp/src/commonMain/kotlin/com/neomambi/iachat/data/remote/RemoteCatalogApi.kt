// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote

import com.neomambi.iachat.data.remote.dto.ModelManifestDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import com.neomambi.iachat.getPlatform
import kotlinx.serialization.json.Json

/**
 * Fetches the canonical catalog from the Neo Mambí backend. Lives next to but
 * separate from [ManifestApi] (which targets the user-configured download
 * server): this endpoint is fixed for the app and reflects what the team
 * publishes, while ManifestApi serves custom/internal deployments.
 *
 * Important: we do NOT use Ktor's auto-`body<ModelManifestDto>()` on the
 * response, because Ktor's default `expectSuccess = false` would happily
 * deserialize a 401/404 error envelope into a manifest with zero models —
 * which would then wipe the local catalog via [CatalogRepository.syncFromManifest].
 * Instead we check the status code first and only parse on 2xx.
 */
class RemoteCatalogApi(
    private val httpClient: HttpClient,
) {
    suspend fun fetch(): Result<ModelManifestDto> = runCatching {
        getPlatform().debugCatalogOverride()?.let { return@runCatching overrideJson.decodeFromString(ModelManifestDto.serializer(), it) }
        val response: HttpResponse = httpClient.get(ENDPOINT) {
            accept(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) {
            // Surface the upstream error verbatim so logs reveal auth / outage
            // problems immediately instead of pretending the catalog is empty.
            val snippet = runCatching { response.bodyAsText().take(200) }.getOrDefault("")
            throw IllegalStateException("HTTP ${response.status.value}: $snippet")
        }
        response.body<ModelManifestDto>()
    }

    private companion object {
        val overrideJson = Json { ignoreUnknownKeys = true }

        // v=2 is the catalog for the LiteRT-LM 0.18 runtime. Its model files
        // carry chat templates the old runtime can't read, and the old files
        // crash on the new one, so each app version asks for its own.
        const val ENDPOINT = "https://api.neomambi.com/iachat/models?v=2"
    }
}
