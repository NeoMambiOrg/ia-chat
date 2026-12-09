// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote

import com.neomambi.iachat.data.remote.dto.ModelManifestDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders

class ManifestApi(
    private val httpClient: HttpClient,
) {

    suspend fun fetch(serverUrl: String, authToken: String): Result<ModelManifestDto> = runCatching {
        val url = buildManifestUrl(serverUrl)
        httpClient.get(url) {
            if (authToken.isNotBlank()) header(HttpHeaders.Authorization, "Bearer $authToken")
        }.body<ModelManifestDto>()
    }

    private fun buildManifestUrl(base: String): String {
        val trimmed = base.trim().trimEnd('/')
        return if (trimmed.endsWith(".json")) trimmed else "$trimmed/manifest.json"
    }
}
