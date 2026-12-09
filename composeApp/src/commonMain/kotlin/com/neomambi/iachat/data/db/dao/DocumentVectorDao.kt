// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.neomambi.iachat.data.db.entities.DocumentChunkEntity
import com.neomambi.iachat.data.db.entities.DocumentVectorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentVectorDao {

    @Query("SELECT * FROM document_vectors WHERE conversationId = :conversationId OR conversationId IS NULL ORDER BY createdAt DESC")
    fun observeForConversation(conversationId: String?): Flow<List<DocumentVectorEntity>>

    @Query("SELECT * FROM document_vectors WHERE id = :id LIMIT 1")
    suspend fun getDocument(id: String): DocumentVectorEntity?

    @Query("SELECT * FROM document_chunks WHERE conversationId = :conversationId OR conversationId IS NULL")
    suspend fun chunksForConversation(conversationId: String?): List<DocumentChunkEntity>

    @Query("SELECT * FROM document_chunks WHERE documentId = :documentId ORDER BY chunkIndex ASC")
    suspend fun chunksOfDocument(documentId: String): List<DocumentChunkEntity>

    @Upsert
    suspend fun upsertDocument(entity: DocumentVectorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<DocumentChunkEntity>)

    @Transaction
    suspend fun saveDocumentWithChunks(
        document: DocumentVectorEntity,
        chunks: List<DocumentChunkEntity>,
    ) {
        upsertDocument(document)
        if (chunks.isNotEmpty()) insertChunks(chunks)
    }

    @Query("DELETE FROM document_vectors WHERE id = :id")
    suspend fun deleteDocument(id: String)

    @Query("DELETE FROM document_vectors WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: String)
}
