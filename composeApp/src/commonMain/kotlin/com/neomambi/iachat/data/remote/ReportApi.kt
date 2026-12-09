// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote

import com.neomambi.iachat.getPlatform
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class ReportApi(
    private val httpClient: HttpClient,
) {
    suspend fun submit(payload: ReportPayload): Result<Unit> = runCatching {
        val response: HttpResponse = httpClient.post(ENDPOINT) {
            contentType(ContentType.Application.Json)
            header("x-platform", getPlatform().id)
            setBody(payload)
        }
        if (!response.status.isSuccess()) {
            val snippet = runCatching { response.bodyAsText().take(200) }.getOrDefault("")
            throw IllegalStateException("HTTP ${response.status.value}: $snippet")
        }
    }

    private companion object {
        const val ENDPOINT = "https://api.neomambi.com/iachat/report"
    }
}

@Serializable
data class ReportPayload(
    @SerialName("model_id") val modelId: String? = null,
    @SerialName("model_name") val modelName: String? = null,
    @SerialName("user_message") val userMessage: String? = null,
    @SerialName("assistant_message") val assistantMessage: String,
    @SerialName("reason") val reason: String,
    @SerialName("category") val category: String? = null,
    @SerialName("contact") val contact: String? = null,
    @SerialName("app_version") val appVersion: String? = null,
    @SerialName("platform") val platform: String? = null,
    @SerialName("locale") val locale: String? = null,
)
