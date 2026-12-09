// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.repo

import com.neomambi.iachat.domain.model.DocumentChunkResult
import com.neomambi.iachat.domain.model.DocumentVectorInfo
import kotlinx.coroutines.flow.Flow

interface VectorRepository {

    val isEmbedderReady: Boolean

    suspend fun ensureEmbedder(): Result<Unit>

    /**
     * Chunks the given text, embeds each chunk, and persists everything for
     * future retrieval. Returns metadata about the ingested document.
     * `conversationId` is null for "global" documents (visible from any conversation).
     */
    suspend fun ingestText(
        text: String,
        displayName: String,
        mimeType: String,
        sizeBytes: Long,
        conversationId: String?,
    ): Result<DocumentVectorInfo>

    /**
     * Retrieves the [topK] chunks most similar to [query] for the given conversation
     * (plus globally-scoped chunks). Returns an empty list if the embedder is
     * unavailable.
     */
    suspend fun retrieveRelevant(
        query: String,
        conversationId: String?,
        topK: Int = 4,
    ): List<DocumentChunkResult>

    fun observeDocuments(conversationId: String?): Flow<List<DocumentVectorInfo>>

    suspend fun deleteDocument(documentId: String)

    suspend fun deleteByConversation(conversationId: String)
}
