// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.neomambi.iachat.data.db.entities.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeByConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt DESC LIMIT :limit")
    suspend fun lastN(conversationId: String, limit: Int): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MessageEntity)

    @Query("UPDATE messages SET content = :content, isPartial = :isPartial, errorMessage = :errorMessage WHERE id = :id")
    suspend fun update(id: String, content: String, isPartial: Boolean, errorMessage: String?)

    @Query("UPDATE messages SET content = :content, isPartial = :isPartial, errorMessage = :errorMessage, statsJson = :statsJson WHERE id = :id")
    suspend fun updateWithStats(
        id: String,
        content: String,
        isPartial: Boolean,
        errorMessage: String?,
        statsJson: String?,
    )

    @Query("UPDATE messages SET content = :content, variantsJson = :variantsJson, selectedVariantIndex = :selectedIndex, isPartial = :isPartial, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateWithVariants(
        id: String,
        content: String,
        variantsJson: String?,
        selectedIndex: Int,
        isPartial: Boolean,
        errorMessage: String?,
    )

    @Query("UPDATE messages SET content = :content, variantsJson = :variantsJson, selectedVariantIndex = :selectedIndex, isPartial = :isPartial, errorMessage = :errorMessage, statsJson = :statsJson WHERE id = :id")
    suspend fun updateWithVariantsAndStats(
        id: String,
        content: String,
        variantsJson: String?,
        selectedIndex: Int,
        isPartial: Boolean,
        errorMessage: String?,
        statsJson: String?,
    )

    /**
     * Marks all leftover partial messages as finalized. Called once at app start so
     * abandoned generations (process killed mid-stream) don't show the in-progress
     * spinner forever; the partial text becomes the final content.
     */
    @Query("UPDATE messages SET isPartial = 0 WHERE isPartial = 1")
    suspend fun finalizeAllPartial(): Int

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId AND createdAt > (SELECT createdAt FROM messages WHERE id = :messageId)")
    suspend fun deleteAfter(conversationId: String, messageId: String)
}
