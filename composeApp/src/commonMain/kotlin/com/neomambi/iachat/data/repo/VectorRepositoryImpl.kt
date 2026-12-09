// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.repo

import com.neomambi.iachat.data.db.dao.DocumentVectorDao
import com.neomambi.iachat.data.db.entities.DocumentChunkEntity
import com.neomambi.iachat.data.db.entities.DocumentVectorEntity
import com.neomambi.iachat.domain.model.DocumentChunkResult
import com.neomambi.iachat.domain.model.DocumentVectorInfo
import com.neomambi.freedom.offlineai.rag.DocumentChunker
import com.neomambi.freedom.offlineai.rag.TextEmbedder
import com.neomambi.freedom.offlineai.rag.VectorMath
import com.neomambi.iachat.domain.repo.VectorRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class VectorRepositoryImpl(
    private val dao: DocumentVectorDao,
    private val embedder: TextEmbedder,
) : VectorRepository {

    override val isEmbedderReady: Boolean
        get() = embedder.isReady

    override suspend fun ensureEmbedder(): Result<Unit> = embedder.ensureLoaded()

    @OptIn(ExperimentalTime::class)
    override suspend fun ingestText(
        text: String,
        displayName: String,
        mimeType: String,
        sizeBytes: Long,
        conversationId: String?,
    ): Result<DocumentVectorInfo> = runCatching {
        embedder.ensureLoaded().getOrThrow()
        val chunks = DocumentChunker.chunk(text)
        if (chunks.isEmpty()) error("El documento está vacío.")

        val now = Clock.System.now().toEpochMilliseconds()
        val docId = "doc_${Random.nextLong().toString(16)}"
        val chunkEntities = ArrayList<DocumentChunkEntity>(chunks.size)

        for ((idx, content) in chunks.withIndex()) {
            val embedding = embedder.embed(content).getOrElse { throw it }
            if (embedding.isEmpty()) continue
            chunkEntities += DocumentChunkEntity(
                id = "chunk_${docId}_${idx}",
                documentId = docId,
                conversationId = conversationId,
                chunkIndex = idx,
                text = content,
                embedding = VectorMath.toBytes(embedding),
                createdAt = now,
            )
        }

        val docEntity = DocumentVectorEntity(
            id = docId,
            conversationId = conversationId,
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            chunkCount = chunkEntities.size,
            createdAt = now,
        )
        dao.saveDocumentWithChunks(docEntity, chunkEntities)
        docEntity.toInfo()
    }

    override suspend fun retrieveRelevant(
        query: String,
        conversationId: String?,
        topK: Int,
    ): List<DocumentChunkResult> {
        if (!embedder.isReady) return emptyList()
        if (query.isBlank() || topK <= 0) return emptyList()
        val queryEmbedding = embedder.embed(query).getOrElse { return emptyList() }
        if (queryEmbedding.isEmpty()) return emptyList()

        val candidates = dao.chunksForConversation(conversationId)
        if (candidates.isEmpty()) return emptyList()

        val ranked = candidates
            .asSequence()
            .map { chunk ->
                val vec = VectorMath.fromBytes(chunk.embedding)
                val score = VectorMath.cosineSimilarity(queryEmbedding, vec)
                chunk to score
            }
            .sortedByDescending { it.second }
            .take(topK)
            .toList()

        // Resolve document names with at most one DB call per distinct document.
        val docNames = mutableMapOf<String, String>()
        for ((chunk, _) in ranked) {
            if (chunk.documentId !in docNames) {
                docNames[chunk.documentId] = dao.getDocument(chunk.documentId)?.displayName ?: "(documento)"
            }
        }

        return ranked.map { (chunk, score) ->
            DocumentChunkResult(
                chunkId = chunk.id,
                documentId = chunk.documentId,
                documentName = docNames[chunk.documentId] ?: "(documento)",
                chunkIndex = chunk.chunkIndex,
                text = chunk.text,
                score = score,
            )
        }
    }

    override fun observeDocuments(conversationId: String?): Flow<List<DocumentVectorInfo>> =
        dao.observeForConversation(conversationId).map { rows -> rows.map { it.toInfo() } }

    override suspend fun deleteDocument(documentId: String) {
        dao.deleteDocument(documentId)
    }

    override suspend fun deleteByConversation(conversationId: String) {
        dao.deleteByConversation(conversationId)
    }
}

private fun DocumentVectorEntity.toInfo(): DocumentVectorInfo = DocumentVectorInfo(
    id = id,
    conversationId = conversationId,
    displayName = displayName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    chunkCount = chunkCount,
    createdAt = createdAt,
)
